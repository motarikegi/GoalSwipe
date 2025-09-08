package com.motarikegi.goalswipe.data.seed

import android.content.Context
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.entity.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class InitialSeeder(private val context: Context) {

    data class OnboardingStep(val title: String, val body: String)
    var onboardingSteps: List<OnboardingStep> = emptyList(); private set

    suspend fun seed(db: AppDatabase, assetPath: String = "seed/initial_seed.json") = withContext(Dispatchers.IO) {
        val json = context.assets.open(assetPath).bufferedReader().use { it.readText() }
        val root = JSONObject(json)

        // Values
        val valueDao = db.valueDao()
        val valueIdByName = mutableMapOf<String, Long>()
        root.optJSONArray("values")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = valueDao.upsert(
                    ValueEntity(name = o.getString("name"), color = if (o.isNull("color")) null else o.getInt("color"), order = i)
                )
                valueIdByName[o.getString("name")] = id
            }
        }

        // Roles
        val roleDao = db.roleDao()
        val roleIdByName = mutableMapOf<String, Long>()
        root.optJSONArray("roles")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = roleDao.upsert(RoleEntity(name = o.getString("name"), color = null, order = i))
                roleIdByName[o.getString("name")] = id
            }
        }

        // Week start (auto)
        val weekly = root.getJSONObject("weekly_guideline")
        val weekStart = if (weekly.optString("week_start") == "auto") weekStartMillis() else weekly.getLong("week_start")
        val guidelineDao = db.weeklyGuidelineDao()
        val guidelineId = guidelineDao.upsertGuideline(WeeklyGuidelineEntity(weekStart = weekStart))
        // Themes
        weekly.optJSONArray("themes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                guidelineDao.upsertTheme(
                    WeeklyThemeEntity(
                        guidelineId = guidelineId,
                        title = o.getString("title"),
                        tagsCsv = o.optString("tags").ifBlank { null },
                        priority = o.optInt("priority", 1),
                        notes = null
                    )
                )
            }
        }

        // Goals (minimal)
        val goalDao = db.goalDao()
        val goalIdByTitle = mutableMapOf<String, Long>()
        root.optJSONArray("goals")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = goalDao.upsert(GoalEntity(title = o.getString("title")))
                goalIdByTitle[o.getString("title")] = id
            }
        }

        // Compass items
        val compassDao = db.compassDao()
        root.optJSONArray("compass_items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val roleName = o.getString("role")
                val roleId = roleIdByName[roleName] ?: continue
                compassDao.upsert(
                    CompassItemEntity(
                        weekStart = weekStart,
                        roleId = roleId,
                        goal = o.getString("goal"),
                        themeTag = o.optString("theme_tag").ifBlank { null },
                        priority = o.optInt("priority", 1),
                        status = "open",
                        valueId = null
                    )
                )
            }
        }

        // Tasks (link to goal by title)
        val taskDao = db.taskDao()
        root.optJSONArray("tasks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val gid = goalIdByTitle[o.getString("goal_title")] ?: continue
                taskDao.upsert(
                    TaskEntity(
                        goalId = gid,
                        title = o.getString("title"),
                        urgency = o.optInt("urgency", 1),
                        importance = o.optInt("importance", 1),
                        estimateMin = if (o.has("estimate_min")) o.getInt("estimate_min") else null,
                    )
                )
            }
        }

        // Onboarding steps (保持のみ: UIで利用)
        onboardingSteps = buildList {
            root.optJSONObject("onboarding")?.optJSONArray("steps")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(OnboardingStep(o.getString("title"), o.getString("body")))
                }
            }
        }
    }

    private fun weekStartMillis(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        val dow = cal.get(java.util.Calendar.DAY_OF_WEEK)
        val offset = if (dow == java.util.Calendar.SUNDAY) 6 else dow - java.util.Calendar.MONDAY
        cal.add(java.util.Calendar.DAY_OF_MONTH, -offset)
        return cal.timeInMillis
    }
}

