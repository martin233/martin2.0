package com.martin.fitness.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.BuildConfig
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.ui.components.AdaptiveDialog
import com.martin.fitness.ui.components.AdaptiveSegmentedTabs
import com.martin.fitness.ui.components.AdaptiveSwitch
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.adaptivePress
import com.martin.fitness.ui.components.colorOsContour
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.theme.UiStyle
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.titleScrollOffset
import java.time.LocalDate

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val style = LocalAppStyle.current
    val semantics = LocalSemanticColors.current
    val listState = rememberLazyListState()

    var confirmAction by remember { mutableStateOf<String?>(null) }
    var lastConfirmAction by remember { mutableStateOf<String?>(null) }
    if (confirmAction != null) {
        lastConfirmAction = confirmAction
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportCsv(uri)
    }

    val settingsListContent: @Composable (PaddingValues, (@Composable () -> Unit)?) -> Unit = { padding, largeTitle ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(style.sectionSpacing)
        ) {
            if (largeTitle != null) {
                item(key = "iris_settings_header") {
                    largeTitle()
                }
            }

            if (state.statusMessage != null) {
                item(key = "settings_status_banner") {
                    MartinCard(
                        containerColor = semantics.optimalGreenContainer,
                        borderColor = semantics.optimalGreen
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantics.optimalGreenOnContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::clearStatusMessage) {
                                Text("OK", color = semantics.optimalGreenOnContainer)
                            }
                        }
                    }
                }
            }

            // 1. Appearance & Display
            item(key = "settings_appearance") {
                AppearanceSectionCard(
                    settings = state.themeSettings,
                    onSelectStyle = viewModel::setUiStyle,
                    onSelectDarkMode = viewModel::setDarkMode,
                    onToggleAmoled = viewModel::setAmoledBlack,
                    onToggleKeepScreenAwake = viewModel::setKeepScreenAwake
                )
            }

            // 2. Mesocycle & Data
            item(key = "settings_meso_data") {
                MartinCard {
                    Text(
                        text = "Mesocycle & Data",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = state.mesocycle?.let { "${it.name} • Active Week ${it.activeWeek}/7" }
                            ?: "Initializing mesocycle...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { confirmAction = "NEW_MESO" },
                            modifier = Modifier
                                .weight(1f)
                                .adaptivePress(shape = RoundedCornerShape(24.dp), withGlow = true)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New 7-Wk", softWrap = false, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { confirmAction = "RESET_MESO" },
                            modifier = Modifier
                                .weight(1f)
                                .adaptivePress(shape = RoundedCornerShape(24.dp), withGlow = true)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset Logs", softWrap = false, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { exportLauncher.launch("martin_2_0_backup.json") },
                            modifier = Modifier
                                .weight(1f)
                                .adaptivePress(shape = RoundedCornerShape(24.dp), withGlow = true)
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON", softWrap = false, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier
                                .weight(1f)
                                .adaptivePress(shape = RoundedCornerShape(24.dp), withGlow = true)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON", softWrap = false, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val today = LocalDate.now().toString()
                            exportCsvLauncher.launch("martin2-logs-$today.csv")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .adaptivePress(shape = RoundedCornerShape(24.dp), withGlow = true)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export CSV", softWrap = false, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { confirmAction = "RESTORE_SEED" },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Restore Default 99-Set Split")
                    }
                }
            }

            // 3. App Updates & About
            item(key = "settings_updates") {
                AppUpdatesCard(
                    savedToken = state.githubToken,
                    downloadState = state.downloadState,
                    onSaveToken = viewModel::saveGithubToken,
                    onCheckForUpdates = viewModel::checkForUpdates
                )
            }

            item(key = "settings_typography_attribution") {
                Text(
                    text = "Typography: OPPO Sans",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }

    if (style.isColorOsFluid) {
        IrisLargeTitleScaffold(
            title = "Settings",
            subtitle = "Appearance, Mesocycle Data & Updates",
            scrollOffset = listState.titleScrollOffset(),
            navigationIcon = {
                IrisBackButton(onClick = onBack)
            },
            bottomBar = null
        ) { scaffoldPadding ->
            val merged = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding(),
                bottom = scaffoldPadding.calculateBottomPadding() + 24.dp
            )
            settingsListContent(merged) {
                LargeTitle(horizontalPadding = 0.dp)
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            settingsListContent(
                PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                null
            )
        }
    }

    val activeConfirm = confirmAction ?: lastConfirmAction
    val (confirmTitle, confirmBody, onConfirmCallback) = when (activeConfirm) {
        "NEW_MESO" -> Triple(
            "Start New 7-Week Mesocycle?",
            "Archives the current mesocycle and creates a fresh 7-week wave starting at Week 1.",
            { viewModel.startNewMesocycle() }
        )
        "RESET_MESO" -> Triple(
            "Reset Current Mesocycle Logs?",
            "Clears all logged sets, cardio/plyo, and body logs for the active mesocycle and resets to Week 1.",
            { viewModel.resetActiveMesocycle() }
        )
        else -> Triple(
            "Restore Default 99-Set Split?",
            "Resets all exercise names, sets, and biomechanical cues back to Martin 2.0 defaults.",
            { viewModel.restoreDefaultSeedProgram() }
        )
    }

    AdaptiveDialog(
        visible = confirmAction != null,
        onDismissRequest = { confirmAction = null },
        title = confirmTitle,
        message = confirmBody,
        confirmText = "Confirm",
        destructive = activeConfirm != "NEW_MESO",
        onConfirm = {
            onConfirmCallback()
            confirmAction = null
        }
    )
}

