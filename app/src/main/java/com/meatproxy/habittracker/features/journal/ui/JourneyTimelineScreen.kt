package com.meatproxy.habittracker.features.journal.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.Habit
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MoodOptions = listOf("Great", "Focused", "Calm", "Tired", "Tough")

@Composable
fun JourneyTimelineScreen(
    onOpenComposer: () -> Unit,
    viewModel: JournalViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strideColors = StrideThemeTokens.colors
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()) }
    var fullScreenPhoto by remember { mutableStateOf<File?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Habit filter chips
        if (state.habits.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "all") {
                    FilterChip(
                        selected = state.selectedHabitId == null,
                        onClick = { viewModel.selectHabitFilter(null) },
                        label = { Text("All Habits") },
                    )
                }
                items(state.habits, key = { it.id }) { habit ->
                    FilterChip(
                        selected = state.selectedHabitId == habit.id,
                        onClick = {
                            viewModel.selectHabitFilter(if (state.selectedHabitId == habit.id) null else habit.id)
                        },
                        label = { Text(habit.name) },
                    )
                }
            }
        }

        // Quick Write Journal Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            OutlinedButton(
                enabled = state.habits.isNotEmpty(),
                onClick = onOpenComposer,
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("New Journal Entry")
            }
        }

        if (state.feedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Your Journey Starts Here", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Journal notes, progress photos, and streak milestones (7d, 14d, 30d+) will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = strideColors.mutedText,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.feedItems, key = { it.key }) { item ->
                    when (item) {
                        is TimelineFeedItem.MilestoneCard -> {
                            val accent = HabitColorPalette.fromKey(item.event.habit.colorKey)
                            val dateStr = LocalDate.ofEpochDay(item.event.epochDay).format(dateFormatter)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = accent.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(accent.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.event.milestoneDays}-Day Streak Milestone!",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = accent.primary,
                                        )
                                        Text(
                                            text = "${item.event.habit.name} · $dateStr",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = strideColors.mutedText,
                                        )
                                    }
                                }
                            }
                        }

                        is TimelineFeedItem.EntryCard -> {
                            val accent = HabitColorPalette.fromKey(item.habit?.colorKey ?: "emerald")
                            val dateStr = item.entry.date.format(dateFormatter)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = strideColors.cardSurface,
                                border = BorderStroke(1.dp, strideColors.cardBorder),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (item.habit != null) {
                                            HabitIconBadge(
                                                iconType = item.habit.iconType,
                                                iconValue = item.habit.iconValue,
                                                accentColor = accent.primary,
                                                size = 34.dp,
                                                cornerRadius = 10.dp,
                                            )
                                            Spacer(Modifier.width(10.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.habit?.name ?: "Habit",
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                text = buildString {
                                                    append(dateStr)
                                                    item.entry.moodTag?.let { append(" · $it") }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = strideColors.mutedText,
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteEntry(item.entry) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete entry",
                                                tint = strideColors.mutedText,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }

                                    if (item.entry.noteMarkdown.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = item.entry.noteMarkdown,
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                    }

                                    if (item.entry.photos.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(item.entry.photos, key = { it.id }) { photo ->
                                                AsyncImage(
                                                    model = viewModel.thumbnailFile(photo.thumbnailFileName),
                                                    contentDescription = "Journal photo",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(84.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            fullScreenPhoto = viewModel.fullFile(photo.fileName)
                                                        },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fullScreenPhoto?.let { photoFile ->
        Dialog(onDismissRequest = { fullScreenPhoto = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black,
            ) {
                AsyncImage(
                    model = photoFile,
                    contentDescription = "Full photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { fullScreenPhoto = null },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JournalEntrySheet(
    habits: List<Habit>,
    preselectedHabitId: String?,
    epochDay: Long,
    onSave: (habitId: String, epochDay: Long, note: String, moodTag: String?, photoUris: List<Uri>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedHabitId by remember { mutableStateOf(preselectedHabitId ?: habits.firstOrNull()?.id.orEmpty()) }
    var note by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf<String?>(null) }
    var photoUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
    ) { uris ->
        if (uris.isNotEmpty()) {
            photoUris = (photoUris + uris).distinct().take(5)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Journey Journal Entry", style = MaterialTheme.typography.titleLarge)
                Button(
                    enabled = selectedHabitId.isNotBlank() && (note.isNotBlank() || photoUris.isNotEmpty()),
                    onClick = {
                        onSave(selectedHabitId, epochDay, note, selectedMood, photoUris)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Save")
                }
            }

            if (habits.size > 1 && preselectedHabitId == null) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(habits, key = { it.id }) { habit ->
                        FilterChip(
                            selected = selectedHabitId == habit.id,
                            onClick = { selectedHabitId = habit.id },
                            label = { Text(habit.name) },
                        )
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MoodOptions.forEach { mood ->
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { selectedMood = if (selectedMood == mood) null else mood },
                        label = { Text(mood) },
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Reflection / Note") },
                placeholder = { Text("How did today go? Any wins or lessons learned?") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Attach Photos (${photoUris.size}/5)")
            }

            if (photoUris.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(photoUris, key = { it.toString() }) { uri ->
                        Box(modifier = Modifier.size(76.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Selected photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .clickable { photoUris = photoUris - uri },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
