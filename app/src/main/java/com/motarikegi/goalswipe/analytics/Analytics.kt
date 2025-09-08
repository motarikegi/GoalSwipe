package com.motarikegi.goalswipe.analytics

import android.util.Log

object Analytics {
    enum class Event(val key: String) {
        OnboardingStepView("onb_step_view"),
        OnboardingStepComplete("onb_step_complete"),
        OnboardingExit("onb_exit"),
        OnboardingFinish("onb_finish"),
        HelpOpen("help_open"),
        HelpClose("help_close"),
    }

    fun track(event: Event, params: Map<String, Any?> = emptyMap()) {
        Log.d("Analytics", "${event.key} ${params}")
        // Hook: Firebase/Segmentなどへ橋渡し
    }
}