@Composable
private fun AppearanceSectionCard(
    settings: ThemeSettings,
    onSelectStyle: (UiStyle) -> Unit,
    onSelectDarkMode: (DarkMode) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onToggleKeepScreenAwake: (Boolean) -> Unit
) {
    MartinCard {
        Text(
            text = "Appearance & Display",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Live-switchable theme presets persisted offline via DataStore.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            UiStyle.entries.forEach { preset ->
                VisualThemePresetCard(
                    preset = preset,
                    selected = settings.uiStyle == preset,
                    onClick = { onSelectStyle(preset) }
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Brightness Mode",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        AdaptiveSegmentedTabs(
            options = DarkMode.entries.map { it.displayName },
            selectedIndex = DarkMode.entries.indexOf(settings.darkMode).coerceAtLeast(0),
            onSelectedChange = { idx ->
                DarkMode.entries.getOrNull(idx)?.let(onSelectDarkMode)
            }
        )

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AMOLED Pure Black",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Forces #000000 background & #121214 cards in Dark Mode",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AdaptiveSwitch(
                checked = settings.amoledBlack,
                onCheckedChange = onToggleAmoled
            )
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Keep Screen Awake During Workout",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Applies FLAG_KEEP_SCREEN_ON while viewing the Today tab",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AdaptiveSwitch(
                checked = settings.keepScreenAwake,
                onCheckedChange = onToggleKeepScreenAwake
            )
        }
    }
}

@Composable
private fun VisualThemePresetCard(
    preset: UiStyle,
    selected: Boolean,
    onClick: () -> Unit
) {
    val (bg, card, accent, radius) = when (preset) {
        UiStyle.COLOR_OS_FLUID -> PresetVisual(Color(0xFF0A0B0E), Color(0xFF191B1F), Color(0xFF007AFF), 24.dp)
        UiStyle.MATERIAL_YOU -> PresetVisual(Color(0xFF111318), Color(0xFF1E2128), Color(0xFFA8C7FA), 16.dp)
        UiStyle.STEALTH_GYM -> PresetVisual(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF145346), 12.dp)
    }

    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val presetBg = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        else MaterialTheme.colorScheme.surfaceContainerLow
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .colorOsInteractiveSurface(
                shape = RoundedCornerShape(18.dp),
                backgroundColor = presetBg,
                contourStyle = if (selected) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                haptic = IrisHaptic.Selection,
                withGlow = true,
                onClick = onClick
            )
            .then(
                if (!LocalAppStyle.current.isColorOsFluid) {
                    Modifier.border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
                } else {
                    Modifier
                }
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(RoundedCornerShape((radius.value / 3f).dp))
                        .background(card)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .size(width = 22.dp, height = 5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent)
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (preset == UiStyle.COLOR_OS_FLUID) 0.85f else 1f)
                        .height(8.dp)
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(if (preset == UiStyle.COLOR_OS_FLUID) 6.dp else 2.dp))
                        .background(card)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (selected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Active preset",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private data class PresetVisual(
    val bg: Color,
    val card: Color,
    val accent: Color,
    val radius: androidx.compose.ui.unit.Dp
)

