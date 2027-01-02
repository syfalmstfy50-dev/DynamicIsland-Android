package com.nile.dynamicisland.overlay.ui.activities

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nile.dynamicisland.core.media.IslandArtworkCache
import com.nile.dynamicisland.core.model.ActivityKind
import com.nile.dynamicisland.core.model.IslandActivity
import com.nile.dynamicisland.core.state.IslandLayoutCalculator
import com.nile.dynamicisland.overlay.ui.icons.BellIcon
import com.nile.dynamicisland.overlay.ui.icons.BoltIcon
import com.nile.dynamicisland.overlay.ui.icons.BoxDeliveryIcon
import com.nile.dynamicisland.overlay.ui.icons.CarIcon
import com.nile.dynamicisland.overlay.ui.icons.DownloadIcon
import com.nile.dynamicisland.overlay.ui.icons.EarbudsIcon
import com.nile.dynamicisland.overlay.ui.icons.FlashIcon
import com.nile.dynamicisland.overlay.ui.icons.MessageIcon
import com.nile.dynamicisland.overlay.ui.icons.MoonIcon
import com.nile.dynamicisland.overlay.ui.icons.NavArrowIcon
import com.nile.dynamicisland.overlay.ui.icons.PauseIcon
import com.nile.dynamicisland.overlay.ui.icons.PhoneIcon
import com.nile.dynamicisland.overlay.ui.icons.PlayIcon
import com.nile.dynamicisland.overlay.ui.icons.RecordDotIcon
import com.nile.dynamicisland.overlay.ui.icons.SignalWavesIcon
import com.nile.dynamicisland.overlay.ui.icons.SkipNextIcon
import com.nile.dynamicisland.overlay.ui.icons.SkipPrevIcon
import com.nile.dynamicisland.overlay.ui.icons.SportsBallIcon
import com.nile.dynamicisland.overlay.ui.icons.TimerGlyph
import com.nile.dynamicisland.overlay.ui.icons.UnlockIcon
import com.nile.dynamicisland.ui.theme.InterFontFamily
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun ActivityGlyph(
    activity: IslandActivity,
    size: Dp = 18.dp
) {
    val primary = Color(activity.accentHex)
    val cachedBitmap = remember(activity.id, activity.artworkVersion) {
        IslandArtworkCache.get(activity.id)?.asImageBitmap()
    }

    if (cachedBitmap != null && activity.kind in setOf(
            ActivityKind.MUSIC, ActivityKind.MESSAGE, ActivityKind.DOWNLOAD,
            ActivityKind.DELIVERY, ActivityKind.RIDE, ActivityKind.SPORTS
        )
    ) {
        Image(
            bitmap = cachedBitmap,
            contentDescription = activity.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(if (activity.kind == ActivityKind.MESSAGE) CircleShape else RoundedCornerShape(size * 0.28f))
        )
        return
    }

    when (activity.kind) {
        ActivityKind.MUSIC -> AlbumArtThumb(
            activityId = activity.id,
            artworkVersion = activity.artworkVersion,
            accent = primary,
            secondary = Color(activity.secondaryAccentHex),
            size = size
        )
        ActivityKind.PHONE_CALL, ActivityKind.WHATSAPP_CALL -> PhoneIcon(primary, size)
        ActivityKind.TIMER, ActivityKind.STOPWATCH -> TimerGlyph(primary, size)
        ActivityKind.ALARM -> BellIcon(primary, size = size)
        ActivityKind.NAVIGATION -> NavArrowIcon(primary, size, direction = activity.navDirection)
        ActivityKind.MESSAGE -> MessageIcon(primary, size)
        ActivityKind.DELIVERY -> BoxDeliveryIcon(primary, size)
        ActivityKind.RIDE -> CarIcon(primary, size)
        ActivityKind.DOWNLOAD -> DownloadIcon(primary, size)
        ActivityKind.SPORTS -> SportsBallIcon(primary, size)
        ActivityKind.CHARGING, ActivityKind.LOW_BATTERY -> BoltIcon(primary, size)
        ActivityKind.RINGER_MODE -> BellIcon(primary, muted = true, size = size)
        ActivityKind.DND -> MoonIcon(primary, size)
        ActivityKind.EARBUDS -> EarbudsIcon(primary, size)
        ActivityKind.SCREEN_RECORD -> RecordDotIcon(primary, size)
        ActivityKind.HOTSPOT -> SignalWavesIcon(primary, size)
        ActivityKind.FLASHLIGHT -> FlashIcon(primary, size)
        ActivityKind.PRIVACY_MIC, ActivityKind.PRIVACY_CAM -> PrivacyDots(
            showMic = activity.privacyMic || activity.kind == ActivityKind.PRIVACY_MIC,
            showCam = activity.privacyCam || activity.kind == ActivityKind.PRIVACY_CAM,
            dotSize = size * 0.42f
        )
        ActivityKind.UNLOCK -> UnlockIcon(primary, size)
    }
}

