package org.metevka.releases

import android.content.Intent
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.metevka.releases.data.ReleasesCache
import org.metevka.releases.download.DownloadCoordinator
import org.metevka.releases.download.DownloadStore
import org.metevka.releases.ui.ReleasesScreen
import org.metevka.releases.ui.ReleasesTheme
import org.metevka.releases.ui.stringsFor
import org.metevka.releases.web.ReleasesWebView
import org.metevka.releases.web.WebBridge

class MainActivity : ComponentActivity() {

    private val viewModel: ReleasesViewModel by viewModels { ReleasesViewModel.factory(application) }
    private lateinit var settings: SettingsStore
    private lateinit var downloads: DownloadStore
    private lateinit var coordinator: DownloadCoordinator
    private lateinit var web: ReleasesWebView

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        settings = SettingsStore(applicationContext)
        ReleasesCache.clearLegacy(application)

        downloads = DownloadStore(applicationContext)
        coordinator = DownloadCoordinator(this, downloads, settings)
        coordinator.register()
        downloads.onDownloadFailed = { coordinator.onDownloadFailed() }

        if (BuildConfig.WEBVIEW_DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true)
        }

        val bridge = WebBridge(
            onRefresh = { runOnUiThread { viewModel.refresh() } },
            onDownload = coordinator::download,
            onOpen = { url -> runOnUiThread { coordinator.open(url) } },
        )
        web = ReleasesWebView(this, bridge, coordinator::directDownload)

        setContent {
            ReleasesTheme {
                val languageCode by settings.language.collectAsStateWithLifecycle()
                val strings = remember(languageCode) { stringsFor(languageCode) }
                val downloadStates by downloads.states.collectAsStateWithLifecycle()
                val dark = isSystemInDarkTheme()
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
                ReleasesScreen(
                    web = web,
                    viewModel = viewModel,
                    strings = strings,
                    showLanguagePicker = languageCode.isEmpty(),
                    onPickLanguage = settings::setLanguage,
                    onUpdateClick = coordinator::startUpdate,
                    onOpenDownloaded = coordinator::open,
                    downloadStates = downloadStates,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppForegrounded()
        if (::downloads.isInitialized) {
            lifecycleScope.launch(Dispatchers.IO) { downloads.refreshInstalledStates() }
        }
    }

    override fun onDestroy() {
        if (::coordinator.isInitialized) coordinator.unregister()
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }
}
