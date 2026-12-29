package com.martin.fitness.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.BuildConfig
import com.martin.fitness.data.update.ApkInstaller
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.domain.UnfinishedWorkoutReminderCalculator
import com.martin.fitness.ui.components.AdaptiveDialog
import com.martin.fitness.ui.components.AdaptiveSegmentedTabs
import com.martin.fitness.ui.components.AdaptiveSwitch
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.colorOsContour
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.notifications.LiveNotificationPermissionHelper
import com.martin.fitness.ui.notifications.LivePromotionSupportStatus
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.theme.UiStyle
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.IrisTopBarDefaults
import dev.irisui.navigation.titleScrollOffset
import java.time.LocalDate

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val listState = rememberLazyListState()

    val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
    val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
    val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
    val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
    val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)
    val inputShape = if (style.isColorOsFluid) IrisTheme.shapes.small else RoundedCornerShape(style.inputCornerRadius)

    var permissionSnapshot by remember {
        mutableStateOf(LiveNotificationPermissionHelper.inspect(context))
    }
    var canInstallUnknownApps by remember {
        mutableStateOf(ApkInstaller.canRequestPackageInstalls(context))
    }

    // Refresh notification, Android 16 promotion, and install-packages status automatically on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionSnapshot = LiveNotificationPermissionHelper.inspect(context)
                canInstallUnknownApps = ApkInstaller.canRequestPackageInstalls(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionSnapshot = LiveNotificationPermissionHelper.inspect(context)
        if (granted) {
            viewModel.onNotificationPermissionGranted()
        } else {
            // If user previously denied permanently, open app notification settings cleanly
            LiveNotificationPermissionHelper.openAppNotificationSettings(context)
        }
    }

    var confirmAction by remember { mutableStateOf<String?>(null) }
    var lastConfirmAction by remember { mutableStateOf<String?>(null) }
    if (confirmAction != null) {
        lastConfirmAction = confirmAction
    }

    var tokenExpanded by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf(state.githubToken) }
    var showToken by remember { mutableStateOf(false) }
    var isTokenFocused by remember { mutableStateOf(false) }

    LaunchedEffect(state.githubToken) {
        if (tokenInput != state.githubToken) {
            tokenInput = state.githubToken
        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        borderColor = semantics.optimalGreen,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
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
                                Text("OK", color = semantics.optimalGreenOnContainer, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // GROUP 1 — LIVE PILL & NOTIFICATIONS
            // =========================================================================
            item(key = "group_live_notifications") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("Live Pill & Notifications")
                    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        // Row 1: Notifications Permission
                        SettingsActionRow(
                            icon = Icons.Rounded.NotificationsNone,
                            iconTint = if (permissionSnapshot.notificationsGranted) semantics.optimalGreen else semantics.topSetAmber,
                            title = "Notifications",
                            subtitle = if (permissionSnapshot.notificationsGranted) {
                                "Allowed for ongoing timer & workout alerts"
                            } else {
                                "Required to show status bar & lockscreen pills"
                            },
                            trailingBadgeText = if (permissionSnapshot.notificationsGranted) "Granted" else "Tap to Enable",
                            trailingBadgeBg = if (permissionSnapshot.notificationsGranted) semantics.optimalGreenContainer else semantics.topSetAmberContainer,
                            trailingBadgeFg = if (permissionSnapshot.notificationsGranted) semantics.optimalGreenOnContainer else semantics.topSetAmberOnContainer,
                            showChevron = !permissionSnapshot.notificationsGranted,
                            onClick = {
                                if (!permissionSnapshot.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    LiveNotificationPermissionHelper.openAppNotificationSettings(context)
                                }
                            }
                        )

                        SettingsGroupDivider()

                        // Row 2: Live Pill & Lockscreen Promotion Status
                        val (promoBadge, promoBg, promoFg, promoSubtitle) = when (permissionSnapshot.promotionStatus) {
                            LivePromotionSupportStatus.PROMOTED_READY -> QuadPromo(
                                "Promoted Ready",
                                semantics.optimalGreenContainer,
                                semantics.optimalGreenOnContainer,
                                "Android 16 / ColorOS Live Alerts active"
                            )
                            LivePromotionSupportStatus.NEEDS_SYSTEM_TOGGLE -> QuadPromo(
                                "Enable in Settings",
                                semantics.topSetAmberContainer,
                                semantics.topSetAmberOnContainer,
                                "Allow Live Updates in System Settings for status pill"
                            )
                            LivePromotionSupportStatus.STANDARD_PRE_ANDROID_16 -> QuadPromo(
                                "Standard Ongoing",
                                fieldBg,
                                secondaryInk,
                                "Ongoing chronometer notification (Android < 16)"
                            )
                        }
                        SettingsActionRow(
                            icon = Icons.Rounded.NotificationsActive,
                            iconTint = if (permissionSnapshot.promotionStatus == LivePromotionSupportStatus.PROMOTED_READY) {
                                semantics.optimalGreen
                            } else {
                                accent
                            },
                            title = "Live Pill & Lockscreen Alerts",
                            subtitle = promoSubtitle,
                            trailingBadgeText = promoBadge,
                            trailingBadgeBg = promoBg,
                            trailingBadgeFg = promoFg,
                            showChevron = true,
                            onClick = { LiveNotificationPermissionHelper.openPromotionSettings(context) }
                        )

                        SettingsGroupDivider()

                        // Row 3: Live Workout Status Pill Toggle
                        SettingsToggleRow(
                            icon = Icons.Rounded.FitnessCenter,
                            iconTint = accent,
                            title = "Live Workout Status Pill",
                            subtitle = "Show ongoing workout in status bar & lockscreen",
                            checked = state.notificationSettings.liveWorkoutPillEnabled,
                            onCheckedChange = viewModel::setLiveWorkoutPillEnabled
                        )

                        SettingsGroupDivider()

                        // Row 4: Live Rest Timer Pill Toggle
                        SettingsToggleRow(
                            icon = Icons.Rounded.Timer,
                            iconTint = semantics.zone2Cyan,
                            title = "Live Rest Timer Pill",
                            subtitle = "Promote rest countdown to status bar & lockscreen pill",
                            checked = state.notificationSettings.liveRestTimerPillEnabled,
                            onCheckedChange = viewModel::setLiveRestTimerPillEnabled
                        )

                        SettingsGroupDivider()

                        // Row 5: Lockscreen Details Toggle
                        SettingsToggleRow(
                            icon = Icons.Rounded.LockOpen,
                            iconTint = semantics.plyoViolet,
                            title = "Lockscreen Details",
                            subtitle = if (state.notificationSettings.showLockscreenDetails) {
                                "Public: full exercise & timer details on lockscreen"
                            } else {
                                "Private: hides workout details while device is locked"
                            },
                            checked = state.notificationSettings.showLockscreenDetails,
                            onCheckedChange = viewModel::setShowLockscreenDetails
                        )

                        SettingsGroupDivider()

                        // Row 6: Unfinished Workout Inactivity Reminder
                        SettingsToggleRow(
                            icon = Icons.Rounded.NotificationsActive,
                            iconTint = semantics.topSetAmber,
                            title = "Unfinished Workout Reminder",
                            subtitle = "Ping if no set is logged while a session is active",
                            checked = state.notificationSettings.unfinishedWorkoutReminderEnabled,
                            onCheckedChange = viewModel::setUnfinishedWorkoutReminderEnabled
                        )

                        AnimatedVisibility(visible = state.notificationSettings.unfinishedWorkoutReminderEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UnfinishedWorkoutReminderCalculator.TIMEOUT_OPTIONS_MINUTES.forEach { mins ->
                                    val selected = state.notificationSettings.unfinishedWorkoutTimeoutMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .colorOsInteractiveSurface(
                                                shape = pillShape,
                                                backgroundColor = if (selected) accent else fieldBg,
                                                contourStyle = if (selected) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                                                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                                haptic = IrisHaptic.Selection,
                                                withGlow = true,
                                                onClick = { viewModel.setUnfinishedWorkoutTimeoutMinutes(mins) }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${mins}m",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (selected) Color.White else primaryInk,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        SettingsGroupDivider()

                        // Row 7: Test Live Pill (15s)
                        SettingsActionRow(
                            icon = Icons.Rounded.PlayCircleOutline,
                            iconTint = accent,
                            title = "Test Live Pill (15s)",
                            subtitle = "Post a 15s promoted countdown to verify status bar & lockscreen",
                            showChevron = true,
                            haptic = IrisHaptic.Confirm,
                            onClick = viewModel::triggerTestLivePill
                        )

                        if (!state.testPillFeedback.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = 10.dp)
                                    .clip(inputShape)
                                    .background(accent.copy(alpha = if (isDark) 0.16f else 0.10f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = state.testPillFeedback.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = primaryInk
                                )
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // GROUP 2 — APPEARANCE & DISPLAY
            // =========================================================================
            item(key = "group_appearance") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("Appearance & Display")
                    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        // Compact Theme Engine Picker
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Theme Engine",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryInk
                            )
                            UiStyle.entries.forEach { preset ->
                                CompactThemePresetRow(
                                    preset = preset,
                                    selected = state.themeSettings.uiStyle == preset,
                                    onClick = { viewModel.setUiStyle(preset) }
                                )
                            }
                        }

                        SettingsGroupDivider()

                        // Brightness Segmented Control
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Brightness",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryInk
                            )
                            AdaptiveSegmentedTabs(
                                options = DarkMode.entries.map { it.displayName },
                                selectedIndex = DarkMode.entries.indexOf(state.themeSettings.darkMode).coerceAtLeast(0),
                                onSelectedChange = { idx ->
                                    DarkMode.entries.getOrNull(idx)?.let(viewModel::setDarkMode)
                                }
                            )
                        }

                        SettingsGroupDivider()

                        SettingsToggleRow(
                            icon = Icons.Rounded.Brightness2,
                            iconTint = semantics.supersetIndigo,
                            title = "AMOLED Pure Black",
                            subtitle = "Forces #000000 canvas & #121214 cards in Dark Mode",
                            checked = state.themeSettings.amoledBlack,
                            onCheckedChange = viewModel::setAmoledBlack
                        )

                        SettingsGroupDivider()

                        SettingsToggleRow(
                            icon = Icons.Rounded.ScreenLockPortrait,
                            iconTint = semantics.topSetAmber,
                            title = "Keep Screen Awake",
                            subtitle = "Keeps screen on while logging sets on Today",
                            checked = state.themeSettings.keepScreenAwake,
                            onCheckedChange = viewModel::setKeepScreenAwake
                        )
                    }
                }
            }

            // =========================================================================
            // GROUP 3 — TRAINING & MESOCYCLE
            // =========================================================================
            item(key = "group_mesocycle") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val mesoSub = state.mesocycle?.let { "${it.name} · Week ${it.activeWeek}/7" }
                    SettingsSectionHeader(
                        title = "Training & Mesocycle",
                        trailingText = mesoSub
                    )
                    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Refresh,
                            iconTint = accent,
                            title = "Start New 7-Week Mesocycle",
                            subtitle = "Archive current wave and start fresh at Week 1",
                            showChevron = true,
                            onClick = { confirmAction = "NEW_MESO" }
                        )

                        SettingsGroupDivider()

                        SettingsActionRow(
                            icon = Icons.Rounded.Restore,
                            iconTint = semantics.zone2Cyan,
                            title = "Restore Default 99-Set Split",
                            subtitle = "Reset exercise templates & cues to Martin 2.0 defaults",
                            showChevron = true,
                            onClick = { confirmAction = "RESTORE_SEED" }
                        )

                        SettingsGroupDivider()

                        SettingsActionRow(
                            icon = Icons.Rounded.RestartAlt,
                            iconTint = semantics.sprintRose,
                            title = "Reset Current Logs",
                            titleColor = semantics.sprintRose,
                            subtitle = "Clear logged sets, cardio & body logs for active mesocycle",
                            showChevron = true,
                            onClick = { confirmAction = "RESET_MESO" }
                        )
                    }
                }
            }

            // =========================================================================
            // GROUP 4 — BACKUP & EXPORT
            // =========================================================================
            item(key = "group_backup") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("Backup & Export")
                    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Upload,
                            iconTint = accent,
                            title = "Export JSON Backup",
                            subtitle = "Save full offline backup of all mesocycles & settings",
                            showChevron = true,
                            onClick = { exportLauncher.launch("martin_2_0_backup.json") }
                        )

                        SettingsGroupDivider()

                        SettingsActionRow(
                            icon = Icons.Rounded.Download,
                            iconTint = semantics.optimalGreen,
                            title = "Import JSON Backup",
                            subtitle = "Restore from a previous Martin 2.0 backup file",
                            showChevron = true,
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) }
                        )

                        SettingsGroupDivider()

                        SettingsActionRow(
                            icon = Icons.Rounded.TableChart,
                            iconTint = semantics.plyoViolet,
                            title = "Export Training CSV",
                            subtitle = "RFC 4180 spreadsheet export for Excel or Google Sheets",
                            showChevron = true,
                            onClick = {
                                val today = LocalDate.now().toString()
                                exportCsvLauncher.launch("martin2-logs-$today.csv")
                            }
                        )
                    }
                }
            }

            // =========================================================================
            // GROUP 5 — APP UPDATES & ABOUT
            // =========================================================================
            item(key = "group_updates") {
                val downloadState = state.downloadState
                val isUpdateBusy = downloadState is DownloadState.Checking ||
                    downloadState is DownloadState.Downloading ||
                    downloadState is DownloadState.Installing
                val canSaveToken = tokenInput.trim() != state.githubToken
                val chevronRotation by animateFloatAsState(
                    targetValue = if (tokenExpanded) 180f else 0f,
                    label = "tokenChevron"
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("App Updates & About")
                    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        // Row 1: App Version + status pill
                        val (statusText, statusBg, statusFg) = when (downloadState) {
                            DownloadState.Checking -> Triple(
                                "Checking...",
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            DownloadState.UpToDate -> Triple(
                                "Up to date",
                                semantics.optimalGreenContainer,
                                semantics.optimalGreenOnContainer
                            )
                            is DownloadState.Available -> Triple(
                                "Update available",
                                semantics.topSetAmberContainer,
                                semantics.topSetAmberOnContainer
                            )
                            is DownloadState.Downloading -> Triple(
                                "${(downloadState.progress * 100).toInt()}%",
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            is DownloadState.ReadyToInstall -> Triple(
                                "Ready to install",
                                semantics.optimalGreenContainer,
                                semantics.optimalGreenOnContainer
                            )
                            is DownloadState.Installing -> Triple(
                                "Installing...",
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            is DownloadState.Error -> Triple(
                                "Failed to check",
                                semantics.sprintRoseContainer,
                                semantics.sprintRoseOnContainer
                            )
                            DownloadState.Idle -> Triple(
                                "v${BuildConfig.VERSION_NAME}",
                                fieldBg,
                                secondaryInk
                            )
                        }
                        SettingsActionRow(
                            icon = Icons.Rounded.AutoAwesome,
                            iconTint = accent,
                            title = "App Version",
                            subtitle = "${BuildConfig.GITHUB_REPO_OWNER}/${BuildConfig.GITHUB_REPO_NAME}",
                            trailingBadgeText = statusText,
                            trailingBadgeBg = statusBg,
                            trailingBadgeFg = statusFg,
                            showChevron = false,
                            enabled = false,
                            onClick = {}
                        )

                        SettingsGroupDivider()

                        // Row 2: Check for Updates
                        SettingsActionRow(
                            icon = Icons.Rounded.SystemUpdate,
                            iconTint = accent,
                            title = when (downloadState) {
                                DownloadState.Checking -> "Checking GitHub Releases..."
                                is DownloadState.Downloading -> "Downloading · ${(downloadState.progress * 100).toInt()}%"
                                is DownloadState.Installing -> "Installing update..."
                                is DownloadState.ReadyToInstall -> "Install ${downloadState.release.tagName} Now"
                                else -> "Check for Updates"
                            },
                            subtitle = if (downloadState is DownloadState.ReadyToInstall) {
                                "Verified APK already cached · zero download wait"
                            } else {
                                "Fetch latest release APK directly from GitHub"
                            },
                            showChevron = !isUpdateBusy,
                            enabled = !isUpdateBusy,
                            haptic = IrisHaptic.Confirm,
                            onClick = {
                                if (downloadState is DownloadState.ReadyToInstall) {
                                    if (!ApkInstaller.canRequestPackageInstalls(context)) {
                                        ApkInstaller.openUnknownSourcesSettings(context)
                                    } else {
                                        viewModel.installReadyUpdate(downloadState.release, downloadState.apkFile)
                                    }
                                } else {
                                    viewModel.checkForUpdates()
                                }
                            }
                        )

                        SettingsGroupDivider()

                        // Row 2b: Auto-download updates on Wi-Fi
                        SettingsToggleRow(
                            icon = Icons.Rounded.Wifi,
                            iconTint = semantics.zone2Cyan,
                            title = "Auto-download updates on Wi-Fi",
                            subtitle = "Checks GitHub every 12h on Wi-Fi and pre-downloads verified APKs",
                            checked = state.autoDownloadOnWifi,
                            onCheckedChange = viewModel::setAutoDownloadOnWifi
                        )

                        SettingsGroupDivider()

                        // Row 2c: Silent install mode (Android 12+)
                        SettingsToggleRow(
                            icon = Icons.Rounded.Bolt,
                            iconTint = semantics.optimalGreen,
                            title = "Silent install mode (Android 12+)",
                            subtitle = "Uses PackageInstaller without prompts when permitted by Android",
                            checked = state.silentInstallEnabled,
                            onCheckedChange = viewModel::setSilentInstallEnabled
                        )

                        if (!canInstallUnknownApps) {
                            SettingsGroupDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.Security,
                                iconTint = semantics.topSetAmber,
                                title = "Allow \"Install unknown apps\"",
                                subtitle = "Required once for Martin 2.0 self-updates",
                                trailingBadgeText = "Grant",
                                trailingBadgeBg = semantics.topSetAmberContainer,
                                trailingBadgeFg = semantics.topSetAmberOnContainer,
                                showChevron = true,
                                onClick = { ApkInstaller.openUnknownSourcesSettings(context) }
                            )
                        }

                        if (downloadState is DownloadState.Error && downloadState.release == null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = 10.dp)
                                    .clip(inputShape)
                                    .background(semantics.sprintRoseContainer)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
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

                        SettingsGroupDivider()

                        // Row 3: Expandable GitHub Token
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .colorOsInteractiveSurface(
                                    shape = RoundedCornerShape(14.dp),
                                    backgroundColor = Color.Transparent,
                                    contourStyle = ColorOsContourStyle.NONE,
                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                    haptic = IrisHaptic.Tap,
                                    withGlow = true,
                                    onClick = { tokenExpanded = !tokenExpanded }
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            SettingsRowIcon(icon = Icons.Rounded.Key, tint = secondaryInk)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "GitHub Token",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryInk,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.githubToken.isNotBlank()) "PAT saved locally" else "Optional · private repo updates",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (state.githubToken.isNotBlank()) {
                                SemanticBadge(
                                    text = "Saved",
                                    containerColor = semantics.optimalGreenContainer,
                                    contentColor = semantics.optimalGreenOnContainer
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = if (tokenExpanded) "Collapse" else "Expand",
                                tint = secondaryInk,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation)
                            )
                        }

                        AnimatedVisibility(visible = tokenExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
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
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Fine-Grained PAT scoped strictly to Contents: Read-only.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = secondaryInk
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (state.githubToken.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .height(36.dp)
                                                .colorOsInteractiveSurface(
                                                    shape = pillShape,
                                                    backgroundColor = fieldBg,
                                                    contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                                    haptic = IrisHaptic.Tap,
                                                    withGlow = true,
                                                    onClick = {
                                                        tokenInput = ""
                                                        viewModel.saveGithubToken("")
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
                                            .height(36.dp)
                                            .colorOsInteractiveSurface(
                                                shape = pillShape,
                                                backgroundColor = if (canSaveToken) accent else fieldBg,
                                                contourStyle = if (canSaveToken) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                                                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                                haptic = IrisHaptic.Confirm,
                                                withGlow = canSaveToken,
                                                enabled = canSaveToken,
                                                onClick = { viewModel.saveGithubToken(tokenInput) }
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
                    }
                }
            }

            item(key = "settings_typography_attribution") {
                Text(
                    text = "Typography: OPPO Sans",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryInk.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    if (style.isColorOsFluid) {
        val pageBg = IrisTheme.colors.background
        IrisLargeTitleScaffold(
            title = "Settings",
            subtitle = "Live Alerts, Display & Mesocycle Data",
            scrollOffset = listState.titleScrollOffset(),
            navigationIcon = {
                IrisBackButton(onClick = onBack)
            },
            bottomBar = null
        ) { scaffoldPadding ->
            val merged = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 8.dp,
                bottom = maxOf(scaffoldPadding.calculateBottomPadding(), navBottomInset) + 36.dp
            )
            Box(modifier = Modifier.fillMaxSize()) {
                settingsListContent(merged) {
                    LargeTitle(horizontalPadding = 0.dp)
                }

                // Soft collapsed top-bar clearance scrim rendered strictly BEHIND IrisScaffold's
                // topBar overlay so `← Settings` stays 100% responsive while scrolled rows fade cleanly.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(statusTopInset + IrisTopBarDefaults.Height + 16.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to pageBg,
                                0.72f to pageBg.copy(alpha = 0.92f),
                                1.0f to Color.Transparent
                            )
                        )
                )

                // Soft bottom gesture-bar scrim so `Typography: OPPO Sans` never overlaps the pill
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(navBottomInset + 28.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    pageBg.copy(alpha = 0.85f),
                                    pageBg
                                )
                            )
                        )
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            settingsListContent(
                PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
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
private fun SettingsSectionHeader(
    title: String,
    trailingText: String? = null
) {
    val style = LocalAppStyle.current
    val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = secondaryInk,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall,
                color = secondaryInk,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsGroupDivider() {
    val isDark = LocalIsDarkTheme.current
    val hairlineColor = if (LocalAppStyle.current.isColorOsFluid) {
        if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    HorizontalDivider(
        modifier = Modifier.padding(start = 68.dp, end = 16.dp),
        thickness = 0.6.dp,
        color = hairlineColor
    )
}

@Composable
private fun SettingsRowIcon(
    icon: ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = Color.Unspecified,
    trailingBadgeText: String? = null,
    trailingBadgeBg: Color = Color.Unspecified,
    trailingBadgeFg: Color = Color.Unspecified,
    showChevron: Boolean = true,
    enabled: Boolean = true,
    haptic: IrisHaptic = IrisHaptic.Tap
) {
    val style = LocalAppStyle.current
    val primaryInk = if (titleColor != Color.Unspecified) {
        titleColor
    } else if (style.isColorOsFluid) {
        IrisTheme.colors.content
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (enabled) {
                    Modifier.colorOsInteractiveSurface(
                        shape = RoundedCornerShape(14.dp),
                        backgroundColor = Color.Transparent,
                        contourStyle = ColorOsContourStyle.NONE,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = haptic,
                        withGlow = true,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsRowIcon(icon = icon, tint = iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = primaryInk,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingBadgeText != null) {
            SemanticBadge(
                text = trailingBadgeText,
                containerColor = trailingBadgeBg,
                contentColor = trailingBadgeFg
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = secondaryInk.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val style = LocalAppStyle.current
    val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
    val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsRowIcon(icon = icon, tint = iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = primaryInk,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        AdaptiveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun CompactThemePresetRow(
    preset: UiStyle,
    selected: Boolean,
    onClick: () -> Unit
) {
    val style = LocalAppStyle.current
    val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
    val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
    val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
    val (bg, card, swatchAccent) = when (preset) {
        UiStyle.COLOR_OS_FLUID -> Triple(Color(0xFF0A0B0E), Color(0xFF191B1F), Color(0xFF007AFF))
        UiStyle.MATERIAL_YOU -> Triple(Color(0xFF111318), Color(0xFF1E2128), Color(0xFFA8C7FA))
        UiStyle.STEALTH_GYM -> Triple(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF145346))
    }

    val rowBg = if (selected) {
        accent.copy(alpha = 0.14f)
    } else if (style.isColorOsFluid) {
        IrisTheme.colors.field
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .colorOsInteractiveSurface(
                shape = RoundedCornerShape(16.dp),
                backgroundColor = rowBg,
                contourStyle = if (selected) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                haptic = IrisHaptic.Selection,
                withGlow = true,
                onClick = onClick
            )
            .then(
                if (!style.isColorOsFluid) {
                    Modifier.border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(16.dp)
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(bg)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(9.dp))
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(card),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = 3.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(swatchAccent)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = primaryInk,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Selected theme",
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private data class QuadPromo(
    val badge: String,
    val bg: Color,
    val fg: Color,
    val subtitle: String
)
