package com.meatproxy.habittracker.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.Category

/**
 * Compact bordered tag pill rendered inline on Habit and Task cards.
 * Width-bounded with ellipsis so long tag names never break row layouts.
 */
@Composable
fun TagPillBadge(
    tag: Category,
    modifier: Modifier = Modifier,
) {
    val accent = HabitColorPalette.fromKey(tag.colorKey)
    Surface(
        modifier = modifier.widthIn(max = 112.dp),
        shape = RoundedCornerShape(6.dp),
        color = accent.primary.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.5f)),
    ) {
        Text(
            text = tag.name,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = accent.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
        )
    }
}

/**
 * Compact "+N" overflow pill displayed when an item has more tags than fit inline.
 */
@Composable
fun TagOverflowBadge(
    remainingCount: Int,
    modifier: Modifier = Modifier,
) {
    if (remainingCount <= 0) return
    val strideColors = StrideThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = strideColors.emptyTile,
        border = BorderStroke(1.dp, strideColors.cardBorder),
    ) {
        Text(
            text = "+$remainingCount",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = strideColors.mutedText,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagPillRow(
    tags: List<Category>,
    modifier: Modifier = Modifier,
    maxVisible: Int = 3,
) {
    if (tags.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tags.take(maxVisible).forEach { tag ->
            TagPillBadge(tag = tag)
        }
        if (tags.size > maxVisible) {
            TagOverflowBadge(remainingCount = tags.size - maxVisible)
        }
    }
}
