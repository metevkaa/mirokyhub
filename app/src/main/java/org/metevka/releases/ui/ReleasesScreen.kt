package org.metevka.releases.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.json.JSONArray
import org.json.JSONObject
import org.metevka.releases.LoadError
import org.metevka.releases.R
import org.metevka.releases.ReleasesViewModel
import org.metevka.releases.UiState
import org.metevka.releases.data.AppUpdate
import org.metevka.releases.download.DownloadStates
import org.metevka.releases.web.ReleasesWebView

@Composable
fun ReleasesScreen(
    web: ReleasesWebView,
    viewModel: ReleasesViewModel,
    strings: AppStrings,
    showLanguagePicker: Boolean,
    onPickLanguage: (String) -> Unit,
    onUpdateClick: (AppUpdate) -> Unit,
    onOpenDownloaded: (String) -> Boolean,
    downloadStates: DownloadStates,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    // Страница получает данные, язык и точные роли Material You (светлые/тёмные/динамические).
    val payload = remember(
        uiState.repos,
        uiState.loading,
        uiState.refreshing,
        uiState.error,
        uiState.errorStatus,
        strings.code,
        scheme,
        dark,
        downloadStates,
    ) {
        UiPayload.build(uiState, scheme, dark, strings.code, downloadStates)
    }
    LaunchedEffect(scheme.surface) {
        web.setBackgroundColor(scheme.surface.toArgb())
    }
    LaunchedEffect(payload) {
        web.pushState(payload)
    }
    // При открытии настроек освежаем информацию о последнем релизе приложения.
    LaunchedEffect(showSettings) {
        if (showSettings) viewModel.refreshAppUpdate()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = scheme.surface,
            topBar = {
                ReleasesTopBar(
                    strings = strings,
                    onOpenSettings = { showSettings = true },
                )
            },
        ) { innerPadding ->
            AndroidView(
                factory = { web.view },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            )
        }

        if (showSettings) {
            SettingsScreen(
                uiState = uiState,
                strings = strings,
                onPickLanguage = onPickLanguage,
                onUpdateClick = onUpdateClick,
                onOpenDownloaded = onOpenDownloaded,
                downloadStates = downloadStates,
                onBack = { showSettings = false },
            )
        }
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(onPick = onPickLanguage)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReleasesTopBar(
    strings: AppStrings,
    onOpenSettings: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.surface),
    ) {
        CenterAlignedTopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppLogo(modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = strings.betaBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSecondaryContainer,
                        maxLines = 1,
                        modifier = Modifier
                            .background(scheme.secondaryContainer, RoundedCornerShape(999.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            },
            actions = {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = strings.settingsTitle,
                        tint = scheme.onSurface,
                    )
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = scheme.surface,
                titleContentColor = scheme.onSurface,
            ),
            windowInsets = TopAppBarDefaults.windowInsets,
        )
        HorizontalDivider(
            thickness = 1.dp,
            color = scheme.outlineVariant.copy(alpha = 0.45f),
        )
    }
}

/**
 * Меню первого запуска: English (по умолчанию) или Русский. Выбор сохраняется сразу,
 * меню нельзя закрыть без выбора, поэтому оно не появится повторно.
 */
