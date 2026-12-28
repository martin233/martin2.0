package com.martin.fitness.ui.screens.plan

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.BuildConfig
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.components.AdaptiveDialog
import com.martin.fitness.ui.components.AdaptiveSegmentedTabs
import com.martin.fitness.ui.components.AdaptiveSwitch
import com.martin.fitness.ui.components.AdaptiveTabScaffold
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.adaptivePress
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import dev.irisui.effects.IrisHaptic
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.theme.UiStyle

@Composable
fun PlanCuesScreen(
    activeWeekForHeader: Int = 1,
    onOpenWeekPicker: () -> Unit = {},
    viewModel: PlanCuesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val style = LocalAppStyle.current
    val listState = rememberLazyListState()
    val semantics = LocalSemanticColors.current
    val waveSpec = TrainingCalculators.weekWaveSpec(state.mesocycle?.activeWeek ?: activeWeekForHeader)

    var selectedDayFilter by remember { mutableStateOf(0) } // 0 = All
    var editingExercise by remember { mutableStateOf<ExercisePlanEntity?>(null) }
    var lastEditingExercise by remember { mutableStateOf<ExercisePlanEntity?>(null) }
    if (editingExercise != null) {
        lastEditingExercise = editingExercise
    }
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

    val filteredExercises = remember(state.exercises, selectedDayFilter) {
        if (selectedDayFilter == 0) state.exercises
        else state.exercises.filter { it.dayOfWeek == selectedDayFilter }
    }

    AdaptiveTabScaffold(
        title = "Plan & Cues",
        subtitle = "Week ${waveSpec.weekNumber} of 7 · ${waveSpec.rirTarget} · Appearance, Cues & Backup",
        listState = listState
    ) { scaffoldPadding, largeTitle ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = scaffoldPadding,
            verticalArrangement = Arrangement.spacedBy(style.sectionSpacing)
        ) {
            if (largeTitle != null) {
                item(key = "iris_plan_header") {
                    Box(modifier = Modifier.clickable(onClick = onOpenWeekPicker)) {
                        largeTitle()
                    }
                }
            }
        // Status Feedback Banner
        if (state.statusMessage != null) {
            item(key = "status_banner") {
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

        // Section 1: Appearance & Theme Switcher
        item(key = "appearance") {
            AppearanceSectionCard(
                settings = state.themeSettings,
                onSelectStyle = viewModel::setUiStyle,
                onSelectDarkMode = viewModel::setDarkMode,
                onToggleAmoled = viewModel::setAmoledBlack,
                onToggleKeepScreenAwake = viewModel::setKeepScreenAwake
            )
        }

        // Section 2: Mesocycle & JSON SAF Backup
        item(key = "meso_backup") {
            MartinCard {
                Text(
                    text = "Mesocycle & Offline JSON Backup",
                    style = MaterialTheme.typography.titleLarge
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
                        val today = java.time.LocalDate.now().toString()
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

        // Section 2.5: App Updates (GitHub Releases Auto-Updater)
        item(key = "app_updates") {
            AppUpdatesCard(
                savedToken = state.githubToken,
                downloadState = state.downloadState,
                onSaveToken = viewModel::saveGithubToken,
                onCheckForUpdates = viewModel::checkForUpdates
            )
        }

        // Section 3: Program & Biomechanical Setup Cues Header + Day Filter
        item(key = "cues_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Biomechanical Setup Cues & Exercise Editor",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Tap any exercise for 1-tap machine/cable setup cues, or tap the edit icon to change sets or swap exercises.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedDayFilter == 0,
                        onClick = { selectedDayFilter = 0 },
                        label = { Text("All (${state.exercises.sumOf { it.setsCount }} sets)") }
                    )
                    listOf(1, 2, 3, 5, 6).forEach { day ->
                        val meta = DefaultProgramSeed.dayMeta(day)
                        FilterChip(
                            selected = selectedDayFilter == day,
                            onClick = { selectedDayFilter = day },
                            label = { Text("${meta.shortLabel} ${meta.splitTitle}") }
                        )
                    }
                }
            }
        }

        items(filteredExercises, key = { "plan_${it.id}" }) { exercise ->
            ExerciseCueCard(
                exercise = exercise,
                onEditClick = { editingExercise = exercise }
            )
        }

        item(key = "typography_attribution") {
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

    // Edit / Swap Exercise Dialog
    EditSwapExerciseDialog(
        visible = editingExercise != null,
        exercise = editingExercise ?: lastEditingExercise,
        onDismiss = { editingExercise = null },
        onSave = { updated ->
            viewModel.updateExercise(updated)
            editingExercise = null
        }
    )

    // Confirmation Dialog for Mesocycle / Seed Reset
    val activeConfirm = confirmAction ?: lastConfirmAction
    val (confirmTitle, confirmBody, onConfirmCallback) = when (activeConfirm) {
        "NEW_MESO" -> Triple(
            "Start New 7-Week Mesocycle?",
            "Archives the current mesocycle and creates a fresh 7-week wave starting at Week 1.",
            viewModel::startNewMesocycle
        )
        "RESET_MESO" -> Triple(
            "Reset Current Mesocycle?",
            "Clears all logged lifting sets, cardio/plyo entries, and body logs for the active mesocycle and returns to Week 1.",
            viewModel::resetActiveMesocycle
        )
        else -> Triple(
            "Restore Default 99-Set Program?",
            "Resets all exercises, sets, and setup cues back to the default Martin 2.0 99-set split.",
            viewModel::restoreDefaultSeedProgram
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
            text = "Appearance & UI Engine",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = "Live-switchable theme presets persisted offline via DataStore.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))

        // 3 Visual Preset Preview Cards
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
            style = MaterialTheme.typography.labelLarge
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
                    style = MaterialTheme.typography.titleSmall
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
                    style = MaterialTheme.typography.titleSmall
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
        // Miniature live UI preview tile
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
                fontWeight = FontWeight.Bold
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
    var tokenInput by remember { mutableStateOf(savedToken) }
    var showToken by remember { mutableStateOf(false) }

    LaunchedEffect(savedToken) {
        if (tokenInput != savedToken) {
            tokenInput = savedToken
        }
    }

    MartinCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "App Updates",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Current: v${BuildConfig.VERSION_NAME} • ${BuildConfig.GITHUB_REPO_OWNER}/${BuildConfig.GITHUB_REPO_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    text = "${downloadState.release.tagName} Ready",
                    containerColor = semantics.topSetAmberContainer,
                    contentColor = semantics.topSetAmberOnContainer
                )
                is DownloadState.Downloading -> SemanticBadge(
                    text = "${(downloadState.progress * 100).toInt()}%",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                is DownloadState.ReadyToInstall -> SemanticBadge(
                    text = "Ready to Install",
                    containerColor = semantics.optimalGreenContainer,
                    contentColor = semantics.optimalGreenOnContainer
                )
                else -> SemanticBadge(
                    text = "v${BuildConfig.VERSION_NAME}",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (downloadState is DownloadState.Error) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = downloadState.message,
                style = MaterialTheme.typography.bodySmall,
                color = semantics.sprintRose
            )
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onCheckForUpdates,
            enabled = downloadState !is DownloadState.Checking && downloadState !is DownloadState.Downloading,
            modifier = Modifier
                .fillMaxWidth()
                .adaptivePress(shape = RoundedCornerShape(24.dp))
        ) {
            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (downloadState is DownloadState.Checking) "Checking GitHub Releases..." else "Check for Updates")
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = tokenInput,
            onValueChange = { tokenInput = it },
            label = { Text("GitHub Read-Only Token (Optional)") },
            placeholder = { Text("github_pat_...") },
            singleLine = true,
            shape = RoundedCornerShape(style.inputCornerRadius),
            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showToken = !showToken }) {
                    Icon(
                        imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showToken) "Hide token" else "Show token"
                    )
                }
            },
            supportingText = {
                Text("Required only for private repo — Fine-Grained PAT with Contents: Read-only")
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            if (savedToken.isNotBlank()) {
                TextButton(onClick = {
                    tokenInput = ""
                    onSaveToken("")
                }) {
                    Text("Clear")
                }
            }
            FilledTonalButton(
                onClick = { onSaveToken(tokenInput) },
                enabled = tokenInput.trim() != savedToken
            ) {
                Text("Save Token")
            }
        }
    }
}

@Composable
private fun ExerciseCueCard(
    exercise: ExercisePlanEntity,
    onEditClick: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    var expanded by remember(exercise.id) { mutableStateOf(false) }
    val dayMeta = DefaultProgramSeed.dayMeta(exercise.dayOfWeek)

    MartinCard(
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${if (exercise.isTopSetAnchor) "★ " else ""}${exercise.name}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${dayMeta.shortLabel} ${dayMeta.splitTitle} • ${exercise.muscleGroup.displayName} • ${exercise.setsCount} sets (${exercise.repRangeLabel})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEditClick) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit or Swap Exercise")
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle Setup Cue",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(10.dp)
                ) {
                    Text(
                        text = exercise.setupCue,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (exercise.isTopSetAnchor) {
                        SemanticBadge(
                            text = "★ Anchor",
                            containerColor = semantics.topSetAmberContainer,
                            contentColor = semantics.topSetAmberOnContainer
                        )
                    }
                    if (exercise.isLengthenedPartialsEligible) {
                        SemanticBadge(
                            text = "Partials W5–6",
                            containerColor = semantics.plyoVioletContainer,
                            contentColor = semantics.plyoVioletOnContainer
                        )
                    }
                    SemanticBadge(
                        text = "Rest ${exercise.restSeconds}s",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EditSwapExerciseDialog(
    visible: Boolean,
    exercise: ExercisePlanEntity?,
    onDismiss: () -> Unit,
    onSave: (ExercisePlanEntity) -> Unit
) {
    if (exercise == null) return
    var name by remember(exercise.id) { mutableStateOf(exercise.name) }
    var setsText by remember(exercise.id) { mutableStateOf(exercise.setsCount.toString()) }
    var repRange by remember(exercise.id) { mutableStateOf(exercise.repRangeLabel) }
    var restText by remember(exercise.id) { mutableStateOf(exercise.restSeconds.toString()) }
    var cue by remember(exercise.id) { mutableStateOf(exercise.setupCue) }
    var muscle by remember(exercise.id) { mutableStateOf(exercise.muscleGroup) }
    var isAnchor by remember(exercise.id) { mutableStateOf(exercise.isTopSetAnchor) }
    var isPartials by remember(exercise.id) { mutableStateOf(exercise.isLengthenedPartialsEligible) }
    val alternatives = remember(exercise) { exercise.swapAlternativesList() }

    AdaptiveDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "Edit / Swap Exercise",
        confirmText = "Save",
        onConfirm = {
            val sets = (setsText.toIntOrNull() ?: exercise.setsCount).coerceIn(1, 10)
            val rest = (restText.toIntOrNull() ?: exercise.restSeconds).coerceIn(0, 600)
            onSave(
                exercise.copy(
                    name = name.trim().ifEmpty { exercise.name },
                    setsCount = sets,
                    repRangeLabel = repRange.trim().ifEmpty { exercise.repRangeLabel },
                    restSeconds = rest,
                    muscleGroup = muscle,
                    isTopSetAnchor = isAnchor,
                    isLengthenedPartialsEligible = isPartials,
                    setupCue = cue.trim().ifEmpty { exercise.setupCue }
                )
            )
        },
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (alternatives.isNotEmpty()) {
                    Text("1-Tap Machine / Cable Swaps", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        alternatives.forEach { alt ->
                            FilterChip(
                                selected = name == alt,
                                onClick = { name = alt },
                                label = { Text(alt) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Sets") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = restText,
                        onValueChange = { restText = it.filter { c -> c.isDigit() } },
                        label = { Text("Rest (s)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = repRange,
                    onValueChange = { repRange = it },
                    label = { Text("Rep Range") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Muscle Group", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MuscleGroup.entries.forEach { group ->
                        FilterChip(
                            selected = muscle == group,
                            onClick = { muscle = group },
                            label = { Text(group.displayName) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "★ Top-Set Anchor (-15% Back-Off)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    AdaptiveSwitch(checked = isAnchor, onCheckedChange = { isAnchor = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lengthened Partials (W5–6)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    AdaptiveSwitch(checked = isPartials, onCheckedChange = { isPartials = it })
                }

                OutlinedTextField(
                    value = cue,
                    onValueChange = { cue = it },
                    label = { Text("Biomechanical Setup Cue") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}
