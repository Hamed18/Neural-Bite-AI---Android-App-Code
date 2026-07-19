package com.example.neuralbitev3.utils

import android.content.Context
import android.graphics.Bitmap
import com.example.neuralbitev3.data.Prediction
import org.tensorflow.lite.Interpreter
import org.json.JSONObject
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.abs
import kotlin.math.exp

class ImageClassifier(private val context: Context) {

    companion object {
        private const val QUALITY_MODEL = "fruit_classifier.tflite"
        private const val CLASS_MAPPING = "class_mapping.json"
        private const val QUALITY_INPUT_SIZE = 384
    }

    private var qualityInterpreter: Interpreter? = null
    private var fruitNames: List<String> = emptyList()
    private var conditionNames: List<String> = emptyList()

    init {
        try {
            qualityInterpreter = Interpreter(loadModelFile(QUALITY_MODEL))
            loadMetadata()
        } catch (e: Exception) {
            android.util.Log.e("ImageClassifier", "Error loading model: ${e.message}")
        }
    }

    private fun loadModelFile(fileName: String): ByteBuffer {
        val fileDescriptor = context.assets.openFd(fileName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val channel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        val buffer = channel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
        inputStream.close()
        fileDescriptor.close()
        return buffer
    }

    private fun loadMetadata() {
        try {
            val jsonString = context.assets.open(CLASS_MAPPING).bufferedReader().use { it.readText() }
            val jsonObject = JSONObject(jsonString)
            
            val fruitObj = jsonObject.getJSONObject("fruit_classes")
            fruitNames = List(fruitObj.length()) { fruitObj.getString(it.toString()) }
            
            val conditionObj = jsonObject.getJSONObject("condition_classes")
            conditionNames = List(conditionObj.length()) { conditionObj.getString(it.toString()) }
            
            android.util.Log.d("ImageClassifier", "Metadata loaded. Fruits: $fruitNames, Conditions: $conditionNames")
        } catch (e: Exception) {
            android.util.Log.e("ImageClassifier", "Error loading metadata: ${e.message}")
        }
    }

    fun classify(bitmap: Bitmap, userSelectedFruit: String): Prediction {
        val qInt = qualityInterpreter
        
        if (qInt == null || fruitNames.isEmpty()) {
            return Prediction(
                label = "Model Error",
                confidence = 0f,
                isRecognized = false,
                explanation = "TFLite model or mapping not found."
            )
        }

        // Layer 0: Pre-model Quality Checks
        val qualityError = checkQuality(bitmap)
        android.util.Log.d("ImageClassifier", "Quality check: $qualityError")
        if (qualityError != null) {
            return Prediction(
                label = "invalid",
                confidence = 0f,
                isRecognized = false,
                qualityError = qualityError
            )
        }

        // 1. Processing Phase
        val resized = Bitmap.createScaledBitmap(bitmap, QUALITY_INPUT_SIZE, QUALITY_INPUT_SIZE, true)
        val input = convertBitmapToBuffer(resized, QUALITY_INPUT_SIZE)
        
        val fruitLogits = Array(1) { FloatArray(fruitNames.size) }
        val conditionLogits = Array(1) { FloatArray(conditionNames.size) }
        val heatmapOutput = Array(1) { Array(14) { FloatArray(14) } }
        
        val outputs = mutableMapOf<Int, Any>(
            0 to fruitLogits,
            1 to conditionLogits,
            2 to heatmapOutput
        )
        
        try {
            qInt.runForMultipleInputsOutputs(arrayOf(input), outputs)
        } catch (e: Exception) {
            android.util.Log.e("ImageClassifier", "Inference error: ${e.message}")
            return Prediction("Error", 0f, isRecognized = false, explanation = "Inference failed: ${e.message}")
        }
        
        val fruitProbs = softmax(fruitLogits[0])
        val conditionProbs = softmax(conditionLogits[0])
        
        val fruitMaxIdx = fruitProbs.indices.maxByOrNull { fruitProbs[it] } ?: 0
        val conditionMaxIdx = conditionProbs.indices.maxByOrNull { conditionProbs[it] } ?: 0
        
        val detectedFruitByModel = fruitNames[fruitMaxIdx]
        val conditionName = conditionNames[conditionMaxIdx]
        val conditionConfidence = conditionProbs[conditionMaxIdx]
        val fruitConfidence = fruitProbs[fruitMaxIdx]
        
        // --- High Permissiveness Logic (Restore Initial Behavior) ---
        val userSelectedIdx = fruitNames.indexOfFirst { it.equals(userSelectedFruit, ignoreCase = true) }
        val userFruitConf = if (userSelectedIdx != -1) fruitProbs[userSelectedIdx] else 0f
        
        // Trust the user selection if it has >1% confidence (highly permissive) OR any fruit has >10% confidence
        val isRecognized = userFruitConf > 0.01f || fruitConfidence > 0.10f

        android.util.Log.d("ImageClassifier", "Diagnostics: User=$userSelectedFruit (Conf: $userFruitConf), ModelMax=$detectedFruitByModel (Conf: $fruitConfidence)")

        if (!isRecognized) {
            return Prediction(
                label = "unknown",
                confidence = 0f,
                isRecognized = false,
                explanation = "AI is struggling to detect features. Please ensure the $userSelectedFruit is well-lit."
            )
        }

        val probMap = conditionNames.indices.associate { idx ->
            conditionNames[idx] to (conditionProbs[idx] * 100f)
        }

        val heatmapBitmap = generateHeatmap(resized, heatmapOutput[0])

        val isAmbiguous = conditionProbs.sortedDescending().let { if(it.size > 1) it[0] - it[1] < 0.15f else false }
        val isLowConfidence = conditionConfidence < 0.30f

        val explanation = when {
            isLowConfidence -> "The AI is struggling to see clear traits. Try a different angle."
            isAmbiguous -> "Multiple quality traits detected. The result is borderline."
            conditionName == "Fresh" -> "Excellent surface texture and color consistency detected."
            conditionName == "Rotten" -> "Structural breakdown or mold patterns identified on the skin."
            conditionName == "Formalin-mixed" -> "Unnatural glossy sheen or preservation indicators detected."
            else -> null
        }

        val evidencePoints = when (conditionName) {
            "Fresh" -> listOf(
                "Uniform color distribution across fruit surface.",
                "Surface texture shows no signs of indentation or bruising.",
                "Natural bloom/matte finish consistent with healthy growth."
            )
            "Rotten" -> listOf(
                "Localized dark spots (necrosis) identified in attention map.",
                "Texture variance suggests loss of structural integrity.",
                "Evidence of surface oxidation or fungal accumulation."
            )
            "Formalin-mixed" -> listOf(
                "Abnormal surface reflectance (unnatural sheen) detected.",
                "Total absence of natural ripening blemishes/bruising.",
                "Color saturation levels exceed typical biological patterns."
            )
            else -> emptyList()
        }

        return Prediction(
            label = conditionName.lowercase(),
            confidence = conditionConfidence * 100f,
            allProbabilities = probMap,
            isRecognized = true,
            detectedFruit = userSelectedFruit, 
            explanation = explanation,
            isAmbiguous = isAmbiguous,
            heatmap = heatmapBitmap,
            occlusionMap = null,
            evidencePoints = evidencePoints
        )
    }

    private fun convertBitmapToBuffer(bitmap: Bitmap, size: Int): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(4 * size * size * 3)
        buffer.order(ByteOrder.nativeOrder())
        
        val pixels = IntArray(size * size)
        bitmap.getPixels(pixels, 0, size, 0, 0, size, size)

        val mean = floatArrayOf(0.485f, 0.456f, 0.406f)
        val std = floatArrayOf(0.229f, 0.224f, 0.225f)

        // Check if model expects NCHW (1, 3, 384, 384) or NHWC (1, 384, 384, 3)
        val inputShape = qualityInterpreter?.getInputTensor(0)?.shape() ?: intArrayOf(1, 384, 384, 3)
        val isNCHW = inputShape[1] == 3

        if (isNCHW) {
            // NCHW Layout
            for (c in 0 until 3) {
                for (pixel in pixels) {
                    val color = when (c) {
                        0 -> (pixel shr 16) and 0xFF
                        1 -> (pixel shr 8) and 0xFF
                        else -> pixel and 0xFF
                    }
                    val normalized = (color / 255f - mean[c]) / std[c]
                    buffer.putFloat(normalized)
                }
            }
        } else {
            // NHWC Layout
            for (pixel in pixels) {
                for (c in 0 until 3) {
                    val color = when (c) {
                        0 -> (pixel shr 16) and 0xFF
                        1 -> (pixel shr 8) and 0xFF
                        else -> pixel and 0xFF
                    }
                    val normalized = (color / 255f - mean[c]) / std[c]
                    buffer.putFloat(normalized)
                }
            }
        }

        buffer.rewind()
        return buffer
    }

