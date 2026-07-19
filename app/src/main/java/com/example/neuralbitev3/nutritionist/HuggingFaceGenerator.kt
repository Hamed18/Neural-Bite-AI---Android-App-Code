package com.example.neuralbitev3.nutritionist

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

data class HFMessage(
    val role: String,
    val content: String
)

data class HFChatRequest(
    val model: String,
    val messages: List<HFMessage>,
    val max_tokens: Int = 2048,
    val temperature: Float = 0.7f
)

data class HFChatResponse(
    val choices: List<HFChoice>
)

data class HFChoice(
    val message: HFMessage
)

interface HuggingFaceService {
    @POST("v1/chat/completions")
    suspend fun getChatCompletion(
        @Header("Authorization") token: String,
        @Header("extra-parameters") extra: String = "pass-through",
        @Body request: HFChatRequest
    ): HFChatResponse
}

/**
 * Generator backed by Hugging Face Inference API via Featherless AI provider.
 */
class HuggingFaceGenerator(
    private val apiToken: String,
    private val modelId: String = "google/gemma-2-2b-it"
) : Generator {

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val service: HuggingFaceService by lazy {
        Retrofit.Builder()
            .baseUrl("https://router.huggingface.co/featherless-ai/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(HuggingFaceService::class.java)
    }

    override suspend fun generate(prompt: String): String = withContext(Dispatchers.IO) {
        try {
            val response = service.getChatCompletion(
                token = "Bearer $apiToken",
                request = HFChatRequest(
                    model = modelId,
                    messages = listOf(
                        HFMessage("user", "You are a concise nutrition assistant. Provide ONLY the diet plan. No conversational filler.\n\n$prompt")
                    ),
                    max_tokens = 1024
                )
            )
            val rawContent = response.choices.firstOrNull()?.message?.content ?: "Error: No response"
            cleanResponse(rawContent)
        } catch (e: Exception) {
            e.printStackTrace()
            "Error: ${e.localizedMessage ?: "Unknown API error"}"
        }
    }

    /** Removes echoed prompts or model prefixes like 'Assistant:' */
    private fun cleanResponse(text: String): String {
        return text.replace(Regex("(?i)^.*Assistant:\\s*"), "") // Remove Assistant: prefix
            .replace(Regex("(?i)^.*### SYSTEM INSTRUCTIONS.*Produce the.*plan now:\\s*", RegexOption.DOT_MATCHES_ALL), "") // Remove echoed prompt if model fails
            .trim()
    }
}
