package com.example.neuralbitev3.nutritionist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatMessage(val text: String, val isUser: Boolean)

/**
 * Ordered steps of the guided intake conversation. DONE is a sentinel with
 * no prompt -- reaching it triggers profile persistence + plan generation.
 */
enum class IntakeStep(val prompt: String) {
    AGE("Hi! Let's build your personalized diet plan. First, how old are you?"),
    GENDER("Got it. What's your gender? (male / female / other)"),
    DISEASE(
        "Do you have any current medical condition(s)? " +
            "(e.g. \"Type 2 Diabetes, Hypertension\" -- comma-separated, or type \"none\")"
    ),
    HISTORY("Any relevant health history, allergies, or past conditions? (or type \"none\")"),
    PREFERENCE("Any dietary preference? (e.g. Vegetarian, Mediterranean, Halal, or \"no preference\")"),
    BUDGET("What's your budget level? (Low / Medium / High)"),
    DURATION("Finally, how many days should the diet plan cover? (e.g. 7, 14, 30)"),
    DONE("")
}

data class ChatState(
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val currentStep: IntakeStep = IntakeStep.AGE,
    val profileDraft: Map<String, String> = emptyMap(),
    val error: String? = null
)

sealed class ChatIntent {
    data class SendMessage(val text: String) : ChatIntent()
}

class ChatViewModel(
    private val ragEngine: RAGEngine,
    private val userProfileDao: UserProfileDao,
    private val chatMessageDao: ChatMessageDao
) : ViewModel() {

    private val _state = MutableStateFlow(
        ChatState(messages = listOf(ChatMessage(IntakeStep.AGE.prompt, isUser = false)))
    )
    val state: StateFlow<ChatState> = _state.asStateFlow()

    fun handleIntent(intent: ChatIntent) {
        when (intent) {
            is ChatIntent.SendMessage -> onUserMessage(intent.text)
        }
    }

    /**
     * Guided-intake state machine. Each reply is validated against the
     * current step; on success it's stored in profileDraft and the bot
     * asks the next question. Invalid input re-prompts on the SAME step
     * instead of advancing. Once DURATION is answered, the profile is
     * persisted to Room and plan generation kicks off automatically.
     */
    private fun onUserMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val current = _state.value
        val userMsg = ChatMessage(trimmed, isUser = true)
        viewModelScope.launch { chatMessageDao.insert(ChatMessageEntity(text = trimmed, isUser = true)) }

        val step = current.currentStep
        if (step == IntakeStep.DONE) return // intake already finished; ignore stray messages

        val (fieldKey, error) = validate(step, trimmed)
        if (error != null) {
            _state.value = current.copy(
                messages = current.messages + userMsg + ChatMessage(error, isUser = false)
            )
            return
        }

        val updatedDraft = current.profileDraft + (fieldKey to trimmed)
        val nextStep = IntakeStep.entries[step.ordinal + 1]

        if (nextStep == IntakeStep.DONE) {
            _state.value = current.copy(
                messages = current.messages + userMsg,
                profileDraft = updatedDraft,
                currentStep = nextStep
            )
            startPlanGeneration(updatedDraft)
        } else {
            _state.value = current.copy(
                messages = current.messages + userMsg + ChatMessage(nextStep.prompt, isUser = false),
                profileDraft = updatedDraft,
                currentStep = nextStep
            )
        }
    }

    /** Returns (fieldKey, errorMessageOrNull). A non-null error keeps the user on the same step. */
    private fun validate(step: IntakeStep, input: String): Pair<String, String?> = when (step) {
        IntakeStep.AGE -> {
            val age = input.toIntOrNull()
            if (age == null || (age !in 1..120)) "age" to "Please enter a valid age as a number (1-120)."
            else "age" to null
        }
        IntakeStep.GENDER -> "gender" to null
        IntakeStep.DISEASE -> "disease" to null
        IntakeStep.HISTORY -> "history" to null
        IntakeStep.PREFERENCE -> "preference" to null
        IntakeStep.BUDGET -> {
            if (input.lowercase() !in listOf("low", "medium", "high"))
                "budget" to "Please answer with Low, Medium, or High."
            else "budget" to null
        }
        IntakeStep.DURATION -> {
            val days = input.toIntOrNull()
            if (days == null || days !in 1..90) "duration" to "Please enter a number of days between 1 and 90."
            else "duration" to null
        }
        IntakeStep.DONE -> "done" to null
    }

    private fun startPlanGeneration(draft: Map<String, String>) {
        fun listOrEmpty(v: String?) =
            v?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() && it.lowercase() != "none" }
                ?: emptyList()

        val profile = UserProfile(
            age = draft["age"]?.toIntOrNull() ?: return,
            gender = draft["gender"] ?: "unspecified",
            currentDisease = listOrEmpty(draft["disease"]),
            healthHistory = listOrEmpty(draft["history"]),
            dietaryPreference = draft["preference"]?.takeIf { it.lowercase() != "no preference" }
                ?: "Balanced",
            budgetLevel = draft["budget"]?.replaceFirstChar { it.uppercase() } ?: "Medium",
            durationDays = draft["duration"]?.toIntOrNull() ?: 7
        )

        _state.value = _state.value.copy(isGenerating = true)

        viewModelScope.launch {
            try {
                userProfileDao.insert(profile.toEntity())

                val (planText, sources) = ragEngine.generatePlan(profile)
                val resultText = planText + "\n\nSources: " + sources.joinToString(", ")
                chatMessageDao.insert(ChatMessageEntity(text = resultText, isUser = false))

                _state.value = _state.value.copy(
                    isGenerating = false,
                    messages = _state.value.messages + ChatMessage(resultText, isUser = false)
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isGenerating = false,
                    error = "Failed to generate plan: ${e.localizedMessage}. " +
                            "Please check your internet connection and Hugging Face API token."
                )
            }
        }
    }

    /** Resets the conversation to start a fresh intake for a new plan. */
    fun startNewIntake() {
        _state.value = ChatState(
            messages = listOf(ChatMessage(IntakeStep.AGE.prompt, isUser = false))
        )
    }
}
