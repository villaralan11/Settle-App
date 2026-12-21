package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateHelper
import com.example.data.SubtaskItem
import com.example.data.TaskItem
import com.example.data.TaskList
import com.example.data.TaskPriority
import com.example.ui.theme.LocalFichasPalette
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    existingTask: TaskItem?,
    defaultPriority: TaskPriority,
    availableLists: List<TaskList>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        priority: TaskPriority,
        listId: String,
        listName: String,
        dueDate: String,
        dueTime: String,
        subtasks: List<SubtaskItem>
    ) -> Unit
) {
    val palette = LocalFichasPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val upcomingDays = remember { DateHelper.buildUpcomingDays(count = 10) }

    var title by remember(existingTask) { mutableStateOf(existingTask?.title.orEmpty()) }
    var notes by remember(existingTask) { mutableStateOf(existingTask?.notes.orEmpty()) }
    var priority by remember(existingTask, defaultPriority) {
        mutableStateOf(existingTask?.priorityEnum ?: defaultPriority)
    }
    var selectedListId by remember(existingTask) {
        mutableStateOf(existingTask?.listId ?: TaskItem.DEFAULT_LIST_ID)
    }
    var dueDate by remember(existingTask) { mutableStateOf(existingTask?.dueDate.orEmpty()) }
    var dueTime by remember(existingTask) { mutableStateOf(existingTask?.dueTime.orEmpty()) }
    var stepDraft by remember { mutableStateOf("") }
    val subtasks = remember(existingTask) {
        mutableStateListOf<SubtaskItem>().apply {
            addAll(existingTask?.subtasks.orEmpty())
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val tokens = priority.surfaceTokens(palette)
    // Entire sheet background smoothly morphs to the selected priority color (matching Screen 3!)
    val sheetBg by animateColorAsState(
        targetValue = tokens.container,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "editor_sheet_bg"
    )

    val todayLabel = stringResource(R.string.label_today)
    val tomorrowLabel = stringResource(R.string.label_tomorrow)

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateHelper.toUtcMillis(dueDate) ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dueDate = DateHelper.fromMillisToIso(millis)
                        }
                        showDatePicker = false
                    }
                ) { Text(stringResource(R.string.action_save_changes)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val initialHour = dueTime.split(":").getOrNull(0)?.toIntOrNull() ?: 9
        val initialMinute = dueTime.split(":").getOrNull(1)?.toIntOrNull() ?: 0
        val timeState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.label_due_time)) },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        dueTime = String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
                        showTimePicker = false
                    }
                ) { Text(stringResource(R.string.action_save_changes)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = tokens.contentInk,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(
                        if (existingTask == null) R.string.action_new_task else R.string.action_edit_task
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.contentInk
                )
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("editor_close_button")) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(tokens.contentInk.copy(alpha = 0.09f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = tokens.contentInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Priority selector — morphs the sheet color live
            Text(
                text = stringResource(R.string.label_priority),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.secondaryInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskPriority.entries.forEach { option ->
                    val isSelected = priority == option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) tokens.contentInk else tokens.tray
                            )
                            .clickable { priority = option }
                            .testTag("priority_option_${option.name.lowercase(Locale.US)}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(option.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) {
                                if (palette.isDark) Color(0xFF1C1C1E) else Color.White
                            } else {
                                tokens.contentInk
                            },
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Title input
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= TaskItem.MAX_TITLE_LENGTH) title = it },
                label = { Text(stringResource(R.string.label_task_title)) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.contentInk.copy(alpha = 0.6f),
                    unfocusedBorderColor = tokens.contentInk.copy(alpha = 0.2f),
                    focusedContainerColor = tokens.tray,
                    unfocusedContainerColor = tokens.tray,
                    focusedTextColor = tokens.contentInk,
                    unfocusedTextColor = tokens.contentInk,
                    focusedLabelColor = tokens.contentInk,
                    unfocusedLabelColor = tokens.secondaryInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Notes input
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= TaskItem.MAX_NOTES_LENGTH) notes = it },
                label = { Text(stringResource(R.string.label_task_notes)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.contentInk.copy(alpha = 0.6f),
                    unfocusedBorderColor = tokens.contentInk.copy(alpha = 0.2f),
                    focusedContainerColor = tokens.tray,
                    unfocusedContainerColor = tokens.tray,
                    focusedTextColor = tokens.contentInk,
                    unfocusedTextColor = tokens.contentInk,
                    focusedLabelColor = tokens.contentInk,
                    unfocusedLabelColor = tokens.secondaryInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_notes_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Date selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.label_due_date),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.secondaryInk
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.testTag("editor_calendar_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = stringResource(R.string.cd_pick_date),
                            tint = tokens.contentInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (dueDate.isBlank()) stringResource(R.string.label_no_date)
                            else DateHelper.formatShortDate(dueDate, todayLabel, tomorrowLabel),
                            color = tokens.contentInk,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    TextButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.testTag("editor_time_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = stringResource(R.string.cd_pick_time),
                            tint = tokens.contentInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (dueTime.isBlank()) stringResource(R.string.label_no_time)
                            else DateHelper.formatTime(dueTime),
                            color = tokens.contentInk,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "no_date_pill") {
                    val selected = dueDate.isBlank()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) tokens.contentInk else tokens.tray)
                            .clickable {
                                dueDate = ""
                                dueTime = ""
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.label_no_date),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) {
                                if (palette.isDark) Color(0xFF1C1C1E) else Color.White
                            } else tokens.contentInk
                        )
                    }
                }
                items(upcomingDays, key = { it.isoDate }) { day ->
                    val selected = dueDate == day.isoDate
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) tokens.contentInk else tokens.tray)
                            .clickable { dueDate = day.isoDate }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (day.isToday) todayLabel else day.dayShort,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) {
                                    if (palette.isDark) Color(0xFF1C1C1E) else Color.White
                                } else tokens.secondaryInk
                            )
                            Text(
                                text = day.dayNumber,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    if (palette.isDark) Color(0xFF1C1C1E) else Color.White
                                } else tokens.contentInk
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // List selector chips
            Text(
                text = stringResource(R.string.label_list),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.secondaryInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableLists, key = { it.id }) { list ->
                    val selected = selectedListId == list.id
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedListId = list.id },
                        shape = RoundedCornerShape(50),
                        color = if (selected) tokens.contentInk else tokens.tray,
                        border = if (selected) null else BorderStroke(1.dp, tokens.contentInk.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = list.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    if (palette.isDark) Color(0xFF1C1C1E) else Color.White
                                } else tokens.contentInk
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Optional subtasks builder
            Text(
                text = stringResource(R.string.section_subtasks),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.secondaryInk
            )
            Spacer(modifier = Modifier.height(6.dp))
            subtasks.forEachIndexed { index, step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(tokens.contentInk.copy(alpha = 0.45f))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.contentInk,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { subtasks.removeAt(index) }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = tokens.secondaryInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = stepDraft,
                    onValueChange = { if (it.length <= 140) stepDraft = it },
                    placeholder = { Text(stringResource(R.string.action_add_step)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.contentInk.copy(alpha = 0.5f),
                        unfocusedBorderColor = tokens.contentInk.copy(alpha = 0.16f),
                        focusedContainerColor = tokens.tray,
                        unfocusedContainerColor = tokens.tray,
                        focusedTextColor = tokens.contentInk,
                        unfocusedTextColor = tokens.contentInk
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (stepDraft.isNotBlank() && subtasks.size < TaskItem.MAX_SUBTASKS) {
                                subtasks.add(SubtaskItem(title = stepDraft.trim()))
                                stepDraft = ""
                            }
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (stepDraft.isNotBlank() && subtasks.size < TaskItem.MAX_SUBTASKS) {
                            subtasks.add(SubtaskItem(title = stepDraft.trim()))
                            stepDraft = ""
                        }
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tokens.contentInk),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_add_step),
                            tint = if (palette.isDark) Color(0xFF1C1C1E) else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Primary bottom pill CTA
            Button(
                onClick = {
                    val chosenList = availableLists.firstOrNull { it.id == selectedListId }
                        ?: availableLists.first()
                    val finalSubtasks = if (stepDraft.isNotBlank() && subtasks.size < TaskItem.MAX_SUBTASKS) {
                        subtasks.toList() + SubtaskItem(title = stepDraft.trim())
                    } else {
                        subtasks.toList()
                    }
                    onSave(
                        title,
                        notes,
                        priority,
                        chosenList.id,
                        chosenList.name,
                        dueDate,
                        dueTime,
                        finalSubtasks
                    )
                },
                enabled = title.isNotBlank() && !isSaving,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.contentInk,
                    contentColor = if (palette.isDark) Color(0xFF1C1C1E) else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("editor_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = if (palette.isDark) Color(0xFF1C1C1E) else Color.White
                    )
                } else {
                    Text(
                        text = stringResource(
                            if (existingTask == null) R.string.action_create_task else R.string.action_save_changes
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