@Composable
private fun AppUpdatesCard(
    savedToken: String,
    downloadState: DownloadState,
    onSaveToken: (String) -> Unit,
    onCheckForUpdates: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
    val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
    val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
    val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
    val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)
    val inputShape = if (style.isColorOsFluid) IrisTheme.shapes.small else RoundedCornerShape(style.inputCornerRadius)

    var tokenInput by remember { mutableStateOf(savedToken) }
    var showToken by remember { mutableStateOf(false) }
    var isTokenFocused by remember { mutableStateOf(false) }

    LaunchedEffect(savedToken) {
        if (tokenInput != savedToken) {
            tokenInput = savedToken
        }
    }

    val isBusy = downloadState is DownloadState.Checking || downloadState is DownloadState.Downloading
    val canSaveToken = tokenInput.trim() != savedToken

    MartinCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "App Updates & About",
                    style = MaterialTheme.typography.titleLarge,
                    color = primaryInk,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} · ${BuildConfig.GITHUB_REPO_OWNER}/${BuildConfig.GITHUB_REPO_NAME}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = secondaryInk,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when (downloadState) {
                DownloadState.Checking -> SemanticBadge(
                    text = "Checking...",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                DownloadState.UpToDate -> SemanticBadge(
                    text = "Up to date",
                    containerColor = semantics.optimalGreenContainer,
                    contentColor = semantics.optimalGreenOnContainer
                )
                is DownloadState.Available -> SemanticBadge(
                    text = "Update available",
                    containerColor = semantics.topSetAmberContainer,
                    contentColor = semantics.topSetAmberOnContainer
                )
                is DownloadState.Downloading -> SemanticBadge(
                    text = "${(downloadState.progress * 100).toInt()}%",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                is DownloadState.ReadyToInstall -> SemanticBadge(
                    text = "Ready to install",
                    containerColor = semantics.optimalGreenContainer,
                    contentColor = semantics.optimalGreenOnContainer
                )
                is DownloadState.Error -> SemanticBadge(
                    text = "Failed to check",
                    containerColor = semantics.sprintRoseContainer,
                    contentColor = semantics.sprintRoseOnContainer
                )
                DownloadState.Idle -> SemanticBadge(
                    text = "v${BuildConfig.VERSION_NAME}",
                    containerColor = fieldBg,
                    contentColor = secondaryInk
                )
            }
        }

        if (downloadState is DownloadState.Error && downloadState.release == null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(inputShape)
                    .background(semantics.sprintRoseContainer)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = semantics.sprintRose,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = downloadState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantics.sprintRoseOnContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .colorOsInteractiveSurface(
                    shape = pillShape,
                    backgroundColor = if (isBusy) accent.copy(alpha = 0.55f) else accent,
                    contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                    haptic = IrisHaptic.Confirm,
                    withGlow = !isBusy,
                    enabled = !isBusy,
                    onClick = onCheckForUpdates
                )
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = when (downloadState) {
                    DownloadState.Checking -> "Checking..."
                    is DownloadState.Downloading -> "Downloading · ${(downloadState.progress * 100).toInt()}%"
                    else -> "Check for Updates"
                },
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = Color.White,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(Modifier.height(12.dp))

        Text(
            text = "GitHub Read-Only Token (Optional)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = primaryInk,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))

        // Crisp recessed pill PAT input with PasswordVisualTransformation & focus contour
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(inputShape)
                .background(fieldBg)
                .then(
                    if (style.isColorOsFluid) {
                        Modifier.colorOsContour(
                            shape = inputShape,
                            style = ColorOsContourStyle.RECESSED_PILL,
                            isDark = isDark,
                            accentFocusColor = accent,
                            focused = isTokenFocused
                        )
                    } else if (isTokenFocused) {
                        Modifier.border(1.5.dp, accent.copy(alpha = 0.85f), inputShape)
                    } else {
                        Modifier
                    }
                )
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                singleLine = true,
                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                cursorBrush = SolidColor(accent),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    color = primaryInk
                ),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { isTokenFocused = it.isFocused },
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (tokenInput.isEmpty()) {
                            Text(
                                text = "github_pat_...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryInk.copy(alpha = 0.65f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                }
            )
            IconButton(onClick = { showToken = !showToken }) {
                Icon(
                    imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (showToken) "Hide token" else "Show token",
                    tint = secondaryInk,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Only needed for private repos — Fine-Grained PAT (Contents: Read-only).",
            style = MaterialTheme.typography.labelSmall,
            color = secondaryInk
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (savedToken.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .colorOsInteractiveSurface(
                            shape = pillShape,
                            backgroundColor = fieldBg,
                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                            haptic = IrisHaptic.Tap,
                            withGlow = true,
                            onClick = {
                                tokenInput = ""
                                onSaveToken("")
                            }
                        )
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryInk,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .colorOsInteractiveSurface(
                        shape = pillShape,
                        backgroundColor = if (canSaveToken) accent else fieldBg,
                        contourStyle = if (canSaveToken) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = IrisHaptic.Confirm,
                        withGlow = canSaveToken,
                        enabled = canSaveToken,
                        onClick = { onSaveToken(tokenInput) }
                    )
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canSaveToken) Color.White else secondaryInk,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
