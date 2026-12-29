package com.meatproxy.habittracker.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Reusable snap-back swipe row:
 * - Swipe Start -> End (right): Complete / Toggle
 * - Swipe End -> Start (left): Defer (tasks) or Edit (habits)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeActionRow(
    onSwipeRight: () -> Unit,
    onSwipeLeft: () -> Unit,
    rightLabel: String = "Done",
    leftLabel: String = "Defer",
    leftIcon: ImageVector = Icons.Rounded.Schedule,
    rightColor: Color = Color(0xFF10B981),
    leftColor: Color = Color(0xFFF59E0B),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onSwipeRight()
                    false // Snap back cleanly after triggering action
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeLeft()
                    false
                }
                SwipeToDismissBoxValue.Settled -> true
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bg = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> rightColor.copy(alpha = 0.22f)
                SwipeToDismissBoxValue.EndToStart -> leftColor.copy(alpha = 0.22f)
                else -> Color.Transparent
            }
            val align = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                else -> Alignment.Center
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .padding(horizontal = 16.dp),
                contentAlignment = align,
            ) {
                if (dir == SwipeToDismissBoxValue.StartToEnd) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Check, contentDescription = rightLabel, tint = rightColor)
                        Spacer(Modifier.width(6.dp))
                        Text(rightLabel, style = MaterialTheme.typography.labelMedium, color = rightColor)
                    }
                } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(leftLabel, style = MaterialTheme.typography.labelMedium, color = leftColor)
                        Spacer(Modifier.width(6.dp))
                        Icon(leftIcon, contentDescription = leftLabel, tint = leftColor)
                    }
                }
            }
        },
        content = { content() },
    )
}

val SwipeEditIcon: ImageVector = Icons.Rounded.Edit
