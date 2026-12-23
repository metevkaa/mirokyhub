package org.metevka.releases.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.metevka.releases.BuildConfig
import org.metevka.releases.R
import org.metevka.releases.UiState
import org.metevka.releases.data.AppUpdate
import org.metevka.releases.download.DownloadStates

/** Настройки: язык и обновление приложения тем же путём, что и обычные файлы. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: UiState,
    strings: AppStrings,
    onPickLanguage: (String) -> Unit,
    onUpdateClick: (AppUpdate) -> Unit,
    onOpenDownloaded: (String) -> Boolean,
    downloadStates: DownloadStates,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val scheme = MaterialTheme.colorScheme

    // Полноэкранная поверхность поверх ленты; clickable-пустышка не даёт касаниям
    // проваливаться к странице под настройками.
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        color = scheme.surface,
    ) {
        Scaffold(
            containerColor = scheme.surface,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = strings.settingsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_back),
                                contentDescription = strings.back,
                                tint = scheme.onSurface,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = scheme.surface,
                        titleContentColor = scheme.onSurface,
                    ),
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                SectionTitle(strings.languageTitle, scheme.primary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LanguageButton(
                        label = "English",
                        selected = strings.code == "en",
                        onClick = { onPickLanguage("en") },
                        modifier = Modifier.weight(1f),
                    )
                    LanguageButton(
                        label = "Русский",
                        selected = strings.code == "ru",
                        onClick = { onPickLanguage("ru") },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))
                SectionTitle(strings.appSectionTitle, scheme.primary)
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = scheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        VersionRow(strings.installedVersion, BuildConfig.VERSION_NAME, scheme.onSurfaceVariant, scheme.onSurface)
                        Spacer(modifier = Modifier.height(8.dp))
                        VersionRow(strings.latestVersion, uiState.update?.latestVersion ?: "—", scheme.onSurfaceVariant, scheme.onSurface)
                        Spacer(modifier = Modifier.height(16.dp))

                        val update = uiState.update
                        when {
                            update != null && update.differs -> UpdateAvailableBlock(
                                update = update,
                                strings = strings,
                                downloadStates = downloadStates,
                                onUpdateClick = onUpdateClick,
                                onOpenDownloaded = onOpenDownloaded,
                            )
                            update != null -> Text(
                                text = strings.upToDate,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                            )
                            uiState.updateChecking -> CheckingUpdatesRow(strings.updateChecking, scheme.primary, scheme.onSurfaceVariant)
                            uiState.updateFailed -> Text(
                                text = strings.updateCheckFailed,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                            )
                            else -> CheckingUpdatesRow(strings.updateChecking, scheme.primary, scheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = color,
    )
}

@Composable
private fun LanguageButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(48.dp),
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
            ),
        ) {
            Text(text = label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(48.dp),
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            border = BorderStroke(1.dp, scheme.outlineVariant),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.onSurface),
        ) {
            Text(text = label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun VersionRow(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = labelColor,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun CheckingUpdatesRow(text: String, spinnerColor: Color, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = spinnerColor,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
        )
    }
}

@Composable
private fun UpdateAvailableBlock(
    update: AppUpdate,
    strings: AppStrings,
    downloadStates: DownloadStates,
    onUpdateClick: (AppUpdate) -> Unit,
    onOpenDownloaded: (String) -> Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val url = update.apkUrl.orEmpty()
    val active = url.isNotEmpty() && url in downloadStates.active
    val downloaded = url.isNotEmpty() && url in downloadStates.completed
    val installed = url.isNotEmpty() && url in downloadStates.installed
    val label = when {
        active -> strings.updateDownloading
        installed -> strings.installedAction
        downloaded -> strings.openAction
        else -> strings.updateAction
    }
    val iconRes = when {
        downloaded -> R.drawable.ic_open
        else -> R.drawable.ic_update
    }

    Text(
        text = strings.updateAvailable.replace("%s", update.latestVersion),
        style = MaterialTheme.typography.bodyMedium,
        color = scheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(12.dp))
    Button(
        onClick = {
            if (active) return@Button
            when {
                downloaded || installed -> if (!onOpenDownloaded(url)) onUpdateClick(update)
                else -> onUpdateClick(update)
            }
        },
        enabled = !active,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(999.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
            disabledContainerColor = scheme.primary.copy(alpha = 0.55f),
            disabledContentColor = scheme.onPrimary.copy(alpha = 0.85f),
        ),
    ) {
        if (active) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = scheme.onPrimary.copy(alpha = 0.85f),
            )
        } else {
            Icon(
                painter = painterResource(if (installed) R.drawable.ic_check else iconRes),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
