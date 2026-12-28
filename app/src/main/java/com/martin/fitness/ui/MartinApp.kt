package com.martin.fitness.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.components.AdaptiveBottomBar
import com.martin.fitness.ui.components.LocalTopOverlayPadding
import com.martin.fitness.ui.components.MainTab
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.ThemeQuickSwitcherSheet
import com.martin.fitness.ui.components.UpdateAvailableSheet
import com.martin.fitness.ui.screens.cardio.CardioPlyoScreen
import com.martin.fitness.ui.screens.plan.PlanCuesScreen
import com.martin.fitness.ui.screens.prs.PrsVolumeScreen
import com.martin.fitness.ui.screens.today.TodayScreen
import com.martin.fitness.ui.theme.ColorOsGlassPillButton
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalHazeState
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.NavBarStyle
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.theme.UiStyle
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class)
@Composable
fun MartinApp(
    themeSettings: ThemeSettings,
    activeWeek: Int,
    updateDownloadState: DownloadState,
    onSelectUiStyle: (UiStyle) -> Unit,
    onSelectDarkMode: (DarkMode) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onStartUpdateDownload: (AppUpdateRelease) -> Unit,
    onDismissUpdatePrompt: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MainTab.TODAY.route
    val currentTab = MainTab.entries.firstOrNull { it.route == currentRoute } ?: MainTab.TODAY
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val waveSpec = TrainingCalculators.weekWaveSpec(activeWeek)

    val hazeState = remember { HazeState() }
    var showThemeSheet by remember { mutableStateOf(false) }

    val navigateToTab: (MainTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isColorOs = style.isColorOsFluid
    val isFloatingBar = style.navBarStyle == NavBarStyle.FLOATING_PILL
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        if (isColorOs) {
            val density = LocalDensity.current
            var headerHeightDp by remember { mutableStateOf(156.dp) }
            val collapsedFraction = scrollBehavior.state.collapsedFraction
            val headerBg = MaterialTheme.colorScheme.background

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(headerBg)
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
            ) {
                // Full-bleed scrolling screens behind BOTH collapsing frosted header and floating island
                CompositionLocalProvider(LocalTopOverlayPadding provides (headerHeightDp + 6.dp)) {
                    NavHost(
                        navController = navController,
                        startDestination = MainTab.TODAY.route,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(MainTab.TODAY.route) {
                            TodayScreen(
                                keepScreenAwake = themeSettings.keepScreenAwake,
                                onOpenCardioTab = { navigateToTab(MainTab.CARDIO_PLYO) }
                            )
                        }
                        composable(MainTab.CARDIO_PLYO.route) {
                            CardioPlyoScreen()
                        }
                        composable(MainTab.PRS_VOLUME.route) {
                            PrsVolumeScreen()
                        }
                        composable(MainTab.PLAN_CUES.route) {
                            PlanCuesScreen()
                        }
                    }
                }

                // ColorOS 17 Collapsing Large Header with Progressive Vertical Blur
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .onSizeChanged { size ->
                            val measured = with(density) { size.height.toDp() }
                            if (collapsedFraction < 0.05f && measured > 80.dp) {
                                headerHeightDp = measured
                            }
                        }
                        .hazeEffect(
                            state = hazeState,
                            style = HazeMaterials.ultraThin(headerBg)
                        ) {
                            progressive = HazeProgressive.verticalGradient(
                                startIntensity = 1f,
                                endIntensity = 0f
                            )
                        }
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    headerBg.copy(alpha = if (isDark) 0.72f else 0.78f),
                                    headerBg.copy(alpha = if (isDark) 0.35f else 0.42f),
                                    Color.Transparent
                                )
                            )
                        )
                ) {
                    LargeTopAppBar(
                        scrollBehavior = scrollBehavior,
                        colors = TopAppBarDefaults.largeTopAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        title = {
                            val titleFontSize = (30f - (10f * collapsedFraction)).sp
                            Column {
                                if (collapsedFraction < 0.45f) {
                                    Text(
                                        text = "MARTIN 2.0",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp
                                    )
                                }
                                Text(
                                    text = currentTab.label,
                                    fontSize = titleFontSize,
                                    lineHeight = (titleFontSize.value + 4f).sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp,
                                    maxLines = 1
                                )
                            }
                        },
                        actions = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                ColorOsGlassPillButton(
                                    onClick = { navigateToTab(MainTab.TODAY) },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                                        alpha = if (isDark) 0.85f else 0.92f
                                    )
                                ) {
                                    Text(
                                        text = "W$activeWeek • ${waveSpec.rirTarget}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                ColorOsGlassPillButton(
                                    onClick = { showThemeSheet = true },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                                        alpha = if (isDark) 0.85f else 0.92f
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = "Quick Theme Switcher",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    )
                }

                // ColorOS 17 Global Floating Island + Bottom Progressive Scrim
                AdaptiveBottomBar(
                    currentTab = currentTab,
                    onSelectTab = navigateToTab,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        } else {
            // MATERIAL_YOU and STEALTH_GYM remain untouched
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Martin 2.0",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(8.dp))
                                SemanticBadge(
                                    text = "W$activeWeek • ${waveSpec.rirTarget}",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { showThemeSheet = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = "Quick Theme Switcher",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isFloatingBar) {
                        AdaptiveBottomBar(
                            currentTab = currentTab,
                            onSelectTab = navigateToTab
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = MainTab.TODAY.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = if (isFloatingBar) 0.dp else innerPadding.calculateBottomPadding())
                    ) {
                        composable(MainTab.TODAY.route) {
                            TodayScreen(
                                keepScreenAwake = themeSettings.keepScreenAwake,
                                onOpenCardioTab = { navigateToTab(MainTab.CARDIO_PLYO) }
                            )
                        }
                        composable(MainTab.CARDIO_PLYO.route) {
                            CardioPlyoScreen()
                        }
                        composable(MainTab.PRS_VOLUME.route) {
                            PrsVolumeScreen()
                        }
                        composable(MainTab.PLAN_CUES.route) {
                            PlanCuesScreen()
                        }
                    }

                    if (isFloatingBar) {
                        AdaptiveBottomBar(
                            currentTab = currentTab,
                            onSelectTab = navigateToTab,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }

    if (showThemeSheet) {
        ThemeQuickSwitcherSheet(
            settings = themeSettings,
            onSelectStyle = onSelectUiStyle,
            onSelectDarkMode = onSelectDarkMode,
            onToggleAmoled = onToggleAmoled,
            onDismiss = { showThemeSheet = false }
        )
    }

    if (
        updateDownloadState is DownloadState.Available ||
        updateDownloadState is DownloadState.Downloading ||
        updateDownloadState is DownloadState.ReadyToInstall
    ) {
        UpdateAvailableSheet(
            state = updateDownloadState,
            onStartDownload = onStartUpdateDownload,
            onDismiss = onDismissUpdatePrompt
        )
    }
}