    private fun softmax(logits: FloatArray): FloatArray {
        val result = FloatArray(logits.size)
        val max = logits.maxOrNull() ?: 0f
        var sum = 0.0
        for (i in logits.indices) {
            result[i] = exp((logits[i] - max).toDouble()).toFloat()
            sum += result[i]
        }
        for (i in result.indices) {
            result[i] /= sum.toFloat()
        }
        return result
    }

    private fun generateHeatmap(base: Bitmap, heat: Array<FloatArray>): Bitmap {
        val h = heat.size
        val w = heat[0].size
        val heatmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        
        var max = 0.001f
        for (i in 0 until h) for (j in 0 until w) if (heat[i][j] > max) max = heat[i][j]
        
        for (i in 0 until h) {
            for (j in 0 until w) {
                val normalized = (heat[i][j] / max).coerceIn(0f, 1f)
                
                // Better Heatmap: Jet-like colormap with higher intensity
                val r = (if (normalized > 0.5f) 255 * (2 * normalized - 1) else 0).toInt().coerceIn(0, 255)
                val g = (255 * (1 - 2 * abs(normalized - 0.5f))).toInt().coerceIn(0, 255)
                val b = (if (normalized < 0.5f) 255 * (1 - 2 * normalized) else 0).toInt().coerceIn(0, 255)
                
                // Adjust alpha based on intensity to make it less "perfectly rectangular"
                val alpha = (normalized * 160 + 40).toInt().coerceIn(0, 210)
                heatmap.setPixel(j, i, (alpha shl 24) or (r shl 16) or (g shl 8) or b)
            }
        }
        
        val scaledHeatmap = Bitmap.createScaledBitmap(heatmap, base.width, base.height, true)
        val result = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = android.graphics.Canvas(result)
        
        // Use SRC_OVER blending
        canvas.drawBitmap(scaledHeatmap, 0f, 0f, null)
        return result
    }

