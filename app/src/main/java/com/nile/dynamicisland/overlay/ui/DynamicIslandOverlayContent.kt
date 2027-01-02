package com.nile.dynamicisland.overlay.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.nile.dynamicisland.core.model.ActivityKind
import com.nile.dynamicisland.core.model.CutoutInfo
import com.nile.dynamicisland.core.model.IslandActivity
import com.nile.dynamicisland.core.model.IslandMode
import com.nile.dynamicisland.core.model.IslandSettings
import com.nile.dynamicisland.core.model.IslandUiState
import com.nile.dynamicisland.core.state.IslandGeometry
import com.nile.dynamicisland.overlay.ui.activities.ActivityGlyph
import com.nile.dynamicisland.overlay.ui.activities.CompactTrailingContent
import com.nile.dynamicisland.overlay.ui.activities.ExpandedActivityCard
import com.nile.dynamicisland.overlay.ui.activities.PrivacyDots
import com.nile.dynamicisland.overlay.ui.shapes.SquircleShape
import com.nile.dynamicisland.overlay.ui.shapes.drawGooeyBridge
import kotlinx.coroutines.delay

@Composable
fun DynamicIslandOverlayContent(
    uiState: IslandUiState,
    settings: IslandSettings,
    geometry: IslandGeometry,
    cutout: CutoutInfo,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onSwipeHorizontal: (Int) -> Unit,
    onTapBubble: () -> Unit,
    onTogglePlayPause: (String) -> Unit,
    onSkipPrev: (IslandActivity) -> Unit,
    onSkipNext: (IslandActivity) -> Unit,
    onSeek: (String, Float) -> Unit,
    onAcceptCall: (String) -> Unit,
    onEndCall: (String) -> Unit,
    onSnoozeAlarm: (String) -> Unit,
    onQuickReply: (String, String) -> Unit,
    onOpenCustomReply: (IslandActivity) -> Unit,
    onDismissActivity: (String) -> Unit,
    onOpenApp: (IslandActivity) -> Unit,
    onAnimationSettled: () -> Unit
) {
    val density = LocalDensity.current
    val preset = settings.animationPreset

    // Slight extra damping for horizontal width so the pill morphs fluidly around the camera
    // without violent left-right wobble.
    val widthSpring = spring<Dp>(
        dampingRatio = preset.dampingRatio.coerceAtLeast(0.76f),
        stiffness = preset.stiffness
    )
    val heightSpring = spring<Dp>(
        dampingRatio = preset.dampingRatio,
        stiffness = preset.stiffness
    )
    val bubbleSpring = spring<Float>(
        dampingRatio = preset.dampingRatio.coerceAtLeast(0.74f),
        stiffness = preset.stiffness
    )

    val pillWidth by animateDpAsState(targetValue = geometry.pillWidthDp.dp, animationSpec = widthSpring, label = "pillW")
    val pillHeight by animateDpAsState(targetValue = geometry.pillHeightDp.dp, animationSpec = heightSpring, label = "pillH")
    val cornerRadius by animateDpAsState(targetValue = geometry.cornerRadiusDp.dp, animationSpec = heightSpring, label = "cornerR")

    val rawBubbleFraction by animateFloatAsState(
        targetValue = if (geometry.hasBubble && uiState.mode == IslandMode.SPLIT) 1f else 0f,
        animationSpec = bubbleSpring,
        label = "bubbleSplit"
    )
    // Clamp layout widths/gaps strictly to [0f, 1f] so spring rebound NEVER produces negative Dp!
    val layoutBubble = rawBubbleFraction.coerceIn(0f, 1f)
    val visualBubbleScale = rawBubbleFraction.coerceIn(0f, 1.06f)

    // Unlock pulse scale effect
    val unlockScale = remember { Animatable(1f) }
    LaunchedEffect(uiState.unlockPulseId) {
        if (uiState.unlockPulseId > 0) {
            unlockScale.snapTo(0.88f)
            unlockScale.animateTo(1.06f, spring(dampingRatio = 0.55f, stiffness = 420f))
            unlockScale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 360f))
        }
    }

    // Notify service strictly when mode finishes settling (never on 1-second timer/music ticks!)
    LaunchedEffect(uiState.mode) {
        delay(520L)
        onAnimationSettled()
    }

    val primary = uiState.primaryActivity
    val secondary = uiState.secondaryActivity

    val bubbleDiameter = geometry.bubbleSizeDp.coerceAtLeast(32f).dp
    val bubbleGap = (geometry.bubbleGapDp * layoutBubble).dp
    val effectiveBubbleWidth = bubbleDiameter * layoutBubble

    val isVisible = settings.enabled && !uiState.isHiddenByFullscreen &&
        !(uiState.mode == IslandMode.IDLE && !settings.showIdlePill)

    val alpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(200),
        label = "visibilityAlpha"
    )

    if (alpha <= 0.01f && !isVisible) return

    // CRITICAL: Force LTR inside the geometric overlay so Arabic RTL locales never invert
    // CenterStart / offset(x) / gooey bridge coordinates!
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { this.alpha = alpha },
            contentAlignment = Alignment.TopCenter
        ) {
            val totalBridgeRowWidth = (pillWidth + bubbleGap + effectiveBubbleWidth).coerceAtLeast(pillWidth)
            val rowHeight = maxOf(pillHeight, bubbleDiameter)

            Box(
                modifier = Modifier
                    .width(totalBridgeRowWidth)
                    .height(rowHeight)
                    .graphicsLayer {
                        scaleX = unlockScale.value
                        scaleY = unlockScale.value
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                // 1. Lightweight metaball gooey liquid bridge during split/merge
                if (settings.gooeyEnabled && layoutBubble in 0.04f..0.96f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pillRightPx = with(density) { pillWidth.toPx() }
                        val gapPx = with(density) { bubbleGap.toPx() }
                        val bubbleRadPx = with(density) { (bubbleDiameter / 2f).toPx() }
                        drawGooeyBridge(
                            pillRightX = pillRightPx,
                            bubbleLeftX = pillRightPx + gapPx,
                            centerY = size.height / 2f,
                            pillHeight = with(density) { pillHeight.toPx() },
                            bubbleRadius = bubbleRadPx,
                            gapFraction = layoutBubble,
                            color = Color.Black
                        )
                    }
                }

                // 2. Main pure-black squircle island pill
                val cornerPx = with(density) { cornerRadius.toPx() }
                val shape = remember(cornerPx) { SquircleShape(cornerPx) }

                var dragTotalX by remember { mutableFloatStateOf(0f) }
                var dragTotalY by remember { mutableFloatStateOf(0f) }

                val borderColor = when {
                    primary?.kind == ActivityKind.CHARGING -> Color(primary.accentHex).copy(alpha = 0.35f)
                    primary?.kind == ActivityKind.PHONE_CALL || primary?.kind == ActivityKind.WHATSAPP_CALL -> Color(primary.accentHex).copy(alpha = 0.30f)
                    else -> Color.White.copy(alpha = 0.09f)
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(width = pillWidth, height = pillHeight)
                        .clip(shape)
                        .background(Color.Black, shape)
                        .border(width = 0.75.dp, color = borderColor, shape = shape)
                        .pointerInput(uiState.mode, primary?.id) {
                            detectTapGestures(
                                onTap = { onTap() },
                                onLongPress = { onLongPress() }
                            )
                        }
                        .pointerInput(uiState.mode, uiState.activities.size) {
                            detectDragGestures(
                                onDragStart = {
                                    dragTotalX = 0f
                                    dragTotalY = 0f
                                },
                                onDrag = { _, dragAmount ->
                                    dragTotalX += dragAmount.x
                                    dragTotalY += dragAmount.y
                                },
                                onDragEnd = {
                                    val threshold = 34f * density.density
                                    when {
                                        dragTotalY < -threshold -> onSwipeUp()
                                        dragTotalY > threshold -> onSwipeDown()
                                        dragTotalX < -threshold -> onSwipeHorizontal(1)
                                        dragTotalX > threshold -> onSwipeHorizontal(-1)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = Triple(uiState.mode, primary?.id, primary?.isCallActive),
                        transitionSpec = {
                            fadeIn(tween(180, delayMillis = 50)) togetherWith fadeOut(tween(120))
                        },
                        label = "islandBody"
                    ) { (mode, _, _) ->
                        when (mode) {
                            IslandMode.IDLE -> {
                                Box(modifier = Modifier.fillMaxSize())
                            }

                            IslandMode.COMPACT, IslandMode.SPLIT -> {
                                if (primary != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight()
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        ActivityGlyph(activity = primary, size = 19.dp)

                                        Spacer(
                                            modifier = Modifier.width(
                                                (cutout.widthPx / cutout.density).coerceIn(22f, 44f).dp
                                            )
                                        )

                                        if (primary.kind == ActivityKind.PRIVACY_MIC || primary.kind == ActivityKind.PRIVACY_CAM) {
                                            PrivacyDots(showMic = primary.privacyMic, showCam = primary.privacyCam)
                                        } else {
                                            CompactTrailingContent(activity = primary)
                                        }
                                    }
                                }
                            }

                            IslandMode.EXPANDED -> {
                                if (primary != null) {
                                    ExpandedActivityCard(
                                        activity = primary,
                                        activitiesCount = uiState.activities.size,
                                        activeIndex = uiState.activeIndex,
                                        onTogglePlayPause = onTogglePlayPause,
                                        onSkipPrev = onSkipPrev,
                                        onSkipNext = onSkipNext,
                                        onSeek = onSeek,
                                        onAcceptCall = onAcceptCall,
                                        onEndCall = onEndCall,
                                        onSnoozeAlarm = onSnoozeAlarm,
                                        onQuickReply = onQuickReply,
                                        onOpenCustomReply = onOpenCustomReply,
                                        onDismiss = onDismissActivity,
                                        onOpenApp = onOpenApp
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Detached bubble in Split mode (tap to switch!)
                if (secondary != null && layoutBubble > 0.04f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = pillWidth + bubbleGap)
                            .size(bubbleDiameter)
                            .graphicsLayer {
                                scaleX = visualBubbleScale
                                scaleY = visualBubbleScale
                                this.alpha = layoutBubble
                            }
                            .clip(CircleShape)
                            .background(Color.Black, CircleShape)
                            .border(0.75.dp, Color(secondary.accentHex).copy(alpha = 0.25f), CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onTapBubble
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        ActivityGlyph(activity = secondary, size = 18.dp)
                    }
                }
            }
        }
    }
}
