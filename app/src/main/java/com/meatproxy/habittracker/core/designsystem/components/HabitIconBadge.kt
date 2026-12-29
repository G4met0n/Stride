package com.meatproxy.habittracker.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meatproxy.habittracker.core.designsystem.icons.HabitIconRegistry
import com.meatproxy.habittracker.core.domain.model.IconType

@Composable
fun HabitIconBadge(
    iconType: IconType,
    iconValue: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 12.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(accentColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        when (iconType) {
            IconType.VECTOR -> {
                Icon(
                    imageVector = HabitIconRegistry.iconForKey(iconValue),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(size * 0.56f),
                )
            }
            IconType.EMOJI -> {
                Text(
                    text = iconValue.ifBlank { "✨" },
                    fontSize = (size.value * 0.50f).sp,
                )
            }
        }
    }
}
