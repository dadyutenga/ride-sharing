package com.qarmalabs.ridesaretz.driver.history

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.ui.tooling.preview.Preview
import com.qarmalabs.ridesaretz.driver.preview.PreviewData
import com.qarmalabs.ridesaretz.driver.theme.RideShareDriverTheme
import com.qarmalabs.ridesaretz.driver.components.RSCard
import com.qarmalabs.ridesaretz.driver.components.RSEmptyState
import com.qarmalabs.ridesaretz.driver.components.RSLoadingState
import com.qarmalabs.ridesaretz.driver.components.RSScaffold
import com.qarmalabs.ridesaretz.driver.components.RSSectionHeader
import com.qarmalabs.ridesaretz.driver.core.formatTzs
import com.qarmalabs.ridesaretz.driver.model.HistoryFilter
import com.qarmalabs.ridesaretz.driver.model.HistoryStatus
import com.qarmalabs.ridesaretz.driver.theme.RSColor
import com.qarmalabs.ridesaretz.driver.theme.RSShape
import com.qarmalabs.ridesaretz.driver.theme.RSSpacing
import com.qarmalabs.ridesaretz.driver.theme.RSType

@Composable
fun HistoryScreen(viewModel: HistoryViewModel) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) { viewModel.load() }

    HistoryContent(
        state = state,
        onSelectFilter = { viewModel.setFilter(it) },
        onRetry = { viewModel.load() },
    )
}

@Composable
private fun HistoryContent(
    state: HistoryUiState,
    onSelectFilter: (HistoryFilter) -> Unit,
    onRetry: () -> Unit,
) {
    RSScaffold { _ ->
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(RSSpacing.L))
            Text(
                "HISTORIA",
                style = RSType.Title,
                modifier = Modifier.padding(horizontal = RSSpacing.L),
            )
            Spacer(Modifier.height(RSSpacing.M))

            FilterChips(
                selected = state.filter,
                onSelect = onSelectFilter,
            )

            when {
                state.isLoading && state.items.isEmpty() ->
                    RSLoadingState("Inapakia safari...")

                state.errorMessage != null -> RSEmptyState(
                    title = "Samahani",
                    message = state.errorMessage ?: "",
                    actionText = "JARIBU TENA",
                    onAction = onRetry,
                )

                state.visibleItems.isEmpty() -> RSEmptyState(
                    title = "Hakuna safari bado",
                    message = "Safari zako zilizokamilika zitaonekana hapa.",
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = RSSpacing.L,
                        end = RSSpacing.L,
                        bottom = RSSpacing.XL,
                        top = RSSpacing.S,
                    ),
                    verticalArrangement = Arrangement.spacedBy(RSSpacing.M),
                ) {
                    items(state.visibleItems, key = { it.tripId + it.reference }) { item ->
                        HistoryCard(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChips(selected: HistoryFilter, onSelect: (HistoryFilter) -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = RSSpacing.L),
        horizontalArrangement = Arrangement.spacedBy(RSSpacing.S),
    ) {
        HistoryFilter.entries.forEach { filter ->
            val active = filter == selected
            Box(
                Modifier
                    .background(
                        if (active) RSColor.PrimaryDim else RSColor.Surface,
                        RSShape.Pill,
                    )
                    .clickable { onSelect(filter) }
                    .padding(horizontal = RSSpacing.M, vertical = RSSpacing.S),
            ) {
                Text(
                    text = when (filter) {
                        HistoryFilter.ALL -> "Zote"
                        HistoryFilter.COMPLETED -> "Zilizokamilika"
                        HistoryFilter.CANCELLED -> "Zilizoghairiwa"
                    },
                    style = RSType.Pill.copy(
                        color = if (active) RSColor.Primary else RSColor.TextSecondary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun HistoryCard(item: com.qarmalabs.ridesaretz.driver.model.HistoryItem) {
    RSCard(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("${item.dateLabel} • ${item.timeLabel}", style = RSType.Label)
            Text(
                text = if (item.isPooled) "POOL" else "MOJA",
                style = RSType.Pill.copy(color = if (item.isPooled) RSColor.Accent else RSColor.TextSecondary),
            )
        }
        Spacer(Modifier.height(RSSpacing.M))
        Text(item.pickupAddress, style = RSType.Body)
        Text("↓ ${item.dropoffAddress}", style = RSType.Body.copy(color = RSColor.TextSecondary))
        Spacer(Modifier.height(RSSpacing.M))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Ref: ${item.reference}", style = RSType.Label)
            Text(
                text = when (item.status) {
                    HistoryStatus.COMPLETED -> formatTzs(item.amountTzs)
                    HistoryStatus.CANCELLED -> "IMEGHAIRIWA"
                },
                style = RSType.Body.copy(
                    color = if (item.status == HistoryStatus.COMPLETED) RSColor.Primary else RSColor.Danger,
                ),
            )
        }
    }
}


@Preview
@Composable
private fun HistoryLoadedPreview() {
    RideShareDriverTheme {
        HistoryContent(state = PreviewData.historyState, onSelectFilter = {}, onRetry = {})
    }
}

@Preview
@Composable
private fun HistoryEmptyPreview() {
    RideShareDriverTheme {
        HistoryContent(state = HistoryUiState(isLoading = false, items = emptyList()), onSelectFilter = {}, onRetry = {})
    }
}