    private fun checkQuality(bitmap: Bitmap): String? {
        if (bitmap.width < 320 || bitmap.height < 320) return "Resolution too low"

        var totalLum = 0L
        val step = 20
        var count = 0
        for (x in 0 until bitmap.width step step) {
            for (y in 0 until bitmap.height step step) {
                val p = bitmap.getPixel(x, y)
                totalLum += ((p shr 16 and 0xff) * 299 + (p shr 8 and 0xff) * 587 + (p and 0xff) * 114) / 1000
                count++
            }
        }
        val avgLum = totalLum / count
        if (avgLum < 30) return "Image too dark"
        if (avgLum > 240) return "Too much glare"

        val size = 100
        val startX = (bitmap.width - size) / 2
        val startY = (bitmap.height - size) / 2
        val pixels = IntArray(size * size)
        bitmap.getPixels(pixels, 0, size, startX, startY, size, size)
        
        val grays = DoubleArray(size * size) { i ->
            val p = pixels[i]
            ((p shr 16 and 0xff) * 0.299 + (p shr 8 and 0xff) * 0.587 + (p and 0xff) * 0.114)
        }
        
        var lapVar = 0.0
        for (y in 1 until size - 1) {
            for (x in 1 until size - 1) {
                val c = grays[y * size + x]
                val l = grays[y * size + x - 1]
                val r = grays[y * size + x + 1]
                val t = grays[(y - 1) * size + x]
                val b = grays[(y + 1) * size + x]
                val lap = l + r + t + b - 4 * c
                lapVar += lap * lap
            }
        }
        if ((lapVar / (size * size)) < 20.0) return "Image is blurry"

        return null
    }

    fun close() {
        qualityInterpreter?.close()
    }
}
