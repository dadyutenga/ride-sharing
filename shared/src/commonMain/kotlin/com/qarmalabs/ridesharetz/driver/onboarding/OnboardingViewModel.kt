package com.qarmalabs.ridesaretz.driver.onboarding

import com.qarmalabs.ridesaretz.driver.core.MviViewModel
import kotlinx.coroutines.delay

class OnboardingViewModel : MviViewModel<OnboardingState, OnboardingIntent, OnboardingEffect>(
    initialState = OnboardingState(),
) {

    override suspend fun handleIntent(intent: OnboardingIntent) {
        when (intent) {
            OnboardingIntent.NextPage -> setState { copy(page = (page + 1).coerceAtMost(totalPages - 1)) }
            OnboardingIntent.PreviousPage -> setState { copy(page = (page - 1).coerceAtLeast(0)) }
            OnboardingIntent.Skip -> finish()
            OnboardingIntent.Finish -> finish()
        }
    }

    private suspend fun finish() {
        if (currentState.isFinishing) return // guard double-tap
        setState { copy(isFinishing = true) }
        delay(600) // INTEGRATION POINT: real driver session bootstrap.
        emitEffect(OnboardingEffect.NavigateToDashboard)
    }
}
