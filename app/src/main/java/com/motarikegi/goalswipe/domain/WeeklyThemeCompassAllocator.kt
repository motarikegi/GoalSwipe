package com.motarikegi.goalswipe.domain

import com.motarikegi.goalswipe.data.entity.CompassItemEntity
import com.motarikegi.goalswipe.data.entity.RoleEntity
import com.motarikegi.goalswipe.data.entity.WeeklyThemeEntity
import com.motarikegi.goalswipe.data.model.GuidelineAllocationResult
import java.util.Locale

class WeeklyThemeCompassAllocator {
    fun buildPlan(
        weekStart: Long,
        themes: List<WeeklyThemeEntity>,
        roles: List<RoleEntity>,
        existingCompass: List<CompassItemEntity>,
        now: Long,
    ): AllocationPlan {
        if (themes.isEmpty() || roles.isEmpty()) {
            return AllocationPlan(
                upsertItems = emptyList(),
                result = GuidelineAllocationResult(
                    inserted = 0,
                    updated = 0,
                    alreadyAligned = 0,
                    totalThemes = themes.size,
                    rolesConsidered = roles.size,
                ),
            )
        }

        val sortedRoles = roles.sortedWith(compareBy<RoleEntity> { it.order }.thenBy { it.id })
        val sortedThemes = themes.sortedWith(compareBy<WeeklyThemeEntity> { it.priority }.thenBy { it.id })
        val existingLoad = existingCompass.groupBy { it.roleId }.mapValues { it.value.size }
        val incrementalLoad = mutableMapOf<Long, Int>()
        val existingByRole = existingCompass.groupBy { it.roleId }.mapValues { entry ->
            entry.value.sortedWith(compareBy<CompassItemEntity> { it.priority }.thenBy { it.id }).toMutableList()
        }.toMutableMap()

        var inserted = 0
        var updated = 0
        var aligned = 0
        val upserts = mutableListOf<CompassItemEntity>()

        for (theme in sortedThemes) {
            val role = selectRoleForTheme(theme, sortedRoles, existingLoad, incrementalLoad)
            val desiredGoal = buildCompassGoal(theme, role)
            val desiredPriority = theme.priority.coerceAtLeast(MIN_PRIORITY)
            val desiredTag = chooseThemeTag(theme, role)

            val reuseList = existingByRole[role.id]
            val candidate = reuseList?.let { pickExistingCandidate(desiredGoal, desiredTag, role, it) }
            if (candidate != null) {
                val needsUpdate = candidate.goal != desiredGoal ||
                    candidate.priority != desiredPriority ||
                    candidate.themeTag != desiredTag ||
                    candidate.sourceWeeklyGoalId != null
                if (needsUpdate) {
                    upserts += candidate.copy(
                        goal = desiredGoal,
                        priority = desiredPriority,
                        themeTag = desiredTag,
                        sourceWeeklyGoalId = null,
                        updatedAt = now,
                    )
                    updated++
                } else {
                    aligned++
                }
            } else {
                upserts += CompassItemEntity(
                    weekStart = weekStart,
                    roleId = role.id,
                    goal = desiredGoal,
                    themeTag = desiredTag,
                    priority = desiredPriority,
                    status = DEFAULT_STATUS,
                    valueId = null,
                    sourceWeeklyGoalId = null,
                    updatedAt = now,
                )
                inserted++
            }

            incrementalLoad[role.id] = incrementalLoad.getOrDefault(role.id, 0) + 1
        }

        return AllocationPlan(
            upsertItems = upserts,
            result = GuidelineAllocationResult(
                inserted = inserted,
                updated = updated,
                alreadyAligned = aligned,
                totalThemes = themes.size,
                rolesConsidered = roles.size,
            ),
        )
    }

    private fun pickExistingCandidate(
        desiredGoal: String,
        desiredTag: String?,
        role: RoleEntity,
        candidates: MutableList<CompassItemEntity>,
    ): CompassItemEntity? {
        if (candidates.isEmpty()) return null
        val goalKey = normalizeGoalKey(desiredGoal)
        val matchIndex = candidates.indexOfFirst {
            normalizeGoalKey(it.goal) == goalKey || (!desiredTag.isNullOrBlank() && it.themeTag == desiredTag)
        }
        val placeholderIndex = candidates.indexOfFirst {
            it.goal.contains(PLACEHOLDER_KEYWORD) || it.goal.contains(role.name, ignoreCase = true)
        }
        val index = when {
            matchIndex >= 0 -> matchIndex
            placeholderIndex >= 0 -> placeholderIndex
            else -> 0
        }
        return candidates.removeAt(index)
    }

