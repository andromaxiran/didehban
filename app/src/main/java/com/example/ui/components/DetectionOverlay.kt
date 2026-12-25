package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DetectedObjectBox
import com.example.engine.PersianUtils
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.VazirmatnFontFamily
import kotlin.math.max

/**
 * Renders live corner-bracketed bounding boxes and Persian label pills precisely aligned with
 * CameraX PreviewView's FILL_CENTER scaleType, plus subtle radar corner reticle when armed.
 */
@Composable
fun DetectionOverlay(
    boxes: List<DetectedObjectBox>,
    frameWidth: Int,
    frameHeight: Int,
    isArmed: Boolean,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val strokePx = with(density) { 2.5.dp.toPx() }
    val cornerLenPx = with(density) { 18.dp.toPx() }
    val pillRadiusPx = with(density) { 6.dp.toPx() }
    val labelStyle = remember {
        TextStyle(
            fontFamily = VazirmatnFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = Color.White
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "hud_pulse")
    val reticleAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reticle_alpha"
    )

    // Keep context reference unused warning free
    LocalContext.current

    Canvas(modifier = modifier.fillMaxSize()) {
        val viewW = size.width
        val viewH = size.height
        val safeFrameW = frameWidth.coerceAtLeast(1).toFloat()
        val safeFrameH = frameHeight.coerceAtLeast(1).toFloat()

        // Match PreviewView.ScaleType.FILL_CENTER crop transform
        val scale = max(viewW / safeFrameW, viewH / safeFrameH)
        val scaledW = safeFrameW * scale
        val scaledH = safeFrameH * scale
        val offsetX = (viewW - scaledW) / 2f
        val offsetY = (viewH - scaledH) / 2f

        // Subtle industrial radar corner brackets when armed
        if (isArmed) {
            val pad = 20.dp.toPx()
            val bracket = 28.dp.toPx()
            val hudColor = AmberPrimary.copy(alpha = reticleAlpha)
            val sw = 3.dp.toPx()

            // Top-left
            drawLine(hudColor, Offset(pad, pad), Offset(pad + bracket, pad), sw, StrokeCap.Round)
            drawLine(hudColor, Offset(pad, pad), Offset(pad, pad + bracket), sw, StrokeCap.Round)
            // Top-right
            drawLine(hudColor, Offset(viewW - pad, pad), Offset(viewW - pad - bracket, pad), sw, StrokeCap.Round)
            drawLine(hudColor, Offset(viewW - pad, pad), Offset(viewW - pad, pad + bracket), sw, StrokeCap.Round)
            // Bottom-left
            drawLine(hudColor, Offset(pad, viewH - pad), Offset(pad + bracket, viewH - pad), sw, StrokeCap.Round)
            drawLine(hudColor, Offset(pad, viewH - pad), Offset(pad, viewH - pad - bracket), sw, StrokeCap.Round)
            // Bottom-right
            drawLine(hudColor, Offset(viewW - pad, viewH - pad), Offset(viewW - pad - bracket, viewH - pad), sw, StrokeCap.Round)
            drawLine(hudColor, Offset(viewW - pad, viewH - pad), Offset(viewW - pad, viewH - pad - bracket), sw, StrokeCap.Round)
        }

        // Draw detected object boxes
        for (box in boxes) {
            val left = (offsetX + box.left * scaledW).coerceIn(4f, viewW - 4f)
            val top = (offsetY + box.top * scaledH).coerceIn(4f, viewH - 4f)
            val right = (offsetX + box.right * scaledW).coerceIn(left + 8f, viewW - 4f)
            val bottom = (offsetY + box.bottom * scaledH).coerceIn(top + 8f, viewH - 4f)
            val boxW = right - left
            val boxH = bottom - top
            val accent = box.category.color

            // Soft tint interior
            drawRoundRect(
                color = accent.copy(alpha = 0.10f),
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(10f, 10f)
            )
            // Thin crisp frame
            drawRoundRect(
                color = accent.copy(alpha = 0.72f),
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = strokePx * 0.65f)
            )

            // High-visibility corner ticks
            val cl = minOf(cornerLenPx, boxW * 0.35f, boxH * 0.35f)
            val tickW = strokePx * 1.35f
            drawLine(accent, Offset(left, top), Offset(left + cl, top), tickW, StrokeCap.Round)
            drawLine(accent, Offset(left, top), Offset(left, top + cl), tickW, StrokeCap.Round)
            drawLine(accent, Offset(right, top), Offset(right - cl, top), tickW, StrokeCap.Round)
            drawLine(accent, Offset(right, top), Offset(right, top + cl), tickW, StrokeCap.Round)
            drawLine(accent, Offset(left, bottom), Offset(left + cl, bottom), tickW, StrokeCap.Round)
            drawLine(accent, Offset(left, bottom), Offset(left, bottom - cl), tickW, StrokeCap.Round)
            drawLine(accent, Offset(right, bottom), Offset(right - cl, bottom), tickW, StrokeCap.Round)
            drawLine(accent, Offset(right, bottom), Offset(right, bottom - cl), tickW, StrokeCap.Round)

            // Persian label pill above box
            val labelText = "${box.persianLabel} ${PersianUtils.formatPercent(box.confidence)}"
            val measured = textMeasurer.measure(labelText, style = labelStyle)
            val padH = 10.dp.toPx()
            val padV = 4.dp.toPx()
            val pillW = measured.size.width + padH * 2
            val pillH = measured.size.height + padV * 2
            val pillTop = (top - pillH - 6.dp.toPx()).coerceAtLeast(6.dp.toPx())
            val pillLeft = left.coerceIn(6.dp.toPx(), (viewW - pillW - 6.dp.toPx()).coerceAtLeast(6.dp.toPx()))

            drawRoundRect(
                color = BackgroundDark.copy(alpha = 0.85f),
                topLeft = Offset(pillLeft - 1.5f, pillTop - 1.5f),
                size = Size(pillW + 3f, pillH + 3f),
                cornerRadius = CornerRadius(pillRadiusPx + 1.5f, pillRadiusPx + 1.5f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(pillLeft, pillTop),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillRadiusPx, pillRadiusPx)
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(pillLeft + padH, pillTop + padV)
            )
        }
    }
}
