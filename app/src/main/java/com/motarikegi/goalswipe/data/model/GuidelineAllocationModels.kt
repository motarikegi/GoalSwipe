package com.motarikegi.goalswipe.data.model

enum class AllocationAction { INSERT, UPDATE, NONE }

data class GuidelineAllocationResult(
    val inserted: Int,
    val updated: Int,
    val alreadyAligned: Int,
    val totalThemes: Int,
    val rolesConsidered: Int,
)

data class GuidelineAllocationSuggestion(
    val id: String,
    val themeId: Long?,
    val themeTitle: String?,
    val themePriority: Int,
    val roleId: Long,
    val roleName: String,
    val score: Int,
    val proposedGoal: String,
    val proposedTag: String?,
    val proposedPriority: Int,
    val existingItemId: Long?,
    val existingGoal: String?,
    val existingPriority: Int?,
    val existingTag: String?,
    val action: AllocationAction,
)

data class GuidelineAllocationDraft(
    val weekStart: Long,
    val suggestions: List<GuidelineAllocationSuggestion>,
    val summary: GuidelineAllocationResult,
    val missingThemes: Boolean,
    val missingRoles: Boolean,
)

data class GuidelineAllocationApplyItem(
    val suggestionId: String,
    val enabled: Boolean,
    val themeId: Long?,
    val roleId: Long,
    val goal: String,
    val priority: Int,
    val tag: String?,
    val existingItemId: Long?,
)
