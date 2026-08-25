package com.qarmalabs.ridesaretz.driver.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.qarmalabs.ridesaretz.driver.components.RSPrimaryButton
import com.qarmalabs.ridesaretz.driver.components.RSSecondaryButton
import org.jetbrains.compose.ui.tooling.preview.Preview
import com.qarmalabs.ridesaretz.driver.theme.RideShareDriverTheme
import com.qarmalabs.ridesaretz.driver.theme.RSColor
import com.qarmalabs.ridesaretz.driver.theme.RSShape
import com.qarmalabs.ridesaretz.driver.theme.RSSpacing
import com.qarmalabs.ridesaretz.driver.theme.RSType

private data class OnboardingPage(
    val title: String,
    val message: String,
    val badge: String,
)

private val pages = listOf(
    OnboardingPage(
        title = "Karibu RideShareTZ",
        message = "Jukwaa la madereva wa pikipiki na bajaji Tanzania. Safarisini kwa pamoja, kwa bei nafuu.",
        badge = "🛺",
    ),
    OnboardingPage(
        title = "Pata Mapato Kila Siku",
        message = "Endesha safari zako na uweke mkononi mapato yako ya siku, wiki na mwezi kwa TZS.",
        badge = "💰",
    ),
    OnboardingPage(
        title = "Pokea Ombi la Safari",
        message = "Ukiwa mtandaoni utapokea maombi ya abiria karibu nawe papo hapo.",
        badge = "📡",
    ),
    OnboardingPage(
        title = "Abiria Wengi, Njia Moja",
        message = "RideShareTZ Pool inakusanya abiria wenye njia moja — ongeza mapato kwenye kila safari.",
        badge = "🤝",
    ),
)

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onNavigateToDashboard: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                OnboardingEffect.NavigateToDashboard -> onNavigateToDashboard()
            }
        }
    }

    OnboardingContent(
        state = state,
        onNextPage = { viewModel.dispatch(OnboardingIntent.NextPage) },
        onPreviousPage = { viewModel.dispatch(OnboardingIntent.PreviousPage) },
        onSkip = { viewModel.dispatch(OnboardingIntent.Skip) },
        onFinish = { viewModel.dispatch(OnboardingIntent.Finish) },
    )
}

@Composable
private fun OnboardingContent(
    state: OnboardingState,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    val page = pages[state.page]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RSColor.Background)
            .padding(RSSpacing.L),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(RSSpacing.XXL))

        // Progress indicator — position communicated by filled dots + label.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RSSpacing.S),
        ) {
            repeat(pages.size) { index ->
                val active = index <= state.page
                Box(
                    Modifier
                        .height(RSSpacing.S)
                        .width(RSSpacing.XL)
                        .background(
                            if (active) RSColor.Primary else RSColor.Outline,
                            RSShape.Pill,
                        )
                )
            }
        }

        AnimatedContent(
            targetState = page,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "onboarding-page",
        ) { current ->
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier
                        .height(RSSpacing.XXL * 3)
                        .fillMaxWidth(0.5f)
                        .background(RSColor.SurfaceElevated, RSShape.Large),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(current.badge, style = RSType.Price)
                }
                Spacer(Modifier.height(RSSpacing.XL))
                Text(current.title, style = RSType.Headline, textAlign = TextAlign.Center)
                Spacer(Modifier.height(RSSpacing.M))
                Text(
                    current.message,
                    style = RSType.Body.copy(color = RSColor.TextSecondary),
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (!state.isLastPage) {
            RSSecondaryButton(
                text = "Ruka",
                onClick = onSkip,
            )
            Spacer(Modifier.height(RSSpacing.M))
        }

        RSPrimaryButton(
            text = when {
                state.isFinishing -> "Inaandaa..."
                state.isLastPage -> "Anza Kutumia"
                else -> "Endelea"
            },
            onClick = {
                if (state.isLastPage) onFinish() else onNextPage()
            },
            isLoading = state.isFinishing,
        )

        if (state.page > 0 && !state.isFinishing) {
            Spacer(Modifier.height(RSSpacing.S))
            Text(
                "Nyuma",
                style = RSType.Button.copy(color = RSColor.TextSecondary),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = RSSpacing.M)
                    .clickable(onClick = onPreviousPage),
            )
        }
        Spacer(Modifier.height(RSSpacing.L))
    }
}


@Preview
@Composable
private fun OnboardingFirstPagePreview() {
    RideShareDriverTheme {
        OnboardingContent(
            state = OnboardingState(page = 0),
            onNextPage = {}, onPreviousPage = {}, onSkip = {}, onFinish = {},
        )
    }
}

@Preview
@Composable
private fun OnboardingLastPagePreview() {
    RideShareDriverTheme {
        OnboardingContent(
            state = OnboardingState(page = 3),
            onNextPage = {}, onPreviousPage = {}, onSkip = {}, onFinish = {},
        )
    }
}
