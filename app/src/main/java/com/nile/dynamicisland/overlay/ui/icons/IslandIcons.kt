package com.nile.dynamicisland.overlay.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 100% original minimal geometric icons drawn via Canvas (zero Apple/third-party icon assets).
 */
@Composable
fun PlayIcon(color: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.5f)
            lineTo(w * 0.28f, h * 0.82f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun PauseIcon(color: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barW = w * 0.22f
        val barH = h * 0.64f
        val top = h * 0.18f
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.2f, top),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(barW / 2f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.58f, top),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(barW / 2f)
        )
    }
}

@Composable
fun SkipNextIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val tri = Path().apply {
            moveTo(w * 0.2f, h * 0.22f)
            lineTo(w * 0.68f, h * 0.5f)
            lineTo(w * 0.2f, h * 0.78f)
            close()
        }
        drawPath(tri, color)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.72f, h * 0.22f),
            size = Size(w * 0.12f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
    }
}

@Composable
fun SkipPrevIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.16f, h * 0.22f),
            size = Size(w * 0.12f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        val tri = Path().apply {
            moveTo(w * 0.8f, h * 0.22f)
            lineTo(w * 0.32f, h * 0.5f)
            lineTo(w * 0.8f, h * 0.78f)
            close()
        }
        drawPath(tri, color)
    }
}

@Composable
fun PhoneIcon(color: Color, size: Dp = 18.dp, hangup: Boolean = false, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            if (hangup) {
                moveTo(w * 0.14f, h * 0.6f)
                cubicTo(w * 0.32f, h * 0.34f, w * 0.68f, h * 0.34f, w * 0.86f, h * 0.6f)
            } else {
                moveTo(w * 0.24f, h * 0.24f)
                cubicTo(w * 0.18f, h * 0.52f, w * 0.48f, h * 0.82f, w * 0.76f, h * 0.76f)
            }
        }
        drawPath(path, color = color, style = stroke)
    }
}

@Composable
fun TimerGlyph(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val strokeW = w * 0.12f
        drawCircle(
            color = color,
            radius = w * 0.35f,
            center = Offset(w * 0.5f, w * 0.56f),
            style = Stroke(width = strokeW)
        )
        drawLine(color, Offset(w * 0.38f, w * 0.12f), Offset(w * 0.62f, w * 0.12f), strokeW, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, w * 0.56f), Offset(w * 0.5f, w * 0.37f), strokeW, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, w * 0.56f), Offset(w * 0.64f, w * 0.62f), strokeW * 0.85f, StrokeCap.Round)
    }
}

