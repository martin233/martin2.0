package com.martin.fitness.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.martin.fitness.BuildConfig
import com.martin.fitness.data.update.ApkInstaller
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import java.io.File
import java.util.Locale

@Composable
fun UpdateAvailableSheet(
    visible: Boolean,
    state: DownloadState,
    onStartDownload: (AppUpdateRelease) -> Unit,
    onInstallUpdate: (AppUpdateRelease, File) -> Unit,
    onDismiss: () -> Unit
) {
    val currentRelease = when (state) {
        is DownloadState.Available -> state.release
        is DownloadState.Downloading -> state.release
        is DownloadState.ReadyToInstall -> state.release
        is DownloadState.Installing -> state.release
        is DownloadState.Error -> state.release
        else -> null
    }
    var lastRelease by remember { mutableStateOf<AppUpdateRelease?>(null) }
    if (currentRelease != null) {
        lastRelease = currentRelease
    }
    val release = currentRelease ?: lastRelease

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current

    var needsUnknownSourcesPermission by remember { mutableStateOf(false) }
    var autoInstallAfterDownload by remember { mutableStateOf(false) }

    val tryInstall: (AppUpdateRelease, File) -> Unit = { targetRelease, file ->
        if (!ApkInstaller.canRequestPackageInstalls(context)) {
            needsUnknownSourcesPermission = true
        } else {
            needsUnknownSourcesPermission = false
            onInstallUpdate(targetRelease, file)
        }
    }

    // Reset local permission flags cleanly when starting a download, and auto-commit right after user-initiated download
    LaunchedEffect(state) {
        when (state) {
            is DownloadState.Downloading -> {
                needsUnknownSourcesPermission = false
                autoInstallAfterDownload = true
            }
            is DownloadState.ReadyToInstall -> {
                if (autoInstallAfterDownload) {
                    autoInstallAfterDownload = false
                    tryInstall(state.release, state.apkFile)
                }
            }
            else -> Unit
        }
    }

    // Auto-resume install cleanly when returning from Android's "Install unknown apps" permission screen
    DisposableEffect(lifecycleOwner, state, needsUnknownSourcesPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                needsUnknownSourcesPermission &&
                state is DownloadState.ReadyToInstall &&
                ApkInstaller.canRequestPackageInstalls(context)
            ) {
                needsUnknownSourcesPermission = false
                tryInstall(state.release, state.apkFile)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isBusy = state is DownloadState.Downloading || state is DownloadState.Installing

    AdaptiveBottomSheet(
        visible = visible && release != null,
        onDismissRequest = {
            if (!isBusy) onDismiss()
        },
        showHandle = true
    ) {
        if (release == null) return@AdaptiveBottomSheet
        val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
        val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
        val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
        val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
        val notesShape = if (style.isColorOsFluid) IrisTheme.shapes.small else RoundedCornerShape(16.dp)
        val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Update Available + version transition + tag badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.NewReleases,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Update Available",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} → ${release.tagName}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = secondaryInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SemanticBadge(
                    text = release.tagName,
                    containerColor = semantics.optimalGreenContainer,
                    contentColor = semantics.optimalGreenOnContainer
                )
            }

            // Asset metadata pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SemanticBadge(
                    text = release.assetName,
                    containerColor = fieldBg,
                    contentColor = secondaryInk
                )
                if (release.assetSizeBytes > 0L) {
                    SemanticBadge(
                        text = formatFileSize(release.assetSizeBytes),
                        containerColor = accent.copy(alpha = 0.16f),
                        contentColor = accent
                    )
                }
            }

            // Scrollable Release Notes (strictly constrained to 240.dp max so buttons stay on-screen)
            val rawNotes = release.changelog.ifBlank {
                "Bug fixes, refinements, and performance improvements."
            }
            val formattedNotes = remember(rawNotes, primaryInk, accent) {
                formatReleaseNotesMarkdown(
                    markdown = rawNotes,
                    headingColor = primaryInk,
                    codeColor = accent
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .clip(notesShape)
                    .background(fieldBg)
                    .then(
                        if (style.isColorOsFluid) {
                            Modifier.colorOsContour(
                                shape = notesShape,
                                style = ColorOsContourStyle.RECESSED_PILL,
                                isDark = isDark
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = formattedNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = primaryInk
                )
            }

            // Crisp Jitter-Free Download Progress
            if (state is DownloadState.Downloading) {
                val pct = (state.progress * 100f).toInt().coerceIn(0, 100)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Downloading · $pct%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = primaryInk,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = if (state.totalBytes > 0L) {
                                "${formatFileSize(state.bytesDownloaded)} / ${formatFileSize(state.totalBytes)}"
                            } else {
                                formatFileSize(state.bytesDownloaded)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = secondaryInk,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    AdaptiveProgressBar(
                        progress = state.progress,
                        color = accent
                    )
                }
            }

            // Android "Install unknown apps" Permission Prompt
            if (needsUnknownSourcesPermission) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(notesShape)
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
                            tint = semantics.topSetAmberOnContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Allow \"Install unknown apps\"",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = semantics.topSetAmberOnContainer,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Enable install permission for Martin 2.0 in Settings, then return here to continue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.topSetAmberOnContainer
                    )
                    UpdateSheetActionPill(
                        label = "Open Permission Settings",
                        leadingIcon = Icons.Rounded.Security,
                        containerColor = semantics.topSetAmber,
                        contentColor = Color.White,
                        contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                        shape = pillShape,
                        haptic = IrisHaptic.Tap,
                        onClick = { ApkInstaller.openUnknownSourcesSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Inline Download or Install Error Banner
            val activeErrorMessage = (state as? DownloadState.Error)?.message
            if (activeErrorMessage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(notesShape)
                        .background(semantics.sprintRoseContainer)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = semantics.sprintRose,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = activeErrorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.sprintRoseOnContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Action Buttons Row (strictly single-line pills with high contrast)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isBusy) {
                    UpdateSheetActionPill(
                        label = "Later",
                        leadingIcon = null,
                        containerColor = fieldBg,
                        contentColor = primaryInk,
                        contourStyle = ColorOsContourStyle.RECESSED_PILL,
                        shape = pillShape,
                        haptic = IrisHaptic.Tap,
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.75f)
                    )
                }

                when (state) {
                    is DownloadState.Available -> {
                        UpdateSheetActionPill(
                            label = "Download & Install",
                            leadingIcon = Icons.Rounded.Download,
                            containerColor = accent,
                            contentColor = Color.White,
                            contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                            shape = pillShape,
                            haptic = IrisHaptic.Confirm,
                            onClick = { onStartDownload(release) },
                            modifier = Modifier.weight(1.45f)
                        )
                    }
                    is DownloadState.Downloading -> {
                        val pct = (state.progress * 100f).toInt().coerceIn(0, 100)
                        UpdateSheetActionPill(
                            label = "Downloading · $pct%",
                            leadingIcon = Icons.Rounded.Download,
                            containerColor = accent.copy(alpha = 0.55f),
                            contentColor = Color.White,
                            contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                            shape = pillShape,
                            haptic = null,
                            enabled = false,
                            onClick = {},
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is DownloadState.ReadyToInstall -> {
                        UpdateSheetActionPill(
                            label = "Install Update",
                            leadingIcon = Icons.Rounded.InstallMobile,
                            containerColor = accent,
                            contentColor = Color.White,
                            contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                            shape = pillShape,
                            haptic = IrisHaptic.Confirm,
                            onClick = { tryInstall(state.release, state.apkFile) },
                            modifier = Modifier.weight(1.45f)
                        )
                    }
                    is DownloadState.Installing -> {
                        UpdateSheetActionPill(
                            label = "Installing...",
                            leadingIcon = Icons.Rounded.InstallMobile,
                            containerColor = accent.copy(alpha = 0.55f),
                            contentColor = Color.White,
                            contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                            shape = pillShape,
                            haptic = null,
                            enabled = false,
                            onClick = {},
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is DownloadState.Error -> {
                        UpdateSheetActionPill(
                            label = "Retry",
                            leadingIcon = Icons.Rounded.Refresh,
                            containerColor = accent,
                            contentColor = Color.White,
                            contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                            shape = pillShape,
                            haptic = IrisHaptic.Confirm,
                            onClick = { onStartDownload(release) },
                            modifier = Modifier.weight(1.45f)
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun UpdateSheetActionPill(
    label: String,
    leadingIcon: ImageVector?,
    containerColor: Color,
    contentColor: Color,
    contourStyle: ColorOsContourStyle,
    shape: androidx.compose.ui.graphics.Shape,
    haptic: IrisHaptic?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .colorOsInteractiveSurface(
                shape = shape,
                backgroundColor = containerColor,
                contourStyle = contourStyle,
                motionMode = ColorOsMotionMode.FLOATING_2D,
                haptic = haptic,
                withGlow = enabled,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
