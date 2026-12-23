package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.DateHelper
import com.example.data.SubtaskItem
import com.example.data.TaskItem
import com.example.data.TaskList
import com.example.data.TaskPriority
import com.example.data.TaskRepeat
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.SettlePhysics
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.springClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.LocalFichasPalette
import java.util.Locale

/**
 * Settle Figma Task Editor Modal Bottom Sheet:
 * - Official kit top bar: Liquid Glass circular X on left, centered title, solid #0088FF check on right.
 * - Inset grouped cards for Title/Notes and Fecha / Hora / Repetir / Lista with solid rounded-square icon badges.
 * - Full-width pill segmented control for Prioridad in logical order: Normal -> Baja -> Media -> Alta.
 * - Inset grouped Subtareas card with blue completed checkmarks, drag-to-reorder handle, and X delete button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    existingTask: TaskItem?,
    defaultPriority: TaskPriority,
    availableLists: List<TaskList>,
    isSaving: Boolean,
    initialDueDate: String = DateHelper.todayIso(),
    initialRepeat: TaskRepeat = TaskRepeat.NONE,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        priority: TaskPriority,
        listId: String,
        listName: String,
        dueDate: String,
        dueTime: String,
        subtasks: List<SubtaskItem>,
        repeat: TaskRepeat
    ) -> Unit
) {
    val palette = LocalFichasPalette.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val fallbackRowHeightPx = remember(density) { with(density) { 52.dp.toPx() } }
    var draggingSubtaskId by remember { mutableStateOf<String?>(null) }
    var dragAccumulatedY by remember { mutableFloatStateOf(0f) }
    var measuredRowHeightPx by remember { mutableFloatStateOf(0f) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingTask?.id) { mutableStateOf(existingTask?.title.orEmpty()) }
    var notes by remember(existingTask?.id) { mutableStateOf(existingTask?.notes.orEmpty()) }
    var priority by remember(existingTask?.id) {
        mutableStateOf(existingTask?.priorityEnum ?: defaultPriority)
    }
    var selectedListId by remember(existingTask?.id) {
        mutableStateOf(existingTask?.listId?.ifBlank { TaskItem.DEFAULT_LIST_ID } ?: TaskItem.DEFAULT_LIST_ID)
    }
    var dueDate by remember(existingTask?.id, initialDueDate) {
        mutableStateOf(existingTask?.dueDate ?: initialDueDate)
    }
    var dueTime by remember(existingTask?.id) { mutableStateOf(existingTask?.dueTime.orEmpty()) }
    var repeat by remember(existingTask?.id, initialRepeat) { mutableStateOf(initialRepeat) }
    var newStepDraft by remember { mutableStateOf("") }
    val subtasks = remember(existingTask?.id) {
        mutableStateListOf<SubtaskItem>().apply {
            addAll(existingTask?.subtasks.orEmpty())
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showRepeatPicker by remember { mutableStateOf(false) }
    var showListPicker by remember { mutableStateOf(false) }
    var showTitleError by remember { mutableStateOf(false) }

    val selectedListName = availableLists.firstOrNull { it.id == selectedListId }?.name
        ?: TaskItem.DEFAULT_LIST_NAME
    val actionBlue = palette.accentActionBlue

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
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            dueDate = ""
                            showDatePicker = false
                        }
                    ) { Text(stringResource(R.string.label_no_date)) }
                    TextButton(onClick = { showDatePicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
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
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            dueTime = ""
                            showTimePicker = false
                        }
                    ) { Text(stringResource(R.string.label_no_time)) }
                    TextButton(onClick = { showTimePicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            }
        )
    }

    if (showRepeatPicker) {
        AlertDialog(
            onDismissRequest = { showRepeatPicker = false },
            title = { Text(stringResource(R.string.label_repeat)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TaskRepeat.entries.forEach { option ->
                        val selected = repeat == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.surfaceElevated else Color.Transparent)
                                .clickable {
                                    repeat = option
                                    showRepeatPicker = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("editor_repeat_option_${option.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(option.labelRes),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = actionBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRepeatPicker = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showListPicker) {
        AlertDialog(
            onDismissRequest = { showListPicker = false },
            title = { Text(stringResource(R.string.label_list)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    availableLists.forEach { list ->
                        val selected = selectedListId == list.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.surfaceElevated else Color.Transparent)
                                .clickable {
                                    selectedListId = list.id
                                    showListPicker = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(actionBlue)
                            )
                            Text(
                                text = list.name,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showListPicker = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    val sheetContainerColor = if (palette.isDark) Color(0xFF141416) else Color(0xFFF2F2F7)
    val groupCardColor = if (palette.isDark) Color(0xFF1E1E20) else Color(0xFFFFFFFF)
    val todayLabel = stringResource(R.string.label_today)
    val tomorrowLabel = stringResource(R.string.label_tomorrow)
    val formattedDate = if (dueDate.isBlank()) stringResource(R.string.label_no_date)
    else DateHelper.formatShortDate(dueDate, todayLabel, tomorrowLabel)
    val formattedTime = if (dueTime.isBlank()) stringResource(R.string.label_no_time)
    else DateHelper.formatTime(dueTime)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetContainerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Official kit header: Liquid Glass circular X | centered title | solid #0088FF circular check
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .springClickable(pressedScale = 0.90f, onClick = onDismiss)
                        .testTag("editor_close_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .liquidGlassSurface(CircleShape, elevation = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(
                        if (existingTask == null) R.string.action_new_task_title else R.string.action_edit_task_title
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .springClickable(
                            pressedScale = 0.90f,
                            enableHaptics = !isSaving,
                            onClick = {
                                if (isSaving) return@springClickable
                                if (title.trim().isEmpty()) {
                                    showTitleError = true
                                } else {
                                    onSave(
                                        title.trim(),
                                        notes.trim(),
                                        priority,
                                        selectedListId,
                                        selectedListName,
                                        dueDate,
                                        dueTime,
                                        subtasks.toList(),
                                        repeat
                                    )
                                }
                            }
                        )
                        .testTag("editor_save_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(
                                elevation = if (palette.isDark) 10.dp else 6.dp,
                                shape = CircleShape,
                                ambientColor = actionBlue.copy(alpha = 0.45f),
                                spotColor = actionBlue.copy(alpha = 0.45f)
                            )
                            .clip(CircleShape)
                            .background(actionBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.action_save),
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }

            // Group 1: Clean borderless Title + Notes
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = groupCardColor,
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BasicTextField(
                        value = title,
                        onValueChange = {
                            if (it.length <= TaskItem.MAX_TITLE_LENGTH) {
                                title = it
                                if (showTitleError && it.isNotBlank()) showTitleError = false
                            }
                        },
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(actionBlue),
                        singleLine = true,
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 15.dp)
                            ) {
                                if (title.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.label_task_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = if (showTitleError) palette.accentRed else palette.tertiaryInk
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.testTag("editor_title_input")
                    )

                    HorizontalDivider(
                        color = palette.separator.copy(alpha = 0.65f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 16.dp)
                    )

                    BasicTextField(
                        value = notes,
                        onValueChange = { if (it.length <= TaskItem.MAX_NOTES_LENGTH) notes = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        cursorBrush = SolidColor(actionBlue),
                        minLines = 2,
                        maxLines = 4,
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                if (notes.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.label_task_notes),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.tertiaryInk
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.testTag("editor_notes_input")
                    )
                }
            }

            // Group 2: Fecha / Hora / Repetir / Lista with solid rounded-square Figma icon badges
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = groupCardColor,
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(index = 1, key = "ed_g2", offsetYDp = 12.dp)
            ) {
                Column {
                    EditorOptionRow(
                        icon = Icons.Outlined.CalendarToday,
                        badgeColor = palette.accentCoral,
                        label = stringResource(R.string.label_due_date),
                        value = formattedDate,
                        onClick = { showDatePicker = true },
                        tag = "editor_date_row"
                    )
                    HorizontalDivider(
                        color = palette.separator.copy(alpha = 0.65f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 56.dp)
                    )
                    EditorOptionRow(
                        icon = Icons.Outlined.AccessTime,
                        badgeColor = actionBlue,
                        label = stringResource(R.string.label_due_time),
                        value = formattedTime,
                        onClick = { showTimePicker = true },
                        tag = "editor_time_row"
                    )
                    HorizontalDivider(
                        color = palette.separator.copy(alpha = 0.65f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 56.dp)
                    )
                    EditorOptionRow(
                        icon = Icons.Rounded.Repeat,
                        badgeColor = palette.accentGreen,
                        label = stringResource(R.string.label_repeat),
                        value = stringResource(repeat.labelRes),
                        onClick = { showRepeatPicker = true },
                        tag = "editor_repeat_row"
                    )
                    HorizontalDivider(
                        color = palette.separator.copy(alpha = 0.65f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 56.dp)
                    )
                    EditorOptionRow(
                        icon = Icons.Rounded.Folder,
                        badgeColor = palette.accentPurple,
                        label = stringResource(R.string.label_list),
                        value = selectedListName,
                        valueDotColor = actionBlue,
                        onClick = { showListPicker = true },
                        tag = "editor_list_row"
                    )
                }
            }

            // Section 3: PRIORIDAD with pill segmented control in logical order (Normal -> Baja -> Media -> Alta)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.staggeredEntrance(index = 2, key = "ed_g3", offsetYDp = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_priority).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp)
                )
                IosSegmentedControl(
                    options = TaskPriority.logicalOrder,
                    selectedOption = priority,
                    onSelect = { priority = it },
                    labelProvider = { stringResource(it.labelRes) },
                    leadingDotColor = null,
                    trackShape = CircleShape,
                    thumbShape = CircleShape,
                    testTagPrefix = "editor_priority",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Section 4: SUBTAREAS
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.staggeredEntrance(index = 3, key = "ed_g4", offsetYDp = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.section_subtasks).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp)
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = groupCardColor,
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        subtasks.forEach { step ->
                            key(step.id) {
                                val isDragging = draggingSubtaskId == step.id
                                val dragScale by animateFloatAsState(
                                    targetValue = if (isDragging) 1.025f else 1f,
                                    animationSpec = SettlePhysics.CrispSpring,
                                    label = "step_drag_scale"
                                )
                                val checkBg by animateColorAsState(
                                    targetValue = if (step.done) actionBlue else Color.Transparent,
                                    animationSpec = tween(160),
                                    label = "step_check_bg"
                                )
                                val checkScale by animateFloatAsState(
                                    targetValue = if (step.done) 1.08f else 1f,
                                    animationSpec = SettlePhysics.BouncyPop,
                                    label = "step_check_scale"
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragging) 1f else 0f)
                                        .onSizeChanged { size ->
                                            if (size.height > 0) {
                                                measuredRowHeightPx = size.height.toFloat()
                                            }
                                        }
                                        .graphicsLayer {
                                            scaleX = dragScale
                                            scaleY = dragScale
                                            if (isDragging) {
                                                translationY = dragAccumulatedY
                                                shadowElevation = 12f
                                            }
                                        }
                                        .background(
                                            if (isDragging) palette.surfaceElevated else Color.Transparent
                                        )
                                        .padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable {
                                                val currentIdx = subtasks.indexOfFirst { it.id == step.id }
                                                if (currentIdx >= 0) {
                                                    subtasks[currentIdx] = subtasks[currentIdx].copy(
                                                        done = !subtasks[currentIdx].done
                                                    )
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = checkBg,
                                            border = BorderStroke(
                                                1.5.dp,
                                                if (step.done) actionBlue else palette.tertiaryInk
                                            ),
                                            modifier = Modifier
                                                .size(21.dp)
                                                .graphicsLayer {
                                                    scaleX = checkScale
                                                    scaleY = checkScale
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = step.done,
                                                    enter = scaleIn(
                                                        initialScale = 0.25f,
                                                        animationSpec = spring(
                                                            dampingRatio = 0.55f,
                                                            stiffness = Spring.StiffnessMedium
                                                        )
                                                    ) + fadeIn(tween(120)),
                                                    exit = scaleOut(targetScale = 0.2f, animationSpec = tween(100)) + fadeOut(tween(80))
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val currentIdx = subtasks.indexOfFirst { it.id == step.id }
                                            if (currentIdx >= 0) subtasks.removeAt(currentIdx)
                                        },
                                        modifier = Modifier.testTag("editor_delete_step_${step.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.cd_delete_step),
                                            tint = palette.tertiaryInk.copy(alpha = 0.7f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .pointerInput(step.id) {
                                                detectVerticalDragGestures(
                                                    onDragStart = {
                                                        draggingSubtaskId = step.id
                                                        dragAccumulatedY = 0f
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    },
                                                    onDragEnd = {
                                                        draggingSubtaskId = null
                                                        dragAccumulatedY = 0f
                                                    },
                                                    onDragCancel = {
                                                        draggingSubtaskId = null
                                                        dragAccumulatedY = 0f
                                                    },
                                                    onVerticalDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragAccumulatedY += dragAmount
                                                        val rowH = if (measuredRowHeightPx > 0f) {
                                                            measuredRowHeightPx
                                                        } else fallbackRowHeightPx
                                                        val currentIdx = subtasks.indexOfFirst { it.id == step.id }
                                                        if (currentIdx >= 0) {
                                                            if (dragAccumulatedY > rowH * 0.6f && currentIdx < subtasks.lastIndex) {
                                                                val moving = subtasks.removeAt(currentIdx)
                                                                subtasks.add(currentIdx + 1, moving)
                                                                dragAccumulatedY -= rowH
                                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            } else if (dragAccumulatedY < -rowH * 0.6f && currentIdx > 0) {
                                                                val moving = subtasks.removeAt(currentIdx)
                                                                subtasks.add(currentIdx - 1, moving)
                                                                dragAccumulatedY += rowH
                                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                        }
                                                    }
                                                )
                                            }
                                            .testTag("editor_reorder_step_${step.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragHandle,
                                            contentDescription = stringResource(R.string.cd_reorder_step),
                                            tint = if (isDragging) MaterialTheme.colorScheme.onSurface
                                            else palette.tertiaryInk.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = palette.separator.copy(alpha = 0.55f),
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 54.dp)
                                )
                            }
                        }

                        // Inline "+ Añadir subtarea"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = actionBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            BasicTextField(
                                value = newStepDraft,
                                onValueChange = { if (it.length <= 140) newStepDraft = it },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(actionBlue),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (newStepDraft.isNotBlank() && subtasks.size < TaskItem.MAX_SUBTASKS) {
                                            subtasks.add(SubtaskItem(title = newStepDraft.trim()))
                                            newStepDraft = ""
                                        }
                                    }
                                ),
                                decorationBox = { inner ->
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (newStepDraft.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.action_add_step),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = actionBlue
                                            )
                                        }
                                        inner()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_add_step_input")
                            )
                            if (newStepDraft.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        if (subtasks.size < TaskItem.MAX_SUBTASKS) {
                                            subtasks.add(SubtaskItem(title = newStepDraft.trim()))
                                            newStepDraft = ""
                                        }
                                    },
                                    modifier = Modifier.testTag("editor_add_step_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_save),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = actionBlue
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

@Composable
private fun EditorOptionRow(
    icon: ImageVector,
    badgeColor: Color,
    label: String,
    value: String,
    valueDotColor: Color? = null,
    onClick: () -> Unit,
    tag: String
) {
    val palette = LocalFichasPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (valueDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(valueDotColor)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.tertiaryInk,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
