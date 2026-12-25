package com.example.data.local

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.DetectedObjectBox
import com.example.engine.PersianUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class EvidenceStorage(private val context: Context) {

    private val capturesDir: File
        get() = File(context.filesDir, "captures").apply {
            if (!exists()) mkdirs()
        }

    private val persianTypeface: Typeface by lazy {
        try {
            ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
    }

    suspend fun saveAnnotatedSnapshot(
        source: Bitmap,
        boxes: List<DetectedObjectBox>,
        postName: String,
        timestampMillis: Long
    ): String? = withContext(Dispatchers.IO) {
        try {
            val maxDim = 1080
            val scale = if (maxOf(source.width, source.height) > maxDim) {
                maxDim.toFloat() / maxOf(source.width, source.height).toFloat()
            } else {
                1f
            }
            val targetW = (source.width * scale).toInt().coerceAtLeast(1)
            val targetH = (source.height * scale).toInt().coerceAtLeast(1)

            val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            canvas.drawBitmap(source, null, RectF(0f, 0f, targetW.toFloat(), targetH.toFloat()), null)

            val strokeWidth = (targetW * 0.006f).coerceAtLeast(4f)
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (targetW * 0.032f).coerceIn(22f, 38f)
                typeface = persianTypeface
            }

            // Draw bounding boxes and Persian label pills
            for (box in boxes) {
                val left = box.left * targetW
                val top = box.top * targetH
                val right = box.right * targetW
                val bottom = box.bottom * targetH
                val colorInt = box.category.colorInt

                boxPaint.color = colorInt
                canvas.drawRoundRect(RectF(left, top, right, bottom), 12f, 12f, boxPaint)

                val labelText = "${box.persianLabel} ${PersianUtils.formatPercent(box.confidence)}"
                val textWidth = textPaint.measureText(labelText)
                val padH = 14f
                val pillHeight = textPaint.textSize + 18f
                val pillTop = (top - pillHeight - 6f).coerceAtLeast(6f)
                val pillLeft = left.coerceIn(6f, (targetW - textWidth - padH * 2).coerceAtLeast(6f))
                val pillRect = RectF(
                    pillLeft,
                    pillTop,
                    pillLeft + textWidth + padH * 2,
                    pillTop + pillHeight
                )
                fillPaint.color = colorInt
                canvas.drawRoundRect(pillRect, 10f, 10f, fillPaint)
                canvas.drawText(
                    labelText,
                    pillRect.left + padH,
                    pillRect.bottom - 10f,
                    textPaint
                )
            }

            // Draw crisp Shamsi date & time stamp badge in the bottom-right corner
            val shamsiDate = PersianUtils.formatShamsiDate(timestampMillis)
            val clockText = PersianUtils.formatTime(timestampMillis)
            val line1 = "$shamsiDate  $clockText"
            val line2 = "دیده‌بان • $postName"

            val primaryStampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (targetW * 0.031f).coerceIn(20f, 34f)
                typeface = Typeface.create(persianTypeface, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val secondaryStampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(245, 158, 11) // Industrial Amber #F59E0B
                textSize = (targetW * 0.023f).coerceIn(15f, 25f)
                typeface = persianTypeface
                textAlign = Paint.Align.RIGHT
            }

            val badgeMargin = (targetW * 0.025f).coerceIn(14f, 28f)
            val padX = (targetW * 0.022f).coerceIn(14f, 24f)
            val padY = (targetH * 0.014f).coerceIn(10f, 18f)
            val lineGap = (targetH * 0.006f).coerceIn(4f, 10f)

            val contentW = maxOf(
                primaryStampPaint.measureText(line1),
                secondaryStampPaint.measureText(line2)
            )
            val badgeW = contentW + padX * 2f
            val badgeH = primaryStampPaint.textSize + secondaryStampPaint.textSize + lineGap + padY * 2f

            val badgeRight = targetW - badgeMargin
            val badgeBottom = targetH - badgeMargin
            val badgeRect = RectF(
                (badgeRight - badgeW).coerceAtLeast(badgeMargin),
                (badgeBottom - badgeH).coerceAtLeast(badgeMargin),
                badgeRight,
                badgeBottom
            )

            // Semi-transparent dark backing + subtle amber border
            fillPaint.color = Color.argb(205, 11, 15, 20)
            canvas.drawRoundRect(badgeRect, 14f, 14f, fillPaint)

            val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = (targetW * 0.0025f).coerceAtLeast(2f)
                color = Color.argb(180, 245, 158, 11)
            }
            canvas.drawRoundRect(badgeRect, 14f, 14f, badgeBorderPaint)

            val textAnchorX = badgeRect.right - padX
            val line1Baseline = badgeRect.top + padY + primaryStampPaint.textSize * 0.85f
            val line2Baseline = line1Baseline + lineGap + secondaryStampPaint.textSize * 0.9f
            canvas.drawText(line1, textAnchorX, line1Baseline, primaryStampPaint)
            canvas.drawText(line2, textAnchorX, line2Baseline, secondaryStampPaint)

            val file = File(capturesDir, "evidence_${timestampMillis}.jpg")
            FileOutputStream(file).use { stream ->
                output.compress(Bitmap.CompressFormat.JPEG, 84, stream)
            }
            output.recycle()
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deleteFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun deleteAllFiles() {
        runCatching {
            capturesDir.listFiles()?.forEach { it.delete() }
        }
    }

    fun createShareIntent(imagePath: String, caption: String): Intent? {
        val file = File(imagePath)
        if (!file.exists()) return null
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