@Composable
private fun LanguagePickerDialog(onPick: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = scheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppLogo(modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = LANGUAGE_PICKER_TITLE,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = LANGUAGE_PICKER_HINT,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = { onPick("en") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = "English",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = { onPick("ru") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = "Русский",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

/** Логотип из двух слоёв: подложка-печать и ярлык. Оба слоя берут цвета из текущей палитры Material You. */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    badgeColor: Color = MaterialTheme.colorScheme.primary,
    tagColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(R.drawable.ic_logo_badge),
            contentDescription = null,
            tint = badgeColor,
            modifier = Modifier.fillMaxSize(),
        )
        Icon(
            painter = painterResource(R.drawable.ic_logo_tag),
            contentDescription = null,
            tint = tagColor,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** JSON, который получает страница: статус, публичные репозитории, язык и палитра Material 3. */
private object UiPayload {
    fun build(
        state: UiState,
        scheme: ColorScheme,
        dark: Boolean,
        language: String,
        downloadStates: DownloadStates,
    ): String {
        val status = when {
            state.loading && state.repos.isEmpty() && state.error == null -> "loading"
            state.error != null && state.repos.isEmpty() -> "error"
            else -> "ready"
        }

        val data = JSONObject().apply {
            put("status", status)
            put("refreshing", state.refreshing)
            put("error", errorCode(state.error) ?: JSONObject.NULL)
            put("errorStatus", state.errorStatus)
            put("downloads", JSONArray().apply { downloadStates.completed.forEach { put(it) } })
            put("installed", JSONArray().apply { downloadStates.installed.forEach { put(it) } })
            put("downloading", JSONArray().apply { downloadStates.active.forEach { put(it) } })
            put("repos", JSONArray().apply { state.repos.forEach { put(it.toJson()) } })
        }

        val palette = JSONObject().apply {
            put("primary", scheme.primary.toHex())
            put("onPrimary", scheme.onPrimary.toHex())
            put("primaryContainer", scheme.primaryContainer.toHex())
            put("onPrimaryContainer", scheme.onPrimaryContainer.toHex())
            put("secondary", scheme.secondary.toHex())
            put("onSecondary", scheme.onSecondary.toHex())
            put("secondaryContainer", scheme.secondaryContainer.toHex())
            put("onSecondaryContainer", scheme.onSecondaryContainer.toHex())
            put("tertiary", scheme.tertiary.toHex())
            put("onTertiary", scheme.onTertiary.toHex())
            put("tertiaryContainer", scheme.tertiaryContainer.toHex())
            put("onTertiaryContainer", scheme.onTertiaryContainer.toHex())
            put("background", scheme.background.toHex())
            put("onBackground", scheme.onBackground.toHex())
            put("surface", scheme.surface.toHex())
            put("onSurface", scheme.onSurface.toHex())
            put("surfaceVariant", scheme.surfaceVariant.toHex())
            put("onSurfaceVariant", scheme.onSurfaceVariant.toHex())
            put("inverseSurface", scheme.inverseSurface.toHex())
            put("inverseOnSurface", scheme.inverseOnSurface.toHex())
            put("inversePrimary", scheme.inversePrimary.toHex())
            put("error", scheme.error.toHex())
            put("onError", scheme.onError.toHex())
            put("errorContainer", scheme.errorContainer.toHex())
            put("onErrorContainer", scheme.onErrorContainer.toHex())
            put("outline", scheme.outline.toHex())
            put("outlineVariant", scheme.outlineVariant.toHex())
            put("scrim", scheme.scrim.toHex())
            put("surfaceBright", scheme.surfaceBright.toHex())
            put("surfaceDim", scheme.surfaceDim.toHex())
            put("surfaceContainerLowest", scheme.surfaceContainerLowest.toHex())
            put("surfaceContainerLow", scheme.surfaceContainerLow.toHex())
            put("surfaceContainer", scheme.surfaceContainer.toHex())
            put("surfaceContainerHigh", scheme.surfaceContainerHigh.toHex())
            put("surfaceContainerHighest", scheme.surfaceContainerHighest.toHex())
        }

        return JSONObject().apply {
            put("dark", dark)
            put("lang", language)
            put("palette", palette)
            put("data", data)
        }.toString()
    }

    private fun errorCode(error: LoadError?): String? = when (error) {
        LoadError.NETWORK -> "network"
        LoadError.RATE_LIMITED -> "rate_limited"
        LoadError.NOT_FOUND -> "not_found"
        LoadError.SERVER -> "server"
        LoadError.OTHER -> "other"
        null -> null
    }
}
