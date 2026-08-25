package com.qarmalabs.ridesaretz.driver.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.qarmalabs.ridesaretz.driver.core.formatTzs
import com.qarmalabs.ridesaretz.driver.theme.RSColor
import com.qarmalabs.ridesaretz.driver.theme.RSShape
import com.qarmalabs.ridesaretz.driver.theme.RSSpacing
import com.qarmalabs.ridesaretz.driver.theme.RSType

/**
 * RideShareTZ Driver reusable components.
 * Screens must reuse these instead of raw Material widgets.
 */

/** Standard screen scaffold: dark background, optional top bar, padded content. */
@Composable
fun RSScaffold(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    content: @Composable (paddingBottom: androidx.compose.foundation.layout.PaddingValues) -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RSColor.Background),
    ) {
        topBar?.invoke()
        Box(Modifier.weight(1f)) {
            content(androidx.compose.foundation.layout.PaddingValues(bottom = RSSpacing.L))
        }
    }
}

/** Elevated card used for every grouped content block. */
@Composable
fun RSCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Surface(
        modifier = modifier.then(clickableModifier),
        shape = RSShape.Large,
        color = RSColor.Surface,
        border = androidx.compose.foundation.BorderStroke(RSShape.Hairline, RSColor.Outline),
    ) {
        Column(Modifier.padding(RSSpacing.L), content = content)
    }
}

/** Large primary action button with processing state — driver-sized touch target. */
@Composable
fun RSPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val alpha = if (enabled || isLoading) 1f else 0.45f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(RSShape.ControlHeight)
            .alpha(alpha)
            .background(RSColor.Primary, RSShape.Medium)
            .then(
                if (enabled && !isLoading) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .semantics { contentDescription = text },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(RSSpacing.L),
                    color = RSColor.OnPrimary,
                    strokeWidth = RSSpacing.XS + RSSpacing.XS,
                )
                Spacer(Modifier.size(RSSpacing.S))
            }
            Text(text, style = RSType.Button.copy(color = RSColor.OnPrimary))
        }
    }
}

/** Secondary action button (neutral surface). */
@Composable
fun RSSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val alpha = if (enabled || isLoading) 1f else 0.45f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(RSShape.ControlHeight)
            .alpha(alpha)
            .background(RSColor.SurfaceElevated, RSShape.Medium)
            .border(RSShape.Hairline, RSColor.Outline, RSShape.Medium)
            .then(
                if (enabled && !isLoading) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .semantics { contentDescription = text },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(RSSpacing.L),
                    color = RSColor.TextSecondary,
                    strokeWidth = RSSpacing.XS + RSSpacing.XS,
                )
                Spacer(Modifier.size(RSSpacing.S))
            }
            Text(text, style = RSType.Button.copy(color = RSColor.TextPrimary))
        }
    }
}

/** Danger action (decline / cancel / logout). */
@Composable
fun RSDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val alpha = if (enabled || isLoading) 1f else 0.45f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(RSShape.ControlHeight)
            .alpha(alpha)
            .background(RSColor.DangerDim, RSShape.Medium)
            .border(RSShape.Hairline, RSColor.Danger.copy(alpha = 0.6f), RSShape.Medium)
            .then(
                if (enabled && !isLoading) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .semantics { contentDescription = text },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(RSSpacing.L),
                    color = RSColor.Danger,
                    strokeWidth = RSSpacing.XS + RSSpacing.XS,
                )
                Spacer(Modifier.size(RSSpacing.S))
            }
            Text(text, style = RSType.Button.copy(color = RSColor.Danger))
        }
    }
}

/**
 * Status pill with a leading dot. Status is communicated by text + dot color,
 * never by color alone (accessibility).
 */
@Composable
fun RSStatusPill(
    text: String,
    statusColor: Color,
    modifier: Modifier = Modifier,
    background: Color = RSColor.StatusOfflineBg,
) {
    Row(
        modifier = modifier
            .background(background, RSShape.Pill)
            .padding(horizontal = RSSpacing.M, vertical = RSSpacing.XS + RSSpacing.XS + RSSpacing.XS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RSSpacing.S),
    ) {
        Box(
            Modifier
                .size(RSSpacing.S)
                .background(statusColor, CircleShape)
        )
        Text(text, style = RSType.Pill.copy(color = RSColor.TextPrimary))
    }
}

/** Label/value row used inside stat cards. */
@Composable
fun RSStatRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = RSColor.TextPrimary,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = RSType.Label)
        Text(value, style = RSType.Title.copy(color = valueColor))
    }
}

