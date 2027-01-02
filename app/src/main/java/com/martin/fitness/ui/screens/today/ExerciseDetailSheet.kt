package com.martin.fitness.ui.screens.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.martin.fitness.domain.CatalogEquipment
import com.martin.fitness.domain.CatalogExercise
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.components.AdaptiveBottomSheet
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import dev.irisui.content.IrisCard
import dev.irisui.content.IrisDivider
import dev.irisui.content.IrisTagPill
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import kotlinx.coroutines.delay

private val SENTENCE_SPLIT_REGEX = Regex("(?<=\\.)\\s+")

/**
 * Data payload for the Exercise Detail ("How-To") sheet.
 * Works seamlessly for both RepDB catalog items and custom / planned lifts.
 */
data class ExerciseDetailPayload(
    val title: String,
    val catalogExercise: CatalogExercise?,
    val fallbackPrimaryMuscle: MuscleGroup,
    val fallbackSetupCue: String = "",
    val canSwapDirectly: Boolean = false
)

/**
 * Exercise Detail ("How-To") bottom sheet (hoisted outside OverlayPortal):
 * - Lazy-loads `mediaStartUrl` & `mediaPeakUrl` via Coil with persistent disk cache at full card resolution
 * - Clips the RepDB pose illustration itself to `RoundedCornerShape(16.dp)` with the pause/phase pill anchored inside the frame
 * - Crossfades smoothly between poses purely on the GPU (`graphicsLayer { alpha }`, 1100 ms loop) ONLY once both poses are loaded
 * - Pauses automatically when lifecycle is not `RESUMED` and on tap
 * - Applies AMOLED-friendly `ColorFilter.colorMatrix` brightness dimming (~0.80) in Dark/AMOLED mode
 * - Falls back gracefully to the Iris SVG `DualMuscleSilhouette` (primary + secondary highlights) while loading or offline
 * - Pins a direct "Swap to this" bottom CTA when opened from `SmartSwapSheet` so it's immediately reachable without scrolling
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailSheet(
    visible: Boolean,
    payload: ExerciseDetailPayload?,
    onSwapToThis: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    AdaptiveBottomSheet(
        visible = visible && payload != null,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        val data = payload ?: return@AdaptiveBottomSheet
        val cleanTitle = TrainingCalculators.cleanExerciseDisplayName(data.title)
        val colors = IrisTheme.colors
        val isDark = LocalIsDarkTheme.current
        val catalog = data.catalogExercise
        val primaryMuscles = catalog?.primaryMuscles?.takeIf { it.isNotEmpty() }
            ?: listOf(data.fallbackPrimaryMuscle)
        val secondaryMuscles = catalog?.secondaryMuscles.orEmpty()
        val instructions = catalog?.instructions?.takeIf { it.isNotEmpty() }
            ?: data.fallbackSetupCue
                .split(SENTENCE_SPLIT_REGEX)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        val showPinnedSwapCta = data.canSwapDirectly && onSwapToThis != null

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
                .padding(top = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = if (showPinnedSwapCta) 14.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header + Metadata Tags (wrapping cleanly via FlowRow)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = cleanTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        catalog?.let {
                            IrisTagPill(text = it.equipment.displayName, emphasized = true)
                        }
                        primaryMuscles.firstOrNull()?.let { primary ->
                            IrisTagPill(text = primary.displayName)
                        }
                        if (catalog?.isUnilateral == true) {
                            IrisTagPill(text = "Unilateral")
                        }
                        if (catalog?.isBodyweight == true && catalog.equipment != CatalogEquipment.BODYWEIGHT) {
                            IrisTagPill(text = "Bodyweight")
                        }
                    }
                }

                // Animated start <-> peak Preview (or loading/offline SVG anatomical fallback)
                if (catalog != null && catalog.hasMediaPreview) {
                    AnimatedPosePreviewCard(
                        startUrl = catalog.mediaStartUrl!!,
                        peakUrl = catalog.mediaPeakUrl!!,
                        exerciseName = cleanTitle,
                        primaryMuscles = primaryMuscles,
                        secondaryMuscles = secondaryMuscles,
                        isDark = isDark
                    )
                }

                // Anatomical Muscle Focus Card (Primary + Secondary SVG Silhouette)
                IrisCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DualMuscleSilhouette(
                            muscleGroups = primaryMuscles,
                            secondaryMuscleGroups = secondaryMuscles,
                            modifier = Modifier.size(width = 104.dp, height = 104.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MuscleLegendGroup(
                                label = "Primary",
                                dotColor = colors.accent,
                                muscles = primaryMuscles.joinToString(", ") { it.shortLegendLabel() }
                            )
                            if (secondaryMuscles.isNotEmpty()) {
                                MuscleLegendGroup(
                                    label = "Secondary",
                                    dotColor = colors.accent.copy(alpha = 0.42f),
                                    muscles = secondaryMuscles.joinToString(", ") { it.shortLegendLabel() }
                                )
                            }
                        }
                    }
                }

                // Concise Step-by-Step Form Cues
                if (instructions.isNotEmpty()) {
                    Text(
                        text = "Form Cues",
                        style = IrisTheme.typography.sectionHeader,
                        color = colors.contentSecondary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    IrisCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            instructions.forEachIndexed { index, step ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent.copy(alpha = if (isDark) 0.20f else 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = colors.accentText
                                        )
                                    }
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.content,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pinned direct "Swap to this" CTA when opened from SmartSwapSheet via ⓘ
            if (showPinnedSwapCta) {
                IrisDivider(start = 20.dp, end = 20.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp, bottom = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .colorOsInteractiveSurface(
                                shape = IrisTheme.shapes.pill,
                                backgroundColor = colors.accent,
                                contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                motionMode = ColorOsMotionMode.FLOATING_2D,
                                haptic = IrisHaptic.Confirm,
                                withGlow = true,
                                onClick = { onSwapToThis?.invoke(cleanTitle) }
                            )
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = "Swap to $cleanTitle",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedPosePreviewCard(
    startUrl: String,
    peakUrl: String,
    exerciseName: String,
    primaryMuscles: List<MuscleGroup>,
    secondaryMuscles: List<MuscleGroup>,
    isDark: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = IrisTheme.colors

    var isLifecycleResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isLifecycleResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val startRequest = remember(startUrl) {
        ImageRequest.Builder(context)
            .data(startUrl)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .build()
    }
    val peakRequest = remember(peakUrl) {
        ImageRequest.Builder(context)
            .data(peakUrl)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    val startPainter = rememberAsyncImagePainter(model = startRequest)
    val peakPainter = rememberAsyncImagePainter(model = peakRequest)

    val startLoaded = startPainter.state is AsyncImagePainter.State.Success
    val peakLoaded = peakPainter.state is AsyncImagePainter.State.Success
    val startFailed = startPainter.state is AsyncImagePainter.State.Error
    val peakFailed = peakPainter.state is AsyncImagePainter.State.Error
    val bothLoaded = startLoaded && peakLoaded
    val anyLoaded = startLoaded || peakLoaded
    val mediaUnavailable = startFailed && peakFailed

    // Derive exact illustration aspect ratio from loaded painter so RoundedCornerShape(16.dp)
    // clips the actual RepDB artwork tightly (and the pause pill anchors inside the artwork itself).
    val illustrationAspectRatio = remember(startPainter.state, peakPainter.state) {
        val size = when {
            startLoaded && startPainter.intrinsicSize.isSpecified -> startPainter.intrinsicSize
            peakLoaded && peakPainter.intrinsicSize.isSpecified -> peakPainter.intrinsicSize
            else -> null
        }
        if (size != null && size.width > 0f && size.height > 0f) {
            (size.width / size.height).coerceIn(0.75f, 1.65f)
        } else {
            1f
        }
    }

    var isPaused by remember(startUrl, peakUrl) { mutableStateOf(false) }
    var showPeak by remember(startUrl, peakUrl) { mutableStateOf(false) }

    // Start the 1100 ms crossfade loop ONLY once both start & peak poses are loaded,
    // and automatically pause when lifecycle is not RESUMED or user taps to pause.
    LaunchedEffect(bothLoaded, isPaused, isLifecycleResumed, startUrl, peakUrl) {
        if (!bothLoaded || isPaused || !isLifecycleResumed) return@LaunchedEffect
        while (true) {
            delay(1_100L)
            showPeak = !showPeak
        }
    }

    // Handle partial load (if start failed but peak loaded, show peak; otherwise blend smoothly on GPU)
    val targetPeakAlpha = when {
        bothLoaded -> if (showPeak) 1f else 0f
        peakLoaded && !startLoaded -> 1f
        else -> 0f
    }
    val peakAlpha by animateFloatAsState(
        targetValue = targetPeakAlpha,
        animationSpec = tween(durationMillis = 360),
        label = "posePeakAlpha"
    )
    val startAlpha = if (startLoaded) (1f - peakAlpha).coerceIn(0f, 1f) else 0f

    // AMOLED-friendly ~0.80 brightness ColorFilter in Dark/AMOLED so light-background WebPs never glare
    val amoledDimFilter = remember(isDark) {
        if (isDark) {
            ColorFilter.colorMatrix(
                ColorMatrix().apply { setToScale(0.80f, 0.80f, 0.80f, 1f) }
            )
        } else {
            null
        }
    }

    val containerShape = RoundedCornerShape(20.dp)
    val imageShape = RoundedCornerShape(16.dp)
    val containerBg = if (isDark) colors.surface else Color(0xFFF3F4F6)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp)
            .clip(containerShape)
            .background(containerBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = bothLoaded
            ) {
                isPaused = !isPaused
            }
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        // Loading / offline anatomical silhouette placeholder (zero blank rectangle while fetching or offline)
        if (!anyLoaded) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DualMuscleSilhouette(
                    muscleGroups = primaryMuscles,
                    secondaryMuscleGroups = secondaryMuscles,
                    modifier = Modifier.size(width = 132.dp, height = 132.dp)
                )
                Text(
                    text = if (mediaUnavailable) "Offline preview · Muscle map active" else "Loading pose preview…",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.contentSecondary
                )
            }
        }

        // Tight aspect-matched frame clipping the RepDB pose illustration itself to RoundedCornerShape(16.dp)
        // with the interactive Start/Peak pill anchored neatly inside the rounded illustration frame.
        if (!mediaUnavailable) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(illustrationAspectRatio, matchHeightConstraintsFirst = true)
                    .clip(imageShape)
            ) {
                Image(
                    painter = startPainter,
                    contentDescription = "$exerciseName start position",
                    contentScale = ContentScale.Crop,
                    colorFilter = amoledDimFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = startAlpha }
                )
                Image(
                    painter = peakPainter,
                    contentDescription = "$exerciseName peak position",
                    contentScale = ContentScale.Crop,
                    colorFilter = amoledDimFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = if (peakLoaded) peakAlpha else 0f }
                )

                if (bothLoaded) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(IrisTheme.shapes.pill)
                            .background(
                                if (isDark) Color.Black.copy(alpha = 0.64f)
                                else Color.Black.copy(alpha = 0.54f)
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (isPaused) "Resume preview" else "Pause preview",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = when {
                                isPaused -> "Paused"
                                showPeak -> "Peak"
                                else -> "Start"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

private fun MuscleGroup.shortLegendLabel(): String = when (this) {
    MuscleGroup.UPPER_MID_BACK -> "Upper/Mid Back"
    MuscleGroup.LATS -> "Lats"
    else -> displayName
}

@Composable
private fun MuscleLegendGroup(
    label: String,
    dotColor: Color,
    muscles: String
) {
    val colors = IrisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.contentSecondary
            )
        }
        Text(
            text = muscles,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = colors.content,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
