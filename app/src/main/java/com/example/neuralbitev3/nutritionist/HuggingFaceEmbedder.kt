package com.example.neuralbitev3.nutritionist

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface HuggingFaceEmbedService {
    @POST("models/{modelId}")
    suspend fun getEmbedding(
        @Path("modelId") modelId: String,
        @Header("Authorization") token: String,
        @Body body: Map<String, String>
    ): List<Float>
}

class HuggingFaceEmbedder(
    private val apiToken: String,
    private val modelId: String = "BAAI/bge-small-en-v1.5"
) : Embedder {

    private val service: HuggingFaceEmbedService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api-inference.huggingface.co/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(HuggingFaceEmbedService::class.java)
    }

    override suspend fun embed(text: String): FloatArray = withContext(Dispatchers.IO) {
        try {
            val response = service.getEmbedding(
                modelId = modelId,
                token = "Bearer $apiToken",
                body = mapOf("inputs" to text)
            )
            response.toFloatArray()
        } catch (e: Exception) {
            e.printStackTrace()
            FloatArray(384) 
        }
    }
}
