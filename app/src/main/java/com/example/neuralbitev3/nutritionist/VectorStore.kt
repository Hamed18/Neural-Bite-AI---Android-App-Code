package com.example.neuralbitev3.nutritionist

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.InputStreamReader

@Serializable
data class KnowledgeChunk(
    val id: String,
    val text: String,
    val source: String,       // e.g. "American Diabetes Association Guidelines 2024"
    val embedding: FloatArray
)

@Serializable
data class KnowledgeBase(val chunks: List<KnowledgeChunk>)

/**
 * Loads knowledge_vectors.json from assets/ once at app start and keeps it
 * in memory. For a larger knowledge base, swap this for a Room + sqlite-vec
 * table instead of holding everything as a List in RAM.
 */
class VectorStore(context: Context, assetFileName: String = "knowledge_vectors.json") {

    private val json = Json { ignoreUnknownKeys = true }

    val chunks: List<KnowledgeChunk> by lazy {
        context.assets.open(assetFileName).use { stream ->
            val text = InputStreamReader(stream).readText()
            json.decodeFromString<KnowledgeBase>(text).chunks
        }
    }
}