@Composable
fun AlbumArtThumb(
    activityId: String? = null,
    artworkVersion: Int = 0,
    accent: Color,
    secondary: Color,
    size: Dp = 20.dp
) {
    val bmp = remember(activityId, artworkVersion) {
        activityId?.let { IslandArtworkCache.get(it)?.asImageBitmap() }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
                Brush.linearGradient(listOf(accent, secondary))
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .size(size * 0.34f)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            )
        }
    }
}

@Composable
fun AudioWaveform(
    isPlaying: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    barCount: Int = 5,
    width: Dp = 22.dp,
    height: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveform_phase"
    )

    Canvas(modifier = modifier.size(width = width, height = height)) {
        val barWidth = (size.width / (barCount * 1.65f)).coerceAtLeast(2f)
        val spacing = if (barCount > 1) {
            (size.width - barWidth * barCount) / (barCount - 1)
        } else 0f

        for (i in 0 until barCount) {
            val offset = i * 1.05f
            val wave = if (isPlaying) {
                (sin(phase + offset) * 0.5f + 0.5f) * 0.72f + 0.24f
            } else {
                0.2f
            }
            val barH = (size.height * wave).coerceIn(barWidth, size.height)
            val x = i * (barWidth + spacing)
            val y = (size.height - barH) / 2f
            val ratio = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val color = androidx.compose.ui.graphics.lerp(primaryColor, secondaryColor, ratio)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f)
            )
        }
    }
}

@Composable
fun MiniProgressRing(
    progress: Float,
    color: Color,
    size: Dp = 18.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val strokeW = this.size.width * 0.16f
        drawArc(
            color = color.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = (progress.coerceIn(0f, 1f) * 360f),
            useCenter = false,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun PrivacyDots(
    showMic: Boolean,
    showCam: Boolean,
    dotSize: Dp = 6.dp
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showMic) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(Color(0xFFFB923C))
            )
        }
        if (showCam) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(Color(0xFF34D399))
            )
        }
    }
}

@Composable
fun CompactTrailingContent(activity: IslandActivity) {
    val accent = Color(activity.accentHex)
    val secondary = Color(activity.secondaryAccentHex)

    when (activity.kind) {
        ActivityKind.MUSIC -> AudioWaveform(
            isPlaying = activity.isPlaying,
            primaryColor = accent,
            secondaryColor = secondary,
            barCount = 4,
            width = 18.dp,
            height = 14.dp
        )

        ActivityKind.TIMER -> Text(
            text = IslandLayoutCalculator.formatDuration(activity.remainingSeconds),
            style = tabularStyle(color = accent, fontSize = 11.sp, weight = FontWeight.SemiBold)
        )

        ActivityKind.STOPWATCH, ActivityKind.SCREEN_RECORD -> Text(
            text = IslandLayoutCalculator.formatDuration(activity.elapsedSeconds),
            style = tabularStyle(color = accent, fontSize = 11.sp, weight = FontWeight.SemiBold)
        )

        ActivityKind.PHONE_CALL, ActivityKind.WHATSAPP_CALL -> {
            if (activity.isCallActive) {
                Text(
                    text = IslandLayoutCalculator.formatDuration(activity.elapsedSeconds),
                    style = tabularStyle(color = accent, fontSize = 11.sp, weight = FontWeight.SemiBold)
                )
            } else {
                AudioWaveform(
                    isPlaying = true,
                    primaryColor = accent,
                    secondaryColor = Color(0xFF6EE7B7),
                    barCount = 3,
                    width = 14.dp,
                    height = 12.dp
                )
            }
        }

        ActivityKind.CHARGING, ActivityKind.LOW_BATTERY, ActivityKind.EARBUDS, ActivityKind.DOWNLOAD -> {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                activity.rightText?.let {
                    Text(it, style = tabularStyle(color = accent, fontSize = 10.sp, weight = FontWeight.Bold))
                }
                MiniProgressRing(progress = activity.progress ?: 0f, color = accent, size = 14.dp)
            }
        }

        ActivityKind.PRIVACY_MIC, ActivityKind.PRIVACY_CAM -> Unit

        else -> {
            val right = activity.rightText ?: activity.badgeText
            if (right != null) {
                Text(
                    text = right,
                    maxLines = 1,
                    style = tabularStyle(color = accent, fontSize = 10.sp, weight = FontWeight.SemiBold)
                )
            } else if (activity.progress != null) {
                MiniProgressRing(progress = activity.progress, color = accent, size = 14.dp)
            }
        }
    }
}

