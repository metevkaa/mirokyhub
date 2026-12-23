package org.metevka.releases

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.metevka.releases.data.AppUpdate
import org.metevka.releases.data.GitHubApiException
import org.metevka.releases.data.GitHubReleasesRepository
import org.metevka.releases.data.RepoReleases
import org.metevka.releases.data.ReleasesCache

enum class LoadError { NETWORK, RATE_LIMITED, NOT_FOUND, SERVER, OTHER }

data class UiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val repos: List<RepoReleases> = emptyList(),
    // Код ошибки вместо готового текста: страница сама переводит его на выбранный язык.
    val error: LoadError? = null,
    val errorStatus: Int = 0,
    // Последний релиз самого приложения для раздела «Настройки».
    val update: AppUpdate? = null,
    val updateChecking: Boolean = false,
    val updateFailed: Boolean = false,
)

class ReleasesViewModel(
    private val repository: GitHubReleasesRepository,
    private val cache: ReleasesCache,
) : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var updateJob: Job? = null
    private var lastAttemptAt = 0L

    init {
        val snapshot = cache.load()
        _uiState.value = UiState(
            loading = snapshot == null,
            refreshing = snapshot != null,
            repos = snapshot?.repos.orEmpty(),
        )
        refresh(force = true)
    }

    /** Тихое обновление при возврате в приложение, не чаще раза в 30 секунд. */
    fun onAppForegrounded() {
        if (refreshJob?.isActive == true) return
        if (System.currentTimeMillis() - lastAttemptAt >= AUTO_REFRESH_INTERVAL_MS) {
            refresh(force = true)
        }
    }

    fun refresh(force: Boolean = true) {
        if (!force && refreshJob?.isActive == true) return
        refreshJob?.cancel()
        lastAttemptAt = System.currentTimeMillis()

        val before = _uiState.value
        val hasData = before.repos.isNotEmpty()
        _uiState.value = before.copy(
            loading = !hasData,
            refreshing = hasData,
            error = if (hasData) before.error else null,
            errorStatus = if (hasData) before.errorStatus else 0,
        )

        refreshAppUpdate()
        refreshJob = viewModelScope.launch {
            try {
                val repos = repository.fetchReleases()
                cache.save(repos)
                _uiState.update {
                    it.copy(loading = false, refreshing = false, repos = repos, error = null, errorStatus = 0)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = errorFor(t),
                        errorStatus = (t as? GitHubApiException)?.status ?: 0,
                    )
                }
            }
        }
    }

    /**
     * Проверка последнего релиза приложения для раздела «Настройки». Вызывается при обновлении
     * ленты и при открытии настроек. Если сеть недоступна, уже полученный результат сохраняется;
     * ошибка проверки не мешает ленте релизов.
     */
    fun refreshAppUpdate() {
        if (updateJob?.isActive == true) return
        val currentVersion = BuildConfig.VERSION_NAME
        _uiState.update { it.copy(updateChecking = true) }
        updateJob = viewModelScope.launch {
            try {
                val update = repository.fetchLatestAppUpdate(currentVersion)
                _uiState.update {
                    it.copy(
                        update = update,
                        updateChecking = false,
                        updateFailed = update == null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        updateChecking = false,
                        updateFailed = it.update == null,
                    )
                }
            }
        }
    }

    private fun errorFor(error: Throwable): LoadError = when (error) {
        is GitHubApiException -> when (error.kind) {
            GitHubApiException.Kind.NETWORK -> LoadError.NETWORK
            GitHubApiException.Kind.RATE_LIMITED -> LoadError.RATE_LIMITED
            GitHubApiException.Kind.NOT_FOUND -> LoadError.NOT_FOUND
            GitHubApiException.Kind.SERVER -> LoadError.SERVER
            GitHubApiException.Kind.OTHER -> LoadError.OTHER
        }
        else -> LoadError.OTHER
    }

    companion object {
        private const val AUTO_REFRESH_INTERVAL_MS = 30_000L

        fun factory(application: Application): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    ReleasesViewModel(
                        repository = GitHubReleasesRepository(),
                        cache = ReleasesCache(application),
                    )
                }
            }
    }
}
