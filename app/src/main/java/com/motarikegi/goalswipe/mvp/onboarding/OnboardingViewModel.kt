package com.motarikegi.goalswipe.mvp.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.motarikegi.goalswipe.analytics.Analytics
import com.motarikegi.goalswipe.data.AppDatabase
import com.motarikegi.goalswipe.data.seed.InitialSeeder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class OnboardingViewModel(app: Application): AndroidViewModel(app) {
    data class Ui(val step: Int = 0, val loading: Boolean = false, val helpOpen: Boolean = false)
    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui

    private val appCtx: Application
        get() = getApplication()

    init { maybeInjectSeed() }

    private fun maybeInjectSeed() {
        if (!OnboardingPrefs.isSeedInjected(appCtx)) {
            viewModelScope.launch(Dispatchers.IO) {
                val db = AppDatabase.getInstance(appCtx)
                InitialSeeder(appCtx).seed(db)
                OnboardingPrefs.setSeedInjected(appCtx, true)
            }
        }
    }

    fun next() {
        val n = (_ui.value.step + 1).coerceAtMost(3)
        _ui.value = _ui.value.copy(step = n)
        Analytics.track(Analytics.Event.OnboardingStepComplete, mapOf("step" to n - 1))
        if (n == 3) {
            OnboardingPrefs.setOnboardingDone(appCtx, true)
            Analytics.track(Analytics.Event.OnboardingFinish)
        }
    }

    fun prev() { _ui.value = _ui.value.copy(step = (_ui.value.step - 1).coerceAtLeast(0)) }
    fun openHelp() { _ui.value = _ui.value.copy(helpOpen = true); Analytics.track(Analytics.Event.HelpOpen) }
    fun closeHelp() { _ui.value = _ui.value.copy(helpOpen = false); Analytics.track(Analytics.Event.HelpClose) }

    fun resetAndShowAgain() { OnboardingPrefs.reset(appCtx); _ui.value = Ui(step = 0) }
}