/** Section heading between content blocks. */
@Composable
fun RSSectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = RSType.Label,
        modifier = modifier.padding(horizontal = RSSpacing.XS, vertical = RSSpacing.S),
    )
}

/** Circular avatar showing the driver's initials. */
@Composable
fun RSDriverAvatar(
    initials: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = RSShape.AvatarSize,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(RSColor.PrimaryDim, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initials,
            style = RSType.Title.copy(color = RSColor.Primary),
        )
    }
}

/** Full-area loading state with an accessible message. */
@Composable
fun RSLoadingState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = RSColor.Primary, strokeWidth = RSShape.ProgressBarHeight)
        Spacer(Modifier.height(RSSpacing.M))
        Text(message, style = RSType.Label, textAlign = TextAlign.Center)
    }
}

/** Full-area empty state with optional retry/primary action. */
@Composable
fun RSEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(RSSpacing.XL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = RSType.Title, textAlign = TextAlign.Center)
        Spacer(Modifier.height(RSSpacing.S))
        Text(
            message,
            style = RSType.Label,
            textAlign = TextAlign.Center,
        )
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(RSSpacing.L))
            RSPrimaryButton(actionText, onAction, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Recoverable error state. Never shows raw exceptions. */
@Composable
fun RSErrorState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    retryText: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(RSSpacing.XL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(RSSpacing.XXL)
                .background(RSColor.DangerDim, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("!", style = RSType.Price.copy(color = RSColor.Danger))
        }
        Spacer(Modifier.height(RSSpacing.L))
        Text(title, style = RSType.Title, textAlign = TextAlign.Center)
        Spacer(Modifier.height(RSSpacing.S))
        Text(message, style = RSType.Label, textAlign = TextAlign.Center)
        if (retryText != null && onRetry != null) {
            Spacer(Modifier.height(RSSpacing.L))
            RSPrimaryButton(retryText, onRetry, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Price line used in request/trip/summary cards. */
@Composable
fun RSPriceRow(
    label: String,
    amount: Long,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = if (emphasized) RSType.Body else RSType.Label)
        Text(
            formatTzs(amount),
            style = if (emphasized) RSType.Price else RSType.Body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
        )
    }
}

/** Stop/location row with a colored leading marker (pickup green, drop-off amber). */
@Composable
fun RSLocationRow(
    markerColor: Color,
    markerLabel: String,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RSSpacing.M),
    ) {
        Box(
            Modifier
                .size(RSSpacing.XL)
                .background(markerColor.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(RSSpacing.S + RSSpacing.XS + RSSpacing.XS)
                    .background(markerColor, CircleShape)
            )
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = RSType.Body)
            if (subtitle != null) {
                Text(subtitle, style = RSType.Label)
            }
        }
        Text(markerLabel, style = RSType.Label)
    }
}

/** Linear trip progress indicator: "Stop 2 of 5". */
@Composable
fun RSTripProgress(
    completedStops: Int,
    totalStops: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Maendeleo ya safari", style = RSType.Label)
            Text("$completedStops / $totalStops", style = RSType.Label)
        }
        Spacer(Modifier.height(RSSpacing.S))
        Box(
            Modifier
                .fillMaxWidth()
                .height(RSShape.ProgressBarHeight)
                .background(RSColor.Divider, RSShape.Pill)
        ) {
            val fraction = if (totalStops == 0) 0f else completedStops.toFloat() / totalStops
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(RSShape.ProgressBarHeight)
                    .background(RSColor.Primary, RSShape.Pill)
            )
        }
    }
}

/** Modal confirmation dialog for destructive / high-stakes actions. */
@Composable
fun RSConfirmationDialog(
    title: String,
    body: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(RSColor.Scrim)
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(RSSpacing.L)
                .background(RSColor.Surface, RSShape.Sheet)
                .border(RSShape.Hairline, RSColor.Outline, RSShape.Sheet)
                .clickable(enabled = false) { /* swallow clicks inside */ }
                .padding(RSSpacing.XL),
        ) {
            Text(title, style = RSType.Title, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(RSSpacing.M))
            Text(body, style = RSType.Body.copy(color = RSColor.TextSecondary), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(RSSpacing.XL))
            RSPrimaryButton(confirmText, onConfirm)
            Spacer(Modifier.height(RSSpacing.M))
            RSSecondaryButton(dismissText, onDismiss)
        }
    }
}
