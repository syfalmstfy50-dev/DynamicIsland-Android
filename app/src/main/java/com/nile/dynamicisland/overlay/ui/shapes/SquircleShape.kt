package com.nile.dynamicisland.overlay.ui.shapes

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.min

/**
 * Smooth continuous-corner squircle shape approximating Apple's superellipse curves
 * without harsh tangent transitions.
 */
class SquircleShape(
    private val cornerRadiusPx: Float,
    private val smoothing: Float = 0.6f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val maxR = min(w, h) / 2f
        val r = cornerRadiusPx.coerceIn(0f, maxR)

        // When corner radius is near full pill height, standard capsule curve is mathematically exact
        if (r >= maxR * 0.92f) {
            return Outline.Rounded(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = w,
                    bottom = h,
                    cornerRadius = CornerRadius(r, r)
                )
            )
        }

        val p = (r * (1f + smoothing * 0.28f)).coerceAtMost(maxR)
        val c = r * 0.4477f // cubic control offset for smooth G2-like transition
        val path = Path().apply {
            moveTo(p, 0f)
            lineTo(w - p, 0f)
            cubicTo(w - c, 0f, w, c, w, p)
            lineTo(w, h - p)
            cubicTo(w, h - c, w - c, h, w - p, h)
            lineTo(p, h)
            cubicTo(c, h, 0f, h - c, 0f, h - p)
            lineTo(0f, p)
            cubicTo(0f, c, c, 0f, p, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Draws an ultra-crisp, zero-blur-cost metaball liquid bridge connecting the main pill
 * and the detached bubble while splitting or merging — stays buttery at 120Hz on MediaTek/XOS.
 */
fun DrawScope.drawGooeyBridge(
    pillRightX: Float,
    bubbleLeftX: Float,
    centerY: Float,
    pillHeight: Float,
    bubbleRadius: Float,
    gapFraction: Float,
    color: Color = Color.Black
) {
    // gapFraction: 0f = fully merged, 1f = completely separated
    if (gapFraction >= 0.96f) return
    val bridgeStrength = (1f - gapFraction).coerceIn(0f, 1f)
    val startX = pillRightX - pillHeight * 0.22f
    val endX = bubbleLeftX + bubbleRadius * 0.35f
    if (endX <= startX) return

    val halfNeck = (pillHeight * 0.32f * bridgeStrength * bridgeStrength).coerceAtLeast(1f)
    val halfLeft = pillHeight * 0.46f * (0.55f + 0.45f * bridgeStrength)
    val halfRight = bubbleRadius * 0.88f * (0.55f + 0.45f * bridgeStrength)
    val midX = (startX + endX) / 2f

    val path = Path().apply {
        moveTo(startX, centerY - halfLeft)
        quadraticTo(midX, centerY - halfNeck, endX, centerY - halfRight)
        lineTo(endX, centerY + halfRight)
        quadraticTo(midX, centerY + halfNeck, startX, centerY + halfLeft)
        close()
    }
    drawPath(path, color = color)

    // Subtle specular droplet while detaching
    if (gapFraction in 0.42f..0.82f) {
        val dropR = (pillHeight * 0.11f * (1f - kotlin.math.abs(gapFraction - 0.62f) / 0.2f)).coerceAtLeast(0f)
        if (dropR > 0.5f) {
            drawCircle(color = color, radius = dropR, center = Offset(midX, centerY))
        }
    }
}
