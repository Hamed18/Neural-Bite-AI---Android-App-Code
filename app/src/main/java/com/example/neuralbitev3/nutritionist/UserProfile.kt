package com.example.neuralbitev3.nutritionist

/**
 * Collected via the multi-turn chatbot intake flow.
 * Persisted locally with Room (see UserProfileEntity below).
 */
data class UserProfile(
    val age: Int,
    val gender: String,
    val currentDisease: List<String> = emptyList(),
    val healthHistory: List<String> = emptyList(),
    val dietaryPreference: String,      // e.g. "Mediterranean", "Vegetarian"
    val budgetLevel: String,            // e.g. "Low", "Medium", "High"
    val durationDays: Int
) {
    /** Builds the contextual query string sent into the RAG pipeline. */
    fun toQuery(): String {
        val diseasePart = if (currentDisease.isNotEmpty())
            " with ${currentDisease.joinToString(" and ")}" else ""
        return "Create a $durationDays-day, ${budgetLevel.lowercase()}-budget " +
            "$dietaryPreference diet plan for a $age-year-old $gender$diseasePart."
    }
}

data class DietPlan(
    val summary: String,
    val dailyMeals: List<DayPlan>,
    val citedSources: List<String>
)

data class DayPlan(
    val day: Int,
    val meals: List<Meal>
)

data class Meal(
    val name: String,       // "Breakfast", "Lunch", "Dinner", "Snack"
    val items: List<String>,
    val notes: String? = null
)
