package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import com.example.data.model.DetectedObjectBox
import com.example.data.model.PersianLabelMapper
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector.ObjectDetectorOptions

data class DetectionFrameResult(
    val boxes: List<DetectedObjectBox>,
    val inferenceTimeMs: Long,
    val frameWidth: Int,
    val frameHeight: Int,
    val error: String? = null
)

class ObjectDetectorEngine(
    private val context: Context,
    private val modelAssetPath: String = "efficientdet_lite0.tflite"
) {
    private val lock = Any()
    private var detector: ObjectDetector? = null
    private var currentThreshold: Float = 0.52f

    var initError: String? = null
        private set

    fun isReady(): Boolean = synchronized(lock) { detector != null }

    fun initialize(scoreThreshold: Float = 0.52f) {
        synchronized(lock) {
            if (detector != null && kotlin.math.abs(currentThreshold - scoreThreshold) < 0.01f) {
                return
            }
            closeInternal()
            try {
                val baseOptions = BaseOptions.builder()
                    .setModelAssetPath(modelAssetPath)
                    .build()

                val options = ObjectDetectorOptions.builder()
                    .setBaseOptions(baseOptions)
                    .setRunningMode(RunningMode.IMAGE)
                    .setMaxResults(8)
                    .setScoreThreshold(scoreThreshold.coerceIn(0.25f, 0.90f))
                    .build()

                detector = ObjectDetector.createFromOptions(context, options)
                currentThreshold = scoreThreshold
                initError = null
            } catch (e: Exception) {
                detector = null
                initError = e.localizedMessage ?: "خطا در بارگذاری مدل تشخیص تصویر"
            }
        }
    }

    fun detect(bitmap: Bitmap, scoreThreshold: Float): DetectionFrameResult {
        synchronized(lock) {
            if (detector == null || kotlin.math.abs(currentThreshold - scoreThreshold) >= 0.03f) {
                initialize(scoreThreshold)
            }
            val activeDetector = detector
                ?: return DetectionFrameResult(
                    boxes = emptyList(),
                    inferenceTimeMs = 0L,
                    frameWidth = bitmap.width,
                    frameHeight = bitmap.height,
                    error = initError ?: "موتور تشخیص آماده نیست"
                )

            val startMs = SystemClock.uptimeMillis()
            return try {
                val mpImage = BitmapImageBuilder(bitmap).build()
                val result = activeDetector.detect(mpImage)
                val elapsed = (SystemClock.uptimeMillis() - startMs).coerceAtLeast(1L)

                val width = bitmap.width.toFloat().coerceAtLeast(1f)
                val height = bitmap.height.toFloat().coerceAtLeast(1f)

                val mappedBoxes = result.detections().mapNotNull { detection ->
                    val topCategory = detection.categories().maxByOrNull { it.score() } ?: return@mapNotNull null
                    val rawLabel = topCategory.categoryName()
                    val mapped = PersianLabelMapper.map(rawLabel)
                    val rect = detection.boundingBox()
                    val left = (rect.left / width).coerceIn(0f, 1f)
                    val top = (rect.top / height).coerceIn(0f, 1f)
                    val right = (rect.right / width).coerceIn(0f, 1f)
                    val bottom = (rect.bottom / height).coerceIn(0f, 1f)
                    if (right <= left || bottom <= top) return@mapNotNull null

                    DetectedObjectBox(
                        left = left,
                        top = top,
                        right = right,
                        bottom = bottom,
                        rawLabel = rawLabel,
                        persianLabel = mapped.persianName,
                        category = mapped.category,
                        confidence = topCategory.score().coerceIn(0f, 1f)
                    )
                }

                DetectionFrameResult(
                    boxes = mappedBoxes,
                    inferenceTimeMs = elapsed,
                    frameWidth = bitmap.width,
                    frameHeight = bitmap.height
                )
            } catch (e: Exception) {
                DetectionFrameResult(
                    boxes = emptyList(),
                    inferenceTimeMs = 0L,
                    frameWidth = bitmap.width,
                    frameHeight = bitmap.height,
                    error = e.localizedMessage ?: "خطا در پردازش فریم"
                )
            }
        }
    }

    fun rotateAndMirror(source: Bitmap, rotationDegrees: Int, mirrorHorizontally: Boolean): Bitmap {
        if (rotationDegrees == 0 && !mirrorHorizontally) return source
        val matrix = Matrix().apply {
            if (rotationDegrees != 0) {
                postRotate(rotationDegrees.toFloat())
            }
            if (mirrorHorizontally) {
                postScale(-1f, 1f)
            }
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun closeInternal() {
        runCatching { detector?.close() }
        detector = null
    }

    fun close() {
        synchronized(lock) {
            closeInternal()
        }
    }
}
