package com.example.neuralbitev3.nutritionist

import kotlin.math.sqrt

/**
 * Pluggable interface so the mobile dev can swap in whichever on-device
 * embedding model / SLM they choose (Gemini Nano via AICore, a GGUF model
 * through llama.cpp/MediaPipe LLM Inference API, etc). Implement these two
 * against whatever runtime is picked and the rest of this class needs no changes.
 */
interface Embedder {
    suspend fun embed(text: String): FloatArray
}

interface Generator {
    suspend fun generate(prompt: String): String
}

class RAGEngine(
    private val vectorStore: VectorStore,
    private val embedder: Embedder,
    private val generator: Generator,
    private val topK: Int = 5
) {

    suspend fun retrieve(query: String): List<KnowledgeChunk> {
        val queryVector = embedder.embed(query)
        return vectorStore.chunks
            .map { it to cosineSimilarity(queryVector, it.embedding) }
            .sortedByDescending { it.second }
            .take(topK)
            .map { it.first }
    }

    suspend fun generatePlan(profile: UserProfile): Pair<String, List<String>> {
        val query = profile.toQuery()
        val relevantChunks = retrieve(query)

        val contextBlock = relevantChunks.joinToString("\n\n") { chunk ->
            "[Source: ${chunk.source}]\n${chunk.text}"
        }

        val prompt = buildString {
            appendLine("Provide a ${profile.durationDays}-day diet plan for a ${profile.age}yo ${profile.gender}.")
            appendLine("Budget: ${profile.budgetLevel}. Preference: ${profile.dietaryPreference}.")
            appendLine()
            appendLine("Use these medical facts ONLY:")
            appendLine(contextBlock)
            appendLine()
            appendLine("Format: List meals for each day clearly with bullet points. Cite sources in (brackets).")
        }

        val rawOutput = generator.generate(prompt)
        val sources = relevantChunks.map { it.source }.distinct()
        return rawOutput to sources
    }

    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        var dot = 0f; var normA = 0f; var normB = 0f
        val minSize = minOf(a.size, b.size)
        for (i in 0 until minSize) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denom = sqrt(normA) * sqrt(normB)
        return if (denom == 0f) 0f else dot / denom
    }
}
