
/*
 * SPDX-FileCopyrightText: 2026 kenway214
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.ailab

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import java.nio.FloatBuffer
import kotlin.math.roundToInt

object AIUtils {

    fun removeBackground(
        image: Bitmap,
        modelPath: String,
        trainedSize: Int = 1024
    ): Bitmap? {
        var env: OrtEnvironment? = null
        var session: OrtSession? = null
        var inputTensor: OnnxTensor? = null
        var output: OrtSession.Result? = null

        return try {
            env = OrtEnvironment.getEnvironment()
            session = env.createSession(modelPath, OrtSession.SessionOptions())

            val scaled = Bitmap.createScaledBitmap(image, trainedSize, trainedSize, true)
            val input = bitmapToFloatBuffer(scaled, trainedSize, trainedSize)
            
            val inputName = session.inputNames.first()
            inputTensor = OnnxTensor.createTensor(
                env,
                input,
                longArrayOf(1, 3, trainedSize.toLong(), trainedSize.toLong())
            )

            output = session.run(mapOf(inputName to inputTensor))
            val outputValue = output[0].value
            
            val outputArray = when {
                outputValue is Array<*> && outputValue[0] is Array<*> && (outputValue[0] as Array<*>)[0] is FloatArray -> {
                    (outputValue as Array<Array<FloatArray>>)[0]
                }
                outputValue is Array<*> && outputValue[0] is Array<*> && (outputValue[0] as Array<*>)[0] is Array<*> -> {
                    (outputValue as Array<Array<Array<FloatArray>>>)[0][0]
                }
                else -> null
            } ?: return null

            // Create mask bitmap
            val maskBmp = Bitmap.createBitmap(trainedSize, trainedSize, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(trainedSize * trainedSize)
            for (y in 0 until trainedSize) {
                for (x in 0 until trainedSize) {
                    val alpha = (outputArray[y][x] * 255f).roundToInt().coerceIn(0, 255)
                    pixels[y * trainedSize + x] = Color.argb(alpha, 255, 255, 255)
                }
            }
            maskBmp.setPixels(pixels, 0, trainedSize, 0, 0, trainedSize, trainedSize)

            // Efficiently apply mask using PorterDuff
            val result = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(result)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            
            canvas.drawBitmap(image, 0f, 0f, paint)
            paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
            
            val maskScaled = Bitmap.createScaledBitmap(maskBmp, image.width, image.height, true)
            canvas.drawBitmap(maskScaled, 0f, 0f, paint)
            
            // Cleanup intermediate bitmaps
            maskBmp.recycle()
            maskScaled.recycle()
            scaled.recycle()

            result
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            inputTensor?.close()
            output?.close()
            session?.close()
        }
    }

    // Background Remover remains as the primary AI tool

    private fun bitmapToFloatBuffer(
        bitmap: Bitmap,
        width: Int,
        height: Int
    ): FloatBuffer {
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val buffer = FloatBuffer.allocate(3 * width * height)
        var offsetR = 0
        var offsetG = width * height
        var offsetB = 2 * width * height

        for (p in pixels) {
            buffer.put(offsetR++, Color.red(p) / 255f)
            buffer.put(offsetG++, Color.green(p) / 255f)
            buffer.put(offsetB++, Color.blue(p) / 255f)
        }

        return buffer
    }
}
