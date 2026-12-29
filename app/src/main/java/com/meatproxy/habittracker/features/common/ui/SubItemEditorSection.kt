package com.meatproxy.habittracker.features.common.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.SubItem
import com.meatproxy.habittracker.features.common.domain.SubItemOrganizer
import java.util.UUID

/**
 * Reusable ordered & 1-level-nested sub-item editor shared between TaskEditorSheet and HabitEditorSheet.
 */
@Composable
fun SubItemEditorSection(
    title: String,
    ownerType: EntityOwnerType,
    ownerId: String,
    items: List<SubItem>,
    allowNesting: Boolean = true,
    onItemsChange: (List<SubItem>) -> Unit,
) {
    val strideColors = StrideThemeTokens.colors
    var draftText by remember { mutableStateOf("") }
    var nestingUnderId by remember { mutableStateOf<String?>(null) }

    val ordered = remember(items) { SubItemOrganizer.flattenOrdered(items) }
    val progress = remember(items) { SubItemOrganizer.progress(items) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val header = if (progress.isEmpty) title else "$title (${progress.completed}/${progress.total})"
        Text(header, style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)

        ordered.forEach { entry ->
            val sub = entry.item
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (entry.depth > 0) 24.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = sub.isCompleted,
                    onCheckedChange = { checked ->
                        onItemsChange(
                            items.map { if (it.id == sub.id) it.copy(isCompleted = checked) else it },
                        )
                    },
                )
                Text(
                    text = sub.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (sub.isCompleted) strideColors.mutedText else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (allowNesting && entry.depth == 0) {
                    IconButton(
                        onClick = { nestingUnderId = if (nestingUnderId == sub.id) null else sub.id },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SubdirectoryArrowRight,
                            contentDescription = "Add nested subtask",
                            tint = if (nestingUnderId == sub.id) MaterialTheme.colorScheme.primary else strideColors.mutedText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                IconButton(
                    onClick = { onItemsChange(SubItemOrganizer.moveItem(items, sub.id, -1)) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = { onItemsChange(SubItemOrganizer.moveItem(items, sub.id, +1)) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = {
                        // Remove item and any direct children nested under it
                        onItemsChange(items.filterNot { it.id == sub.id || it.parentSubItemId == sub.id })
                        if (nestingUnderId == sub.id) nestingUnderId = null
                    },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                }
            }
        }

        val parentName = nestingUnderId?.let { pid -> items.firstOrNull { it.id == pid }?.title }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it },
                label = {
                    Text(
                        if (parentName != null) "Nested under \"$parentName\"" else "Add step",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                enabled = draftText.isNotBlank(),
                onClick = {
                    val newSub = SubItem(
                        id = UUID.randomUUID().toString(),
                        ownerType = ownerType,
                        ownerId = ownerId,
                        parentSubItemId = nestingUnderId,
                        title = draftText.trim(),
                        sortOrder = items.size,
                    )
                    onItemsChange(items + newSub)
                    draftText = ""
                },
                shape = RoundedCornerShape(12.dp),
            ) { Text("Add") }
        }
        if (parentName != null) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Tap the arrow icon again to return to top-level steps.",
                style = MaterialTheme.typography.labelSmall,
                color = strideColors.mutedText,
            )
        }
    }
}
