package com.qarmalabs.ridesaretz.driver.earnings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.qarmalabs.ridesaretz.driver.components.RSPriceRow
import com.qarmalabs.ridesaretz.driver.components.RSScaffold
import com.qarmalabs.ridesaretz.driver.components.RSSectionHeader
import com.qarmalabs.ridesaretz.driver.core.formatTzs
import com.qarmalabs.ridesaretz.driver.model.TransactionStatus
import com.qarmalabs.ridesaretz.driver.theme.RSColor
import com.qarmalabs.ridesaretz.driver.theme.RSShape
import com.qarmalabs.ridesaretz.driver.theme.RSSpacing
import com.qarmalabs.ridesaretz.driver.theme.RSType

@Composable
fun EarningsScreen(viewModel: EarningsViewModel) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) { viewModel.load() }

    EarningsContent(state = state, onRetry = { viewModel.load() })
}

@Composable
private fun EarningsContent(state: EarningsUiState, onRetry: () -> Unit) {
    RSScaffold { _ ->
        when {
            state.isLoading -> RSLoadingState("Inapakia mapato...")

            state.errorMessage != null -> RSEmptyState(
                title = "Samahani",
                message = state.errorMessage ?: "",
                actionText = "JARIBU TENA",
                onAction = onRetry,
            )

            state.summary == null -> RSEmptyState(
                title = "Hakuna mapato bado",
                message = "Anza kupokea safari ili uanze kupata mapato.",
            )

            else -> {
                val summary = state.summary ?: return@RSScaffold
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = RSSpacing.L, vertical = RSSpacing.S),
                    verticalArrangement = Arrangement.spacedBy(RSSpacing.M),
                ) {
                    item(key = "summary") {
                        Column {
                            Spacer(Modifier.height(RSSpacing.M))
                            Text("MAPATO", style = RSType.Title)
                            Spacer(Modifier.height(RSSpacing.M))
                            RSCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Leo", style = RSType.Label)
                                Text(
                                    formatTzs(summary.todayTzs),
                                    style = RSType.Price.copy(color = RSColor.Primary),
                                )
                                Spacer(Modifier.height(RSSpacing.M))
                                Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
                                Spacer(Modifier.height(RSSpacing.M))
                                RSPriceRow(label = "Wiki hii", amount = summary.weekTzs)
                                Spacer(Modifier.height(RSSpacing.S))
                                RSPriceRow(label = "Mwezi huu", amount = summary.monthTzs)
                                Spacer(Modifier.height(RSSpacing.S))
                                RSPriceRow(label = "Ada ya jukwaa (wiki)", amount = summary.platformFeesWeekTzs)
                                Spacer(Modifier.height(RSSpacing.S))
                                RSPriceRow(label = "Halisi (wiki)", amount = summary.netWeekTzs, emphasized = true)
                            }
                            Spacer(Modifier.height(RSSpacing.M))

                            RSCard(modifier = Modifier.fillMaxWidth()) {
                                EarningsRow(label = "Safari za leo", value = "${summary.tripsToday}")
                                Spacer(Modifier.height(RSSpacing.M))
                                Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
                                Spacer(Modifier.height(RSSpacing.M))
                                EarningsRow(label = "Safari zote", value = "${summary.tripsTotal}")
                                Spacer(Modifier.height(RSSpacing.M))
                                Box(Modifier.fillMaxWidth().height(RSShape.Hairline).background(RSColor.Divider))
                                Spacer(Modifier.height(RSSpacing.M))
                                EarningsRow(label = "Wastani kwa safari", value = formatTzs(summary.averagePerTripTzs))
                            }
                            Spacer(Modifier.height(RSSpacing.M))
                            RSSectionHeader("MALIPO YALIYOPITA")
                        }
                    }

                    items(state.transactions, key = { it.id }) { txn ->
                        RSCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text("Safari #${txn.reference}", style = RSType.Body)
                                    Text(txn.timestampLabel, style = RSType.Label)
                                }
                                Text(
                                    text = if (txn.status == TransactionStatus.COMPLETED) formatTzs(txn.amountTzs) else "IMEGHAIRIWA",
                                    style = RSType.Body.copy(
                                        color = if (txn.status == TransactionStatus.COMPLETED) RSColor.Primary else RSColor.Danger,
                                    ),
                                )
                            }
                        }
                    }

                    item(key = "bottom-space") { Spacer(Modifier.height(RSSpacing.XL)) }
                }
            }
        }
    }
}

@Composable
private fun EarningsRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = RSType.Label)
        Text(value, style = RSType.Body)
    }
}


@Preview
@Composable
private fun EarningsLoadedPreview() {
    val state = EarningsUiState(
        isLoading = false,
        summary = PreviewData.earningsSummary,
        transactions = listOf(
            com.qarmalabs.ridesaretz.driver.model.EarningsTransaction("t1", "RST-10291", 8_500, "Leo \u2022 10:42", TransactionStatus.COMPLETED),
            com.qarmalabs.ridesaretz.driver.model.EarningsTransaction("t2", "RST-10288", 6_200, "Leo \u2022 09:15", TransactionStatus.COMPLETED),
            com.qarmalabs.ridesaretz.driver.model.EarningsTransaction("t3", "RST-10271", 5_800, "Jana \u2022 17:20", TransactionStatus.CANCELLED),
        ),
    )
    RideShareDriverTheme {
        EarningsContent(state = state, onRetry = {})
    }
}

@Preview
@Composable
private fun EarningsEmptyPreview() {
    RideShareDriverTheme {
        EarningsContent(state = EarningsUiState(isLoading = false, summary = null), onRetry = {})
    }
}
