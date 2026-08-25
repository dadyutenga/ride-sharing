package com.qarmalabs.ridesaretz.driver.onboarding

import com.qarmalabs.ridesaretz.driver.core.MviEffect
import com.qarmalabs.ridesaretz.driver.core.MviIntent
import com.qarmalabs.ridesaretz.driver.core.MviState

data class OnboardingState(
    val page: Int = 0,
    val totalPages: Int = 4,
    /** True while the fake account check runs after the last page. */
    val isFinishing: Boolean = false,
) : MviState {
    val isLastPage: Boolean get() = page == totalPages - 1
}

sealed interface OnboardingIntent : MviIntent {
    data object NextPage : OnboardingIntent
    data object PreviousPage : OnboardingIntent
    data object Skip : OnboardingIntent
    data object Finish : OnboardingIntent
}

sealed interface OnboardingEffect : MviEffect {
    data object NavigateToDashboard : OnboardingEffect
}
