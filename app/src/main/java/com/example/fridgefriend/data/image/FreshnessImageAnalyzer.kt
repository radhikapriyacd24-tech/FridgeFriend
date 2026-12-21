package com.example.fridgefriend.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import com.example.fridgefriend.FoodPredictionSelector
import com.example.fridgefriend.domain.freshness.FreshnessAssessment
import com.example.fridgefriend.domain.freshness.JointFreshnessSelector
import com.example.fridgefriend.domain.freshness.SupportedFood
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Runs the optional joint condition model on a letterboxed photo. */
class FreshnessImageAnalyzer(context: Context) : AutoCloseable {
    private val interpreter: Interpreter
    val foods: List<SupportedFood>
    private val size: Int

    init {
        val assets = context.applicationContext.assets
        val labels = assets.open("freshness_labels.txt").bufferedReader().use { it.readLines() }
        require(labels.isNotEmpty() && labels.size % 2 == 0)
        foods = labels.chunked(2).map { pair ->
            val name = pair[0].removeSuffix("_fresh")
            require(pair == listOf("${name}_fresh", "${name}_rotten"))
            SupportedFood.entries.single { it.displayName == name }
        }
        require(foods.distinct().size == foods.size)
        val bytes = assets.open("fridgefriend_freshness.tflite").use { it.readBytes() }
        val buffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        buffer.put(bytes).rewind()
        val loaded = Interpreter(buffer, Interpreter.Options().setNumThreads(2))
        try {
            val input = loaded.getInputTensor(0)
            val shape = input.shape()
            require(shape.size == 4 && shape[0] == 1 && shape[1] == shape[2] && shape[3] == 3)
            require(input.dataType() == DataType.FLOAT32)
            val output = loaded.getOutputTensor(0)
            require(output.dataType() == DataType.FLOAT32 && output.shape().contentEquals(intArrayOf(1, labels.size)))
            size = shape[1]
            interpreter = loaded
        } catch (e: Exception) {
            loaded.close()
            throw e
        }
    }

    /** Call from the same background executor used for food recognition. */
    fun assess(bitmap: Bitmap, food: SupportedFood): FreshnessAssessment {
        if (food !in foods) return FreshnessAssessment.UnsupportedFood
        return JointFreshnessSelector.select(food, foods, predict(bitmap))
    }

    /** Returns the rotation-averaged joint food and condition probabilities. */
    fun predict(bitmap: Bitmap): FloatArray {
        val square = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(square)
        canvas.drawColor(Color.BLACK)
        val scale = minOf(size.toFloat() / bitmap.width, size.toFloat() / bitmap.height)
        val width = bitmap.width * scale
        val height = bitmap.height * scale
        val left = (size - width) / 2f
        val top = (size - height) / 2f
        canvas.drawBitmap(bitmap, null, RectF(left, top, left + width, top + height), Paint(Paint.FILTER_BITMAP_FLAG))
        val predictions = mutableListOf<FloatArray>()
        try {
            for (degrees in intArrayOf(0, 90, 180, 270)) {
                val view = if (degrees == 0) square else Bitmap.createBitmap(
                    square, 0, 0, size, size, Matrix().apply { postRotate(degrees.toFloat()) }, true
                )
                try {
                    val pixels = IntArray(size * size)
                    view.getPixels(pixels, 0, size, 0, 0, size, size)
                    val input = ByteBuffer.allocateDirect(size * size * 3 * Float.SIZE_BYTES)
                        .order(ByteOrder.nativeOrder())
                    for (pixel in pixels) {
                        input.putFloat(((pixel shr 16) and 255).toFloat())
                        input.putFloat(((pixel shr 8) and 255).toFloat())
                        input.putFloat((pixel and 255).toFloat())
                    }
                    input.rewind()
                    val output = Array(1) { FloatArray(foods.size * 2) }
                    interpreter.run(input, output)
                    predictions.add(output[0])
                } finally {
                    if (view !== square) view.recycle()
                }
            }
        } finally {
            square.recycle()
        }
        return checkNotNull(FoodPredictionSelector.averageRotatedPredictions(predictions))
    }

    override fun close() = interpreter.close()
}
