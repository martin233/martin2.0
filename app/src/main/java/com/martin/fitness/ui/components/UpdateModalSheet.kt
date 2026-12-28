package com.martin.fitness.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.martin.fitness.data.update.ApkInstaller
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.data.update.InstallLaunchResult
import com.martin.fitness.ui.theme.ColorOsAdaptiveProgressBar
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.theme.colorOsElasticPress
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateAvailableSheet(
    state: DownloadState,
    onStartDownload: (AppUpdateRelease) -> Unit,
    onDismiss: () -> Unit
) {
    val release = when (state) {
        is DownloadState.Available -> state.release
        is DownloadState.Downloading -> state.release
        is DownloadState.ReadyToInstall -> state.release
        else -> return
    }

    val context = LocalContext.current
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current

    var needsUnknownSourcesPermission by remember { mutableStateOf(false) }
    var installError by remember { mutableStateOf<String?>(null) }
    var autoLaunchedForFile by remember { mutableStateOf<String?>(null) }

    val tryInstall: (java.io.File) -> Unit = { file ->
        when (val result = ApkInstaller.installApk(context, file)) {
            InstallLaunchResult.Launched -> {
                needsUnknownSourcesPermission = false
                installError = null
            }
            InstallLaunchResult.PermissionRequired -> {
                needsUnknownSourcesPermission = true
                installError = null
            }
            is InstallLaunchResult.Failed -> {
                needsUnknownSourcesPermission = false
                installError = result.reason
            }
        }
    }

    LaunchedEffect(state) {
        if (state is DownloadState.ReadyToInstall && autoLaunchedForFile != state.apkFile.absolutePath) {
            autoLaunchedForFile = state.apkFile.absolutePath
            tryInstall(state.apkFile)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetShape = RoundedCornerShape(
        topStart = if (style.isColorOsFluid) 28.dp else 20.dp,
        topEnd = if (style.isColorOsFluid) 28.dp else 20.dp
    )

    ModalBottomSheet(
        onDismissRequest = {
            if (state !is DownloadState.Downloading) onDismiss()
        },
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = if (style.isColorOsFluid) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NewReleases,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = "Update Available",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = release.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SemanticBadge(
                    text = release.tagName,
                    containerColor = semantics.optimalGreenContainer,
                    contentColor = semantics.optimalGreenOnContainer
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SemanticBadge(
                    text = release.assetName,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (release.assetSizeBytes > 0L) {
                    SemanticBadge(
                        text = formatFileSize(release.assetSizeBytes),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Release Notes (formatted Markdown -> AnnotatedString)
            val rawNotes = release.changelog.ifBlank {
                "Bug fixes, refinements, and performance improvements."
            }
            val headingColor = MaterialTheme.colorScheme.onSurface
            val codeColor = MaterialTheme.colorScheme.primary
            val formattedNotes = remember(rawNotes, headingColor, codeColor) {
                formatReleaseNotesMarkdown(
                    markdown = rawNotes,
                    headingColor = headingColor,
                    codeColor = codeColor
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .clip(RoundedCornerShape(if (style.isColorOsFluid) 20.dp else 14.dp))
                    .background(
                        if (style.isColorOsFluid) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                    )
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = formattedNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Download Progress Section
            if (state is DownloadState.Downloading) {
                val pct = (state.progress * 100f).toInt().coerceIn(0, 100)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Downloading APK...",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (state.totalBytes > 0L) {
                                "${formatFileSize(state.bytesDownloaded)} / ${formatFileSize(state.totalBytes)} ($pct%)"
                            } else {
                                formatFileSize(state.bytesDownloaded)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ColorOsAdaptiveProgressBar(
                        progress = state.progress,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Android 15 Install Permission Prompt
            if (needsUnknownSourcesPermission) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(semantics.topSetAmberContainer)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = semantics.topSetAmberOnContainer
                        )
                        Text(
                            text = "Allow \"Install unknown apps\" for Martin 2.0",
                            style = MaterialTheme.typography.titleSmall,
                            color = semantics.topSetAmberOnContainer
                        )
                    }
                    Text(
                        text = "Android requires one-time permission to install updates downloaded directly from GitHub Releases. Enable it in Settings, then return and tap Install Now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.topSetAmberOnContainer
                    )
                    Button(
                        onClick = { ApkInstaller.openUnknownSourcesSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Install Permission Settings")
                    }
                }
            }

            if (installError != null) {
                Text(
                    text = installError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = semantics.sprintRose
                )
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state !is DownloadState.Downloading) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(0.85f)
                            .colorOsElasticPress()
                    ) {
                        Text("Later")
                    }
                }
                when (state) {
                    is DownloadState.Available -> {
                        Button(
                            onClick = { onStartDownload(release) },
                            modifier = Modifier
                                .weight(1.4f)
                                .colorOsElasticPress()
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download & Install")
                        }
                    }
                    is DownloadState.Downloading -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Downloading...")
                        }
                    }
                    is DownloadState.ReadyToInstall -> {
                        Button(
                            onClick = { tryInstall(state.apkFile) },
                            modifier = Modifier
                                .weight(1.4f)
                                .colorOsElasticPress()
                        ) {
                            Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Install Now")
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
