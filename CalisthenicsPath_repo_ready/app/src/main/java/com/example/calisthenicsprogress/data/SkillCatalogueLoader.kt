package com.example.calisthenicsprogress.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Loads the versioned, offline 125-skill catalogue bundled with the app. */
object SkillCatalogueLoader {
    fun load(context: Context): List<Exercise> {
        val json = context.assets.open("skill_catalogue_0_2.json").bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        require(root.getInt("total_skills") == 125) { "Unexpected skill catalogue size" }
        val items = root.getJSONArray("skills")
        return buildList(items.length()) {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                val prerequisites = item.optJSONArray("prerequisites") ?: JSONArray()
                val groups = item.optJSONArray("prerequisite_groups") ?: JSONArray()
                add(
                    Exercise(
                        id = item.getString("id"),
                        name = item.getString("name"),
                        tree = item.getString("category").lowercase().replaceFirstChar(Char::uppercase),
                        orderIndex = item.getInt("order"),
                        targetValue = item.getInt("target"),
                        targetUnit = item.getString("target_unit"),
                        description = item.optString("training_note", "Use controlled, comfortable movement."),
                        prerequisiteId = if (prerequisites.length() > 0) prerequisites.getString(0) else "",
                        crossTreeRequirement = "",
                        difficulty = item.getString("difficulty").uppercase(),
                        baseUnlockXp = item.getInt("base_unlock_xp"),
                        equipment = item.optString("equipment", "None"),
                        prerequisitesJson = prerequisites.toString(),
                        prerequisiteGroupsJson = groups.toString(),
                        requiresBothSides = item.optBoolean("requires_both_sides", false),
                        requiresTechniqueReview = item.optBoolean("requires_technique_review", true),
                        trainingNote = item.optString("training_note", ""),
                        masteryThresholdsJson = item.optJSONObject("mastery_thresholds")?.toString()
                            ?: "{\"PRACTICED\":0.5,\"ADVANCED\":0.75,\"MASTERED\":1.0}",
                        targetIsMasteryBenchmark = item.optBoolean("target_is_mastery_benchmark", true),
                        autoWorkoutEligible = item.optBoolean("auto_workout_eligible", false),
                        reviewLabel = item.optString("review_label", "GENERAL_FORM_AWARENESS")
                    )
                )
            }
        }
    }
}
