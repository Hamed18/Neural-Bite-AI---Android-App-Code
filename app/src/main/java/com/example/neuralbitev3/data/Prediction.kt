package com.example.neuralbitev3.data

import android.graphics.Bitmap

data class Prediction(
    val label: String,
    val confidence: Float,
    val allProbabilities: Map<String, Float> = emptyMap(),
    val isRecognized: Boolean = true,
    val detectedFruit: String? = null,
    val qualityError: String? = null,
    val explanation: String? = null,
    val isAmbiguous: Boolean = false,
    val heatmap: Bitmap? = null,
    val occlusionMap: Bitmap? = null,
    val evidencePoints: List<String> = emptyList()
)