@Composable
fun NavArrowIcon(
    color: Color,
    size: Dp = 18.dp,
    direction: com.nile.dynamicisland.core.model.NavDirection = com.nile.dynamicisland.core.model.NavDirection.RIGHT,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (direction) {
            com.nile.dynamicisland.core.model.NavDirection.RIGHT -> {
                val path = Path().apply {
                    moveTo(w * 0.34f, h * 0.8f)
                    lineTo(w * 0.34f, h * 0.38f)
                    quadraticTo(w * 0.34f, h * 0.28f, w * 0.46f, h * 0.28f)
                    lineTo(w * 0.78f, h * 0.28f)
                }
                drawPath(path, color = color, style = stroke)
                val head = Path().apply {
                    moveTo(w * 0.62f, h * 0.14f)
                    lineTo(w * 0.80f, h * 0.28f)
                    lineTo(w * 0.62f, h * 0.42f)
                }
                drawPath(head, color = color, style = stroke)
            }
            com.nile.dynamicisland.core.model.NavDirection.LEFT -> {
                val path = Path().apply {
                    moveTo(w * 0.66f, h * 0.8f)
                    lineTo(w * 0.66f, h * 0.38f)
                    quadraticTo(w * 0.66f, h * 0.28f, w * 0.54f, h * 0.28f)
                    lineTo(w * 0.22f, h * 0.28f)
                }
                drawPath(path, color = color, style = stroke)
                val head = Path().apply {
                    moveTo(w * 0.38f, h * 0.14f)
                    lineTo(w * 0.20f, h * 0.28f)
                    lineTo(w * 0.38f, h * 0.42f)
                }
                drawPath(head, color = color, style = stroke)
            }
            com.nile.dynamicisland.core.model.NavDirection.UTURN -> {
                val path = Path().apply {
                    moveTo(w * 0.68f, h * 0.8f)
                    lineTo(w * 0.68f, h * 0.34f)
                    cubicTo(w * 0.68f, h * 0.14f, w * 0.32f, h * 0.14f, w * 0.32f, h * 0.34f)
                    lineTo(w * 0.32f, h * 0.72f)
                }
                drawPath(path, color = color, style = stroke)
                val head = Path().apply {
                    moveTo(w * 0.18f, h * 0.58f)
                    lineTo(w * 0.32f, h * 0.74f)
                    lineTo(w * 0.46f, h * 0.58f)
                }
                drawPath(head, color = color, style = stroke)
            }
            com.nile.dynamicisland.core.model.NavDirection.ARRIVE -> {
                drawCircle(color = color, radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.44f), style = stroke)
                drawCircle(color = color, radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.44f))
            }
            com.nile.dynamicisland.core.model.NavDirection.STRAIGHT -> {
                drawLine(color, Offset(w * 0.5f, h * 0.82f), Offset(w * 0.5f, h * 0.2f), stroke.width, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * 0.3f, h * 0.38f)
                    lineTo(w * 0.5f, h * 0.18f)
                    lineTo(w * 0.7f, h * 0.38f)
                }
                drawPath(head, color = color, style = stroke)
            }
        }
    }
}

@Composable
fun BoltIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.58f, h * 0.1f)
            lineTo(w * 0.22f, h * 0.54f)
            lineTo(w * 0.5f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.9f)
            lineTo(w * 0.78f, h * 0.44f)
            lineTo(w * 0.5f, h * 0.44f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun BellIcon(color: Color, muted: Boolean = false, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.68f)
            lineTo(w * 0.78f, h * 0.68f)
            lineTo(w * 0.70f, h * 0.52f)
            lineTo(w * 0.70f, h * 0.38f)
            quadraticTo(w * 0.70f, h * 0.18f, w * 0.5f, h * 0.18f)
            quadraticTo(w * 0.30f, h * 0.18f, w * 0.30f, h * 0.38f)
            lineTo(w * 0.30f, h * 0.52f)
            close()
        }
        drawPath(path, color = color, style = stroke)
        drawCircle(color, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.8f))
        if (muted) {
            drawLine(color, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), w * 0.12f, StrokeCap.Round)
        }
    }
}

@Composable
fun MoonIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.68f, w * 0.22f)
            cubicTo(w * 0.35f, w * 0.18f, w * 0.18f, w * 0.45f, w * 0.28f, w * 0.68f)
            cubicTo(w * 0.38f, w * 0.86f, w * 0.66f, w * 0.88f, w * 0.78f, w * 0.68f)
            cubicTo(w * 0.56f, w * 0.72f, w * 0.42f, w * 0.54f, w * 0.54f, w * 0.32f)
            quadraticTo(w * 0.6f, w * 0.25f, w * 0.68f, w * 0.22f)
            close()
        }
        drawPath(path, color = color, style = stroke)
    }
}

@Composable
fun MessageIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = w * 0.14f,
                    top = h * 0.2f,
                    right = w * 0.86f,
                    bottom = h * 0.72f,
                    cornerRadius = CornerRadius(w * 0.2f)
                )
            )
            moveTo(w * 0.3f, h * 0.7f)
            lineTo(w * 0.24f, h * 0.86f)
            lineTo(w * 0.48f, h * 0.72f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun BoxDeliveryIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.16f, w * 0.24f),
            size = Size(w * 0.68f, w * 0.56f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = stroke
        )
        drawLine(color, Offset(w * 0.16f, w * 0.44f), Offset(w * 0.84f, w * 0.44f), w * 0.1f)
        drawLine(color, Offset(w * 0.5f, w * 0.24f), Offset(w * 0.5f, w * 0.44f), w * 0.1f)
    }
}

