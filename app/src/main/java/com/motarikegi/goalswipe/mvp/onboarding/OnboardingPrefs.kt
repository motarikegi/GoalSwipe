package com.motarikegi.goalswipe.mvp.onboarding

import android.content.Context

object OnboardingPrefs {
    private const val PF = "onboarding_prefs"
    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PF, Context.MODE_PRIVATE)

    fun isOnboardingDone(ctx: Context): Boolean = prefs(ctx).getBoolean("done", false)
    fun setOnboardingDone(ctx: Context, done: Boolean) = prefs(ctx).edit().putBoolean("done", done).apply()

    fun stepSeen(ctx: Context, step: String): Boolean = prefs(ctx).getBoolean("seen_$step", false)
    fun setStepSeen(ctx: Context, step: String, seen: Boolean) = prefs(ctx).edit().putBoolean("seen_$step", seen).apply()

    fun isSeedInjected(ctx: Context): Boolean = prefs(ctx).getBoolean("seed_injected", false)
    fun setSeedInjected(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean("seed_injected", v).apply()

    fun reset(ctx: Context) { prefs(ctx).edit().clear().apply() }
}