    private fun selectRoleForTheme(
        theme: WeeklyThemeEntity,
        roles: List<RoleEntity>,
        existingLoad: Map<Long, Int>,
        incrementalLoad: Map<Long, Int>,
    ): RoleEntity {
        val tags = (parseThemeTags(theme.tagsCsv) + parseThemeTags(theme.notes)).distinct()
        var best = roles.first()
        var bestScore = Int.MIN_VALUE
        var bestLoad = existingLoad.getOrDefault(best.id, 0) + incrementalLoad.getOrDefault(best.id, 0)

        for (role in roles) {
            val load = existingLoad.getOrDefault(role.id, 0) + incrementalLoad.getOrDefault(role.id, 0)
            var score = BASE_SCORE - load * LOAD_PENALTY - role.order * ROLE_ORDER_PENALTY
            if (tags.isEmpty()) score += NO_TAGS_BONUS
            if (tags.any { role.name.contains(it, ignoreCase = true) }) score += ROLE_NAME_MATCH_BONUS
            if (tags.any { role.category.contains(it, ignoreCase = true) }) score += ROLE_CATEGORY_MATCH_BONUS
            val icon = role.icon
            if (!icon.isNullOrBlank() && tags.any { icon.contains(it, ignoreCase = true) }) score += ROLE_ICON_MATCH_BONUS
            if (theme.title.contains(role.name, ignoreCase = true)) score += TITLE_ROLE_MATCH_BONUS
            if (!theme.notes.isNullOrBlank() && theme.notes.contains(role.name, ignoreCase = true)) score += NOTES_ROLE_MATCH_BONUS
            if (theme.priority <= HIGHEST_PRIORITY_THRESHOLD) score += HIGH_PRIORITY_BONUS

            val isBetterScore = score > bestScore
            val sameScoreLowerLoad = score == bestScore && load < bestLoad
            val sameScoreSameLoadLowerOrder = score == bestScore && load == bestLoad && role.order < best.order
            val sameScoreSameLoadSameOrderLowerId =
                score == bestScore && load == bestLoad && role.order == best.order && role.id < best.id
            if (isBetterScore || sameScoreLowerLoad || sameScoreSameLoadLowerOrder || sameScoreSameLoadSameOrderLowerId) {
                best = role
                bestScore = score
                bestLoad = load
            }
        }

        return best
    }

    private fun parseThemeTags(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(',', '/', '|', '・', '、', '　')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { it.lowercase(Locale.ROOT) }
    }

    private fun buildCompassGoal(theme: WeeklyThemeEntity, role: RoleEntity): String {
        val title = theme.title.trim()
        return if (title.contains(role.name, ignoreCase = true)) title else "${role.name}: $title"
    }

    private fun chooseThemeTag(theme: WeeklyThemeEntity, role: RoleEntity): String {
        val explicitTag = theme.tagsCsv?.trim()
        return if (!explicitTag.isNullOrEmpty()) explicitTag else role.name
    }

    private fun normalizeGoalKey(text: String): String = text.trim().lowercase(Locale.ROOT)

    data class AllocationPlan(
        val upsertItems: List<CompassItemEntity>,
        val result: GuidelineAllocationResult,
    )

    private companion object {
        const val MIN_PRIORITY = 1
        const val DEFAULT_STATUS = "open"
        const val PLACEHOLDER_KEYWORD = "配分"

        const val BASE_SCORE = 100
        const val LOAD_PENALTY = 15
        const val ROLE_ORDER_PENALTY = 2
        const val NO_TAGS_BONUS = 5
        const val ROLE_NAME_MATCH_BONUS = 60
        const val ROLE_CATEGORY_MATCH_BONUS = 25
        const val ROLE_ICON_MATCH_BONUS = 10
        const val TITLE_ROLE_MATCH_BONUS = 35
        const val NOTES_ROLE_MATCH_BONUS = 15
        const val HIGHEST_PRIORITY_THRESHOLD = 1
        const val HIGH_PRIORITY_BONUS = 3
    }
}
