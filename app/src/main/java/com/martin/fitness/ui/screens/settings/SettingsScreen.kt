package com.martin.fitness.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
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
import com.martin.fitness.data.backup.drive.DriveFileMetadata
import com.martin.fitness.data.update.ApkInstaller
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.domain.UnfinishedWorkoutReminderCalculator
import com.martin.fitness.ui.components.AdaptiveBottomSheet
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
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.IrisTopBarDefaults
import dev.irisui.navigation.titleScrollOffset
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val driveState by viewModel.driveUiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val listState = rememberLazyListState()

    val primaryInk = IrisTheme.colors.content
    val secondaryInk = IrisTheme.colors.contentSecondary
    val accent = IrisTheme.colors.accent
    val fieldBg = IrisTheme.colors.field
    val pillShape = IrisTheme.shapes.pill
    val inputShape = IrisTheme.shapes.small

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
    var pendingRestoreSnapshot by remember { mutableStateOf<DriveFileMetadata?>(null) }
    var lastRestoreSnapshot by remember { mutableStateOf<DriveFileMetadata?>(null) }
    if (pendingRestoreSnapshot != null) {
        lastRestoreSnapshot = pendingRestoreSnapshot
    }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDriveConsentResult(result.resultCode, result.data)
    }

    LaunchedEffect(driveState.pendingConsentIntent) {
        val pending = driveState.pendingConsentIntent ?: return@LaunchedEffect
        viewModel.consumePendingDriveConsentIntent()
        runCatching {
            val request = IntentSenderRequest.Builder(pending.intentSender).build()
            driveConsentLauncher.launch(request)
        }.onFailure {
            viewModel.onDriveConsentResult(android.app.Activity.RESULT_CANCELED, null)
        }
    }

    var tokenExpanded by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf(state.githubToken) }
    var showToken by remember { mutableStateOf(false) }
    var isTokenFocused by remember { mutableStateOf(false) }

    LaunchedEffect(state.testPillFeedback, state.isLivePillActive) {
        permissionSnapshot = LiveNotificationPermissionHelper.inspect(context)
    }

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
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (largeTitle != null) {
                item(key = "iris_settings_header", contentType = "large_title") {
                    largeTitle()
                }
            }

            if (state.statusMessage != null) {
                item(key = "settings_status_banner", contentType = "status_banner") {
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
            item(key = "group_live_notifications", contentType = "settings_group") {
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

                        // Row 2: Live Pill & Lockscreen Promotion Status (single-line concise subtitle)
                        val (promoBadge, promoBg, promoFg, promoSubtitle) = when (permissionSnapshot.promotionStatus) {
                            LivePromotionSupportStatus.PROMOTED_READY -> QuadPromo(
                                "Promoted Ready",
                                semantics.optimalGreenContainer,
                                semantics.optimalGreenOnContainer,
                                if (permissionSnapshot.isLivePillActivelyPromoted) "Promoted active" else "System status"
                            )
                            LivePromotionSupportStatus.NEEDS_SYSTEM_TOGGLE -> QuadPromo(
                                "Enable in Settings",
                                semantics.topSetAmberContainer,
                                semantics.topSetAmberOnContainer,
                                "Promotion off"
                            )
                            LivePromotionSupportStatus.STANDARD_PRE_ANDROID_16 -> QuadPromo(
                                "Standard Ongoing",
                                fieldBg,
                                secondaryInk,
                                "System status"
                            )
                        }
                        SettingsActionRow(
                            icon = Icons.Rounded.NotificationsActive,
                            iconTint = if (permissionSnapshot.promotionStatus == LivePromotionSupportStatus.PROMOTED_READY) {
                                semantics.optimalGreen
                            } else {
                                accent
                            },
                            title = "Live Pill",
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

                        // Row 6: Inactivity Reminder
                        SettingsToggleRow(
                            icon = Icons.Rounded.NotificationsActive,
                            iconTint = semantics.topSetAmber,
                            title = "Inactivity Reminder",
                            subtitle = "Ping if no set is logged while a session is active",
                            checked = state.notificationSettings.unfinishedWorkoutReminderEnabled,
                            onCheckedChange = viewModel::setUnfinishedWorkoutReminderEnabled
                        )

                        AnimatedVisibility(visible = state.notificationSettings.unfinishedWorkoutReminderEnabled) {
                            val timeoutOptions = UnfinishedWorkoutReminderCalculator.TIMEOUT_OPTIONS_MINUTES
                            val selectedIdx = timeoutOptions
                                .indexOf(state.notificationSettings.unfinishedWorkoutTimeoutMinutes)
                                .coerceAtLeast(0)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = 12.dp)
                            ) {
                                AdaptiveSegmentedTabs(
                                    options = timeoutOptions.map { "${it}m" },
                                    selectedIndex = selectedIdx,
                                    onSelectedChange = { idx ->
                                        timeoutOptions.getOrNull(idx)?.let(viewModel::setUnfinishedWorkoutTimeoutMinutes)
                                    }
                                )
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
            item(key = "group_appearance", contentType = "settings_group") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("Appearance & Display")
                    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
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
            item(key = "group_mesocycle", contentType = "settings_group") {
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
                            subtitle = "Reset exercise templates & cues to Heracles defaults",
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
            // GROUP 4 — CLOUD & LOCAL BACKUP
            // =========================================================================
            item(key = "group_google_drive_backup", contentType = "settings_group") {
                val driveSettings = driveState.settings
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("Google Drive Backup")
                    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        if (!driveSettings.driveConnected) {
                            SettingsActionRow(
                                icon = Icons.Rounded.CloudUpload,
                                iconTint = accent,
                                title = "Connect Google Drive",
                                subtitle = if (driveState.isBusy) {
                                    driveState.busyLabel.ifBlank { "Connecting..." }
                                } else {
                                    "Private app-folder cloud backups"
                                },
                                trailingBadgeText = if (driveState.isBusy) "Working" else "Connect",
                                trailingBadgeBg = accent.copy(alpha = if (isDark) 0.18f else 0.12f),
                                trailingBadgeFg = accent,
                                showChevron = !driveState.isBusy,
                                onClick = { if (!driveState.isBusy) viewModel.connectGoogleDrive() }
                            )
                        } else {
                            LaunchedEffect(driveSettings.driveConnected) {
                                if (driveSettings.driveConnected) {
                                    viewModel.refreshDriveRemoteStatusIfConnected()
                                }
                            }
                            val needsReconnect = driveSettings.needsReconnect
                            val statusText = when {
                                driveState.isBusy -> driveState.busyLabel.ifBlank { "Syncing..." }
                                needsReconnect -> driveSettings.lastCloudBackupStatus.ifBlank { "Reconnect Google Drive" }
                                driveSettings.lastCloudBackupEpochMs > 0L ->
                                    "Last backup: ${formatCloudTimestamp(driveSettings.lastCloudBackupEpochMs)}"
                                driveState.isCheckingRemote -> "Checking Drive..."
                                driveState.hasVerifiedRemote && (driveState.remoteSnapshotCount ?: 0) == 0 ->
                                    "No backup yet"
                                else -> "Drive status unavailable"
                            }
                            val headerInteractive = needsReconnect && !driveState.isBusy
                            val accountEmail = driveSettings.driveAccountEmail.trim()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (headerInteractive) {
                                            Modifier.colorOsInteractiveSurface(
                                                shape = RoundedCornerShape(14.dp),
                                                backgroundColor = Color.Transparent,
                                                contourStyle = ColorOsContourStyle.NONE,
                                                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                                haptic = IrisHaptic.Tap,
                                                withGlow = true,
                                                onClick = { viewModel.connectGoogleDrive() }
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    SettingsRowIcon(
                                        icon = if (needsReconnect) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                                        tint = if (needsReconnect) semantics.topSetAmber else semantics.optimalGreen
                                    )
                                    Text(
                                        text = "Google Drive",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SemanticBadge(
                                        text = if (needsReconnect) "Action needed" else "Connected",
                                        containerColor = if (needsReconnect) {
                                            semantics.topSetAmberContainer
                                        } else {
                                            semantics.optimalGreenContainer
                                        },
                                        contentColor = if (needsReconnect) {
                                            semantics.topSetAmberOnContainer
                                        } else {
                                            semantics.optimalGreenOnContainer
                                        }
                                    )
                                    if (needsReconnect) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = secondaryInk.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (accountEmail.isNotEmpty()) {
                                        Text(
                                            text = accountEmail,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = primaryInk.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = secondaryInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(top = 4.dp, bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .colorOsInteractiveSurface(
                                            shape = pillShape,
                                            backgroundColor = if (driveState.isBusy) accent.copy(alpha = 0.45f) else accent,
                                            contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                            motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                            haptic = IrisHaptic.Confirm,
                                            enabled = !driveState.isBusy,
                                            onClick = viewModel::backUpToGoogleDriveNow
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudUpload,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (driveState.isBusy && driveState.busyLabel.isNotBlank()) {
                                                driveState.busyLabel
                                            } else {
                                                "Back Up Now"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .colorOsInteractiveSurface(
                                            shape = pillShape,
                                            backgroundColor = fieldBg,
                                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                            motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                            haptic = IrisHaptic.Selection,
                                            enabled = !driveState.isBusy,
                                            onClick = viewModel::openDriveRestoreSheet
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDownload,
                                            contentDescription = null,
                                            tint = primaryInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Restore",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryInk,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            SettingsGroupDivider()

                            SettingsToggleRow(
                                icon = Icons.Rounded.CloudSync,
                                iconTint = semantics.zone2Cyan,
                                title = "Auto-Backup on Wi-Fi",
                                subtitle = "Daily backup on Wi-Fi when battery isn't low",
                                checked = driveSettings.autoBackupOnWifiEnabled,
                                enabled = !driveState.isBusy,
                                onCheckedChange = viewModel::setAutoBackupOnWifi
                            )

                            SettingsGroupDivider()

                            SettingsActionRow(
                                icon = Icons.Rounded.CloudOff,
                                iconTint = semantics.sprintRose,
                                title = "Disconnect Google Drive",
                                titleColor = semantics.sprintRose,
                                subtitle = "Revokes app access · keeps existing cloud files",
                                showChevron = false,
                                enabled = !driveState.isBusy,
                                onClick = {
                                    if (!driveState.isBusy) {
                                        confirmAction = "DISCONNECT_DRIVE"
                                    }
                                }
                            )
                        }
                    }
                }
            }

            item(key = "group_backup", contentType = "settings_group") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsSectionHeader("Local Backup & Export")
                    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Upload,
                            iconTint = accent,
                            title = "Export JSON Backup",
                            subtitle = "Save full offline backup of all mesocycles & settings",
                            showChevron = true,
                            onClick = { exportLauncher.launch("heracles_backup.json") }
                        )

                        SettingsGroupDivider()

                        SettingsActionRow(
                            icon = Icons.Rounded.Download,
                            iconTint = semantics.optimalGreen,
                            title = "Import JSON Backup",
                            subtitle = "Restore from a previous Heracles backup file",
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
                                exportCsvLauncher.launch("heracles-logs-$today.csv")
                            }
                        )
                    }
                }
            }

            // =========================================================================
            // GROUP 5 — APP UPDATES & ABOUT
            // =========================================================================
            item(key = "group_updates", contentType = "settings_group") {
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

                        // Row 2: Check / 1-Tap Update (shares PackageInstaller pipeline with notifications)
                        SettingsActionRow(
                            icon = Icons.Rounded.SystemUpdate,
                            iconTint = accent,
                            title = when (downloadState) {
                                DownloadState.Checking -> "Checking GitHub Releases..."
                                is DownloadState.Downloading -> "Downloading · ${(downloadState.progress * 100).toInt()}%"
                                is DownloadState.Installing -> "Installing update..."
                                is DownloadState.Available -> "Update to ${downloadState.release.tagName}"
                                is DownloadState.ReadyToInstall -> "Install ${downloadState.release.tagName} Now"
                                else -> "Check for Updates"
                            },
                            subtitle = when (downloadState) {
                                is DownloadState.ReadyToInstall -> "Verified APK ready · 1-tap PackageInstaller update"
                                is DownloadState.Available -> "Tap to download & self-install directly from GitHub"
                                else -> "Fetch latest release APK directly from GitHub"
                            },
                            showChevron = !isUpdateBusy,
                            enabled = !isUpdateBusy,
                            haptic = IrisHaptic.Confirm,
                            onClick = {
                                when (downloadState) {
                                    is DownloadState.ReadyToInstall -> {
                                        if (!ApkInstaller.canRequestPackageInstalls(context)) {
                                            ApkInstaller.openUnknownSourcesSettings(context)
                                        } else {
                                            viewModel.startOneTapUpdate(downloadState.release)
                                        }
                                    }
                                    is DownloadState.Available -> {
                                        if (!ApkInstaller.canRequestPackageInstalls(context)) {
                                            ApkInstaller.openUnknownSourcesSettings(context)
                                        } else {
                                            viewModel.startOneTapUpdate(downloadState.release)
                                        }
                                    }
                                    else -> viewModel.checkForUpdates()
                                }
                            }
                        )

                        SettingsGroupDivider()

                        // Row 2b: Auto-Check for Updates (periodic WorkManager release check + notification)
                        SettingsToggleRow(
                            icon = Icons.Rounded.Wifi,
                            iconTint = semantics.zone2Cyan,
                            title = "Auto-Check for Updates",
                            subtitle = "Checks every 12h & notifies on new releases",
                            checked = state.autoCheckUpdatesEnabled,
                            onCheckedChange = viewModel::setAutoCheckUpdatesEnabled
                        )

                        if (!canInstallUnknownApps) {
                            SettingsGroupDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.Security,
                                iconTint = semantics.topSetAmber,
                                title = "Allow \"Install unknown apps\"",
                                subtitle = "Required once for Heracles self-updates",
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
                                        .colorOsContour(
                                            shape = inputShape,
                                            style = ColorOsContourStyle.RECESSED_PILL,
                                            isDark = isDark,
                                            accentFocusColor = accent,
                                            focused = isTokenFocused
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

            item(key = "settings_typography_attribution", contentType = "attribution") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Typography: OPPO Sans",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Exercise data by RepDB (repdb.co)",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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
            top = scaffoldPadding.calculateTopPadding(),
            bottom = maxOf(scaffoldPadding.calculateBottomPadding(), navBottomInset) + 40.dp
        )
        settingsListContent(merged) {
            LargeTitle(horizontalPadding = 0.dp)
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
        "DISCONNECT_DRIVE" -> Triple(
            "Disconnect Google Drive?",
            "Revokes Heracles access and stops daily Wi-Fi backups. Existing snapshots in your Drive app folder are kept.",
            { viewModel.disconnectGoogleDrive() }
        )
        else -> Triple(
            "Restore Default 99-Set Split?",
            "Resets all exercise names, sets, and biomechanical cues back to Heracles defaults.",
            { viewModel.restoreDefaultSeedProgram() }
        )
    }

    AdaptiveDialog(
        visible = confirmAction != null,
        onDismissRequest = { confirmAction = null },
        title = confirmTitle,
        message = confirmBody,
        confirmText = if (activeConfirm == "DISCONNECT_DRIVE") "Disconnect" else "Confirm",
        destructive = activeConfirm != "NEW_MESO",
        onConfirm = {
            onConfirmCallback()
            confirmAction = null
        }
    )

    // Hoisted Restore Snapshot Picker Sheet (outside OverlayPortal; IrisBottomSheet already applies navigationBarsPadding)
    AdaptiveBottomSheet(
        visible = driveState.showRestoreSheet,
        onDismissRequest = viewModel::dismissDriveRestoreSheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Restore from Google Drive",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = primaryInk
                )
                Text(
                    text = "Choose a cloud snapshot from your private app folder",
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryInk
                )
            }

            if (driveState.snapshots.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(fieldBg)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "No cloud backups found yet. Tap Back Up Now to upload your first snapshot.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryInk
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = driveState.snapshots,
                        key = { it.id }
                    ) { snapshot ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .colorOsInteractiveSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    backgroundColor = fieldBg,
                                    contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                    haptic = IrisHaptic.Selection,
                                    onClick = {
                                        viewModel.dismissDriveRestoreSheet()
                                        pendingRestoreSnapshot = snapshot
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsRowIcon(icon = Icons.Rounded.CloudDownload, tint = accent)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = formatIsoCloudTimestamp(snapshot.modifiedTime),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = snapshot.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatFileSizeShort(snapshot.sizeBytes),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryInk,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    val restoreTarget = pendingRestoreSnapshot ?: lastRestoreSnapshot
    AdaptiveDialog(
        visible = pendingRestoreSnapshot != null,
        onDismissRequest = { pendingRestoreSnapshot = null },
        title = "Restore Cloud Backup?",
        message = if (restoreTarget != null) {
            "Replaces local workouts, supplements, and settings with the snapshot from ${formatIsoCloudTimestamp(restoreTarget.modifiedTime)}. Your cloud backups stay safe."
        } else {
            "Replaces local data with the selected cloud backup."
        },
        confirmText = "Restore",
        destructive = true,
        onConfirm = {
            pendingRestoreSnapshot?.let(viewModel::restoreDriveSnapshot)
            pendingRestoreSnapshot = null
        }
    )
}

private fun formatCloudTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "Never"
    val zoned = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    return if (zoned.toLocalDate() == today) {
        "Today, ${zoned.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))}"
    } else {
        zoned.format(DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.getDefault()))
    }
}

private fun formatIsoCloudTimestamp(iso: String): String {
    val parsed = runCatching { Instant.parse(iso) }.getOrNull() ?: return iso.ifBlank { "Cloud Snapshot" }
    val zoned = parsed.atZone(ZoneId.systemDefault())
    return zoned.format(DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm", Locale.getDefault()))
}

private fun formatFileSizeShort(bytes: Long): String = when {
    bytes <= 0L -> "—"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    trailingText: String? = null
) {
    val secondaryInk = IrisTheme.colors.contentSecondary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = secondaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall,
                color = secondaryInk.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsGroupDivider() {
    val isDark = LocalIsDarkTheme.current
    val hairlineColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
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
    val primaryInk = if (titleColor != Color.Unspecified) titleColor else IrisTheme.colors.content
    val secondaryInk = IrisTheme.colors.contentSecondary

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
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = primaryInk,
                maxLines = 2,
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
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val primaryInk = IrisTheme.colors.content
    val secondaryInk = IrisTheme.colors.contentSecondary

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
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = primaryInk,
                maxLines = 2,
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
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

private data class QuadPromo(
    val badge: String,
    val bg: Color,
    val fg: Color,
    val subtitle: String
)