@Composable
fun CarIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val body = Path().apply {
            moveTo(w * 0.16f, w * 0.68f)
            lineTo(w * 0.22f, w * 0.44f)
            lineTo(w * 0.34f, w * 0.3f)
            lineTo(w * 0.66f, w * 0.3f)
            lineTo(w * 0.78f, w * 0.44f)
            lineTo(w * 0.84f, w * 0.68f)
            close()
        }
        drawPath(body, color = color, style = stroke)
        drawCircle(color, radius = w * 0.08f, center = Offset(w * 0.3f, w * 0.72f))
        drawCircle(color, radius = w * 0.08f, center = Offset(w * 0.7f, w * 0.72f))
    }
}

@Composable
fun DownloadIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, Offset(w * 0.5f, w * 0.16f), Offset(w * 0.5f, w * 0.64f), w * 0.13f, StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(w * 0.3f, w * 0.48f)
            lineTo(w * 0.5f, w * 0.68f)
            lineTo(w * 0.7f, w * 0.48f)
        }
        drawPath(arrow, color, style = stroke)
        drawLine(color, Offset(w * 0.2f, w * 0.82f), Offset(w * 0.8f, w * 0.82f), w * 0.12f, StrokeCap.Round)
    }
}

@Composable
fun SportsBallIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        drawCircle(color = color, radius = w * 0.36f, style = Stroke(width = w * 0.11f))
        drawCircle(color = color, radius = w * 0.12f)
    }
}

@Composable
fun EarbudsIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        drawCircle(color, radius = w * 0.16f, center = Offset(w * 0.32f, w * 0.36f))
        drawLine(color, Offset(w * 0.32f, w * 0.46f), Offset(w * 0.32f, w * 0.78f), w * 0.11f, StrokeCap.Round)
        drawCircle(color, radius = w * 0.16f, center = Offset(w * 0.68f, w * 0.36f))
        drawLine(color, Offset(w * 0.68f, w * 0.46f), Offset(w * 0.68f, w * 0.78f), w * 0.11f, StrokeCap.Round)
    }
}

@Composable
fun RecordDotIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        drawCircle(color, radius = w * 0.38f, style = Stroke(width = w * 0.1f))
        drawCircle(color, radius = w * 0.19f)
    }
}

@Composable
fun SignalWavesIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        drawArc(color, 210f, 120f, false, Offset(w * 0.14f, w * 0.24f), Size(w * 0.72f, w * 0.72f), style = stroke)
        drawArc(color, 215f, 110f, false, Offset(w * 0.28f, w * 0.38f), Size(w * 0.44f, w * 0.44f), style = stroke)
        drawCircle(color, radius = w * 0.08f, center = Offset(w * 0.5f, w * 0.7f))
    }
}

@Composable
fun FlashIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.38f, w * 0.34f),
            size = Size(w * 0.24f, w * 0.5f),
            cornerRadius = CornerRadius(w * 0.08f),
            style = stroke
        )
        drawLine(color, Offset(w * 0.5f, w * 0.12f), Offset(w * 0.5f, w * 0.22f), w * 0.1f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.26f, w * 0.18f), Offset(w * 0.33f, w * 0.26f), w * 0.1f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.74f, w * 0.18f), Offset(w * 0.67f, w * 0.26f), w * 0.1f, StrokeCap.Round)
    }
}

@Composable
fun UnlockIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.24f, w * 0.44f),
            size = Size(w * 0.52f, w * 0.4f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = stroke
        )
        val shackle = Path().apply {
            moveTo(w * 0.35f, w * 0.44f)
            lineTo(w * 0.35f, w * 0.28f)
            cubicTo(w * 0.35f, w * 0.12f, w * 0.65f, w * 0.12f, w * 0.65f, w * 0.24f)
        }
        drawPath(shackle, color = color, style = stroke)
    }
}
