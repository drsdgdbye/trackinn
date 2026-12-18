package pro.drsdgdbye.trackinn.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SwipeActionRow(
    rightIcon: ImageVector,
    onRight: () -> Unit,
    onDelete: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val rightDirection by rememberUpdatedState(if (LocalLayoutDirection.current == LayoutDirection.Ltr)
        SwipeToDismissBoxValue.StartToEnd else SwipeToDismissBoxValue.EndToStart)
    val right by rememberUpdatedState(onRight)
    val delete by rememberUpdatedState(onDelete)
    val revealPx = with(LocalDensity.current) { (PageInset * 2 + 24.dp).toPx() }
    val threshold: (Float) -> Float = { it.coerceAtMost(revealPx) }
    val swipe = rememberSwipeToDismissBoxState(positionalThreshold = threshold, confirmValueChange = { target ->
        if (target == SwipeToDismissBoxValue.Settled) true else {
            if (target == rightDirection) right() else delete()
            false
        }
    })
    var width by remember { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(swipe, haptics, revealPx) {
        snapshotFlow { width > 0 && abs(swipe.requireOffset()) >= threshold(width.toFloat()) }
            .collect { if (it) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) }
    }
    val colors = MaterialTheme.colorScheme
    SwipeToDismissBox(state = swipe, modifier = Modifier.clip(MaterialTheme.shapes.medium).onSizeChanged { width = it.width },
        gesturesEnabled = enabled, backgroundContent = {
            val direction = swipe.dismissDirection
            if (direction != SwipeToDismissBoxValue.Settled) {
                val positive = direction == rightDirection
                Box(Modifier.fillMaxSize().background(if (positive) colors.success else colors.error)
                    .padding(horizontal = PageInset),
                    contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd) {
                    Icon(if (positive) rightIcon else Icons.Outlined.Delete, null,
                        tint = if (positive) colors.surface else colors.onError)
                }
            }
        }) { content() }
}