@Composable
fun ExpandedActivityCard(
    activity: IslandActivity,
    activitiesCount: Int,
    activeIndex: Int,
    onTogglePlayPause: (String) -> Unit,
    onSkipPrev: (IslandActivity) -> Unit,
    onSkipNext: (IslandActivity) -> Unit,
    onSeek: (String, Float) -> Unit,
    onAcceptCall: (String) -> Unit,
    onEndCall: (String) -> Unit,
    onSnoozeAlarm: (String) -> Unit,
    onQuickReply: (String, String) -> Unit,
    onOpenCustomReply: (IslandActivity) -> Unit,
    onDismiss: (String) -> Unit,
    onOpenApp: (IslandActivity) -> Unit
) {
    val accent = Color(activity.accentHex)
    val secondary = Color(activity.secondaryAccentHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        when (activity.kind) {
            ActivityKind.MUSIC -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenApp(activity) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtThumb(
                        activityId = activity.id,
                        artworkVersion = activity.artworkVersion,
                        accent = accent,
                        secondary = secondary,
                        size = 48.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activity.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        )
                        Text(
                            text = activity.subtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                        )
                    }
                    AudioWaveform(
                        isPlaying = activity.isPlaying,
                        primaryColor = accent,
                        secondaryColor = secondary,
                        barCount = 6,
                        width = 28.dp,
                        height = 20.dp
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        IslandLayoutCalculator.formatDuration(activity.elapsedSeconds),
                        style = tabularStyle(Color(0xFF94A3B8), 10.sp)
                    )
                    Slider(
                        value = (activity.progress ?: 0f).coerceIn(0f, 1f),
                        onValueChange = { onSeek(activity.id, it) },
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                        )
                    )
                    Text(
                        IslandLayoutCalculator.formatDuration(activity.durationSeconds),
                        style = tabularStyle(Color(0xFF94A3B8), 10.sp)
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleControlButton(onClick = { onSkipPrev(activity) }) {
                        SkipPrevIcon(Color.White, 18.dp)
                    }
                    CircleControlButton(
                        size = 44.dp,
                        containerColor = Color.White.copy(alpha = 0.14f),
                        onClick = { onTogglePlayPause(activity.id) }
                    ) {
                        if (activity.isPlaying) PauseIcon(Color.White, 22.dp) else PlayIcon(Color.White, 22.dp)
                    }
                    CircleControlButton(onClick = { onSkipNext(activity) }) {
                        SkipNextIcon(Color.White, 18.dp)
                    }
                }
            }

            ActivityKind.PHONE_CALL, ActivityKind.WHATSAPP_CALL -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        PhoneIcon(accent, 22.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activity.badgeText ?: "Call",
                            style = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp, color = accent, fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = activity.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(fontFamily = InterFontFamily, fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (activity.isCallActive) {
                                "${activity.subtitle} • ${IslandLayoutCalculator.formatDuration(activity.elapsedSeconds)}"
                            } else activity.subtitle,
                            style = tabularStyle(Color(0xFFCBD5E1), 12.sp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activity.isIncoming) {
                        PillActionButton(
                            label = "رفض",
                            background = Color(0xFFEF4444),
                            contentColor = Color.White,
                            modifier = Modifier.weight(1f),
                            onClick = { onEndCall(activity.id) }
                        )
                        PillActionButton(
                            label = "رد",
                            background = accent,
                            contentColor = Color.Black,
                            modifier = Modifier.weight(1f),
                            onClick = { onAcceptCall(activity.id) }
                        )
                    } else {
                        PillActionButton(
                            label = "إنهاء المكالمة",
                            background = Color(0xFFEF4444),
                            contentColor = Color.White,
                            modifier = Modifier.weight(1f),
                            onClick = { onEndCall(activity.id) }
                        )
                    }
                }
            }

            ActivityKind.TIMER, ActivityKind.STOPWATCH -> {
                val timeText = if (activity.kind == ActivityKind.TIMER) {
                    IslandLayoutCalculator.formatDuration(activity.remainingSeconds)
                } else {
                    IslandLayoutCalculator.formatDuration(activity.elapsedSeconds)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (activity.isFinished) BellIcon(accent, size = 22.dp) else TimerGlyph(accent, 22.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activity.isFinished) "${activity.title} • انتهى!" else activity.title,
                            style = TextStyle(fontFamily = InterFontFamily, fontSize = 13.sp, color = if (activity.isFinished) accent else Color(0xFF94A3B8))
                        )
                        Text(
                            text = timeText,
                            style = tabularStyle(accent, 28.sp, FontWeight.Bold)
                        )
                    }
                    if (!activity.isFinished) {
                        CircleControlButton(
                            size = 42.dp,
                            containerColor = accent.copy(alpha = 0.22f),
                            onClick = { onTogglePlayPause(activity.id) }
                        ) {
                            if (activity.isPlaying) PauseIcon(accent, 20.dp) else PlayIcon(accent, 20.dp)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    CircleControlButton(
                        size = 42.dp,
                        containerColor = Color.White.copy(alpha = 0.1f),
                        onClick = { onDismiss(activity.id) }
                    ) {
                        Text("×", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (activity.isFinished) {
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillActionButton("غفوة 5 د", Color.White.copy(alpha = 0.14f), Color.White, Modifier.weight(1f)) {
                            onSnoozeAlarm(activity.id)
                        }
                        PillActionButton("إيقاف", accent, Color.White, Modifier.weight(1f)) {
                            onDismiss(activity.id)
                        }
                    }
                } else if (activity.progress != null) {
                    Spacer(Modifier.height(10.dp))
                    ThinProgressBar(progress = activity.progress, color = accent)
                }
            }

            ActivityKind.ALARM -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BellIcon(accent, size = 28.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activity.title, style = TextStyle(fontFamily = InterFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White))
                        Text(activity.subtitle, style = tabularStyle(accent, 13.sp, FontWeight.SemiBold))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillActionButton("غفوة 5 د", Color.White.copy(alpha = 0.14f), Color.White, Modifier.weight(1f)) {
                        onSnoozeAlarm(activity.id)
                    }
                    PillActionButton("إيقاف", accent, Color.White, Modifier.weight(1f)) {
                        onDismiss(activity.id)
                    }
                }
            }

            ActivityKind.MESSAGE -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenApp(activity) }
                ) {
                    val avatarBmp = remember(activity.id, activity.artworkVersion) {
                        IslandArtworkCache.get(activity.id)?.asImageBitmap()
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBmp != null) {
                            Image(
                                bitmap = avatarBmp,
                                contentDescription = activity.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            MessageIcon(accent, 20.dp)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activity.badgeText ?: "Message", style = TextStyle(fontFamily = InterFontFamily, fontSize = 10.sp, color = accent, fontWeight = FontWeight.SemiBold))
                        Text(activity.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(fontFamily = InterFontFamily, fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.Bold))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = activity.subtitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFamily = InterFontFamily, fontSize = 13.sp, color = Color(0xFFE2E8F0))
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (activity.isSimulated || activity.canReply) {
                        listOf("تمام 👍", "في الطريق").forEach { reply ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.11f))
                                    .clickable { onQuickReply(activity.id, reply) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(reply, maxLines = 1, style = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Medium))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(accent.copy(alpha = 0.22f))
                                .clickable { onOpenCustomReply(activity) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("اكتب رد…", maxLines = 1, style = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp, color = accent, fontWeight = FontWeight.SemiBold))
                        }
                    } else {
                        PillActionButton("فتح الرسالة", accent, Color.Black, Modifier.weight(1f)) {
                            onOpenApp(activity)
                        }
                    }
                }
            }

            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenApp(activity) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        ActivityGlyph(activity, size = 24.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        activity.badgeText?.let {
                            Text(it, style = TextStyle(fontFamily = InterFontFamily, fontSize = 10.sp, color = accent, fontWeight = FontWeight.SemiBold))
                        }
                        Text(
                            text = activity.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(fontFamily = InterFontFamily, fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        )
                        if (activity.subtitle.isNotBlank()) {
                            Text(
                                text = activity.subtitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, color = Color(0xFF94A3B8))
                            )
                        }
                    }
                    activity.rightText?.let {
                        Text(
                            text = it,
                            style = tabularStyle(accent, 14.sp, FontWeight.Bold)
                        )
                    }
                }

                if (activity.progress != null) {
                    Spacer(Modifier.height(12.dp))
                    ThinProgressBar(progress = activity.progress, color = accent, height = 6.dp)
                }

                if (activity.kind == ActivityKind.NAVIGATION) {
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(activity.metaText ?: "Google Maps", style = tabularStyle(Color(0xFF94A3B8), 11.sp))
                        Text("اسحب لفوق للطي", style = TextStyle(fontFamily = InterFontFamily, fontSize = 10.sp, color = Color(0xFF64748B)))
                    }
                }
            }
        }

        if (activitiesCount > 1) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(activitiesCount) { idx ->
                    val selected = idx == activeIndex
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(4.dp)
                            .width(if (selected) 16.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (selected) accent else Color.White.copy(alpha = 0.25f))
                    )
                }
            }
        }
    }
}

@Composable
private fun ThinProgressBar(progress: Float, color: Color, height: Dp = 5.dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
private fun CircleControlButton(
    size: Dp = 36.dp,
    containerColor: Color = Color.White.copy(alpha = 0.08f),
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun PillActionButton(
    label: String,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = contentColor
            )
        )
    }
}

private fun tabularStyle(
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    weight: FontWeight = FontWeight.Medium
): TextStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = weight,
    fontSize = fontSize,
    color = color,
    fontFeatureSettings = "tnum"
)
