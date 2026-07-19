package com.example.neuralbitev3.nutritionist

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * DI container for RAG components.
 * Wires local VectorStore with cloud-based Hugging Face Embedder and Generator.
 */
class AppContainer(private val context: Context) {

    private val vectorStore by lazy { VectorStore(context) }

    // Replace with your real Hugging Face API Token
    private val hfToken = "YOUR_HF_TOKEN_HERE"

    private val embedder by lazy { HuggingFaceEmbedder(hfToken) }

    private val generator by lazy { HuggingFaceGenerator(hfToken) }

    private val database by lazy { AppDatabase.getInstance(context) }

    fun provideChatViewModelFactory(): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val ragEngine = RAGEngine(
                    vectorStore = vectorStore,
                    embedder = embedder,
                    generator = generator
                )
                @Suppress("UNCHECKED_CAST")
                return ChatViewModel(
                    ragEngine = ragEngine,
                    userProfileDao = database.userProfileDao(),
                    chatMessageDao = database.chatMessageDao()
                ) as T
            }
        }
}
