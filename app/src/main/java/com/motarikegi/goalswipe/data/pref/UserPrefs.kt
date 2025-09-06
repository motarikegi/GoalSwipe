package com.motarikegi.goalswipe.data.pref

import android.content.Context

object UserPrefs {
    private const val PREFS_NAME = "goalswipe_prefs"
    const val KEY_HELP_DAILY_V1_SEEN = "help_daily_v1_seen"
    const val KEY_WEEK_START_SUNDAY = "week_start_sunday"
    const val KEY_DAILY_COMPASS_COLLAPSED = "daily_compass_collapsed"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isHelpDailyV1Seen(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HELP_DAILY_V1_SEEN, false)

    fun setHelpDailyV1Seen(context: Context, seen: Boolean = true) {
        prefs(context).edit().putBoolean(KEY_HELP_DAILY_V1_SEEN, seen).apply()
    }

    fun isWeekStartSunday(context: Context): Boolean =
        prefs(context).getBoolean(KEY_WEEK_START_SUNDAY, false) // default Monday

    fun setWeekStartSunday(context: Context, sunday: Boolean) {
        prefs(context).edit().putBoolean(KEY_WEEK_START_SUNDAY, sunday).apply()
    }

    fun isDailyCompassCollapsed(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DAILY_COMPASS_COLLAPSED, false)

    fun setDailyCompassCollapsed(context: Context, collapsed: Boolean) {
        prefs(context).edit().putBoolean(KEY_DAILY_COMPASS_COLLAPSED, collapsed).apply()
    }
}
