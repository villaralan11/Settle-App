package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.DateHelper
import com.example.data.TaskItem
import com.example.ui.components.CircularCheckButton
import com.example.ui.components.PriorityTaskCard
import com.example.ui.components.SettlePhysics
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.shareTask
import com.example.ui.components.springClickable
import com.example.ui.theme.LocalFichasPalette
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun TaskDetailScreen(
    task: TaskItem,
    siblingTasks: List<TaskItem>,
    onBack: () -> Unit,
    onEditClick: (TaskItem) -> Unit,
    onSelectSibling: (TaskItem) -> Unit,
    onToggleComplete: (TaskItem) -> Unit,
    onToggleSubtask: (TaskItem, String) -> Unit,
    onAddSubtask: (TaskItem, String) -> Unit,
    onRemoveSubtask: (TaskItem, String) -> Unit,
    onDeleteTask: (TaskItem) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = LocalFichasPalette.current
    val tokens = task.priorityEnum.surfaceTokens(palette)
    val todayLabel = stringResource(R.string.label_today)
    val tomorrowLabel = stringResource(R.string.label_tomorrow)
    val formattedDate = DateHelper.formatShortDate(task.dueDate, todayLabel, tomorrowLabel)
    val formattedTime = DateHelper.formatTime(task.dueTime)
    val isOverdue = DateHelper.isOverdue(task.dueDate, task.completed)

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 104.dp.toPx() }
    var triggeredDismissHaptic by remember { mutableStateOf(false) }

    var newStepText by remember(task.id) { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val cardColor by animateColorAsState(
        targetValue = tokens.container,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "detail_hero_color"
    )

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.dialog_delete_task_title)) },
            text = { Text(stringResource(R.string.dialog_delete_task_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteTask(task)
                    },
                    modifier = Modifier.testTag("confirm_delete_task_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = palette.accentRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    val dragScale = (1f - (dragY.value / 2400f)).coerceIn(0.92f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, dragY.value.roundToInt()) }
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Top bar with Liquid Glass buttons + drag-down handle gesture
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            val next = (dragY.value + delta * 0.8f).coerceIn(0f, 340f)
                            if (next >= dismissThresholdPx && !triggeredDismissHaptic) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                triggeredDismissHaptic = true
                            } else if (next < dismissThresholdPx * 0.85f) {
                                triggeredDismissHaptic = false
                            }
                            scope.launch { dragY.snapTo(next) }
                        },
                        onDragStopped = {
                            triggeredDismissHaptic = false
                            if (dragY.value >= dismissThresholdPx) {
                                onBack()
                            } else {
                                scope.launch { dragY.animateTo(0f, SettlePhysics.SpatialSpring) }
                            }
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBack()
                    },
                    modifier = Modifier.testTag("detail_back_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .liquidGlassSurface(shape = CircleShape, elevation = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Subtle iOS-style grabber pill hinting pull-to-dismiss
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showDeleteDialog = true
                        },
                        modifier = Modifier.testTag("detail_delete_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .liquidGlassSurface(shape = CircleShape, elevation = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = palette.accentRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .springClickable(pressedScale = 0.93f) { onEditClick(task) }
                            .clip(RoundedCornerShape(50))
                            .testTag("detail_edit_button"),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.action_edit_task),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp)
            ) {
                item(key = "hero_card") {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = cardColor,
                        border = BorderStroke(1.dp, tokens.border),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                CircularCheckButton(
                                    checked = task.completed,
                                    tint = tokens.contentInk,
                                    fillColor = tokens.contentInk,
                                    checkColor = if (palette.isDark) Color(0xFF1C1C1E) else Color.White,
                                    onClick = { onToggleComplete(task) },
                                    modifier = Modifier.testTag("detail_toggle_complete")
                                )

                                Spacer(modifier = Modifier.width(6.dp))

                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = tokens.contentInk,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 6.dp)
                                )

                                IconButton(
                                    onClick = { shareTask(context, task) },
                                    modifier = Modifier.testTag("detail_share_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(tokens.contentInk.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = stringResource(R.string.action_share),
                                            tint = tokens.contentInk,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }

                            if (task.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = task.notes,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = tokens.secondaryInk,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Metadata tray
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(tokens.tray)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = task.listName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tokens.contentInk
                                    )
                                    if (formattedDate.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CalendarToday,
                                                contentDescription = null,
                                                tint = if (isOverdue) palette.accentRed else tokens.secondaryInk,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = formattedDate,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isOverdue) palette.accentRed else tokens.secondaryInk
                                            )
                                        }
                                    }
                                    if (formattedTime.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = tokens.secondaryInk,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = formattedTime,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = tokens.secondaryInk
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(tokens.pillBackground)
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = stringResource(task.priorityEnum.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.pillInk
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                            HorizontalDivider(color = tokens.contentInk.copy(alpha = 0.08f))
                            Spacer(modifier = Modifier.height(14.dp))

                            // Google Tasks-style subtasks checklist
                            Text(
                                text = stringResource(R.string.section_subtasks),
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.secondaryInk,
                                modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
                            )

                            task.subtasks.forEach { step ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularCheckButton(
                                        checked = step.done,
                                        tint = tokens.contentInk,
                                        fillColor = tokens.contentInk,
                                        checkColor = if (palette.isDark) Color(0xFF1C1C1E) else Color.White,
                                        onClick = { onToggleSubtask(task, step.id) }
                                    )
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (step.done) tokens.secondaryInk else tokens.contentInk,
                                        textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onRemoveSubtask(task, step.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = tokens.secondaryInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newStepText,
                                    onValueChange = { if (it.length <= 140) newStepText = it },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.action_add_step),
                                            color = tokens.secondaryInk.copy(alpha = 0.75f)
                                        )
                                    },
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
                                            if (newStepText.isNotBlank()) {
                                                onAddSubtask(task, newStepText)
                                                newStepText = ""
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_add_step_input")
                                )

                                IconButton(
                                    onClick = {
                                        if (newStepText.isNotBlank()) {
                                            onAddSubtask(task, newStepText)
                                            newStepText = ""
                                        }
                                    },
                                    modifier = Modifier.testTag("detail_add_step_button")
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
                        }
                    }
                }

                // Overlapping stacked deck section echoing Screen 2 of the reference
                if (siblingTasks.isNotEmpty()) {
                    item(key = "deck_header") {
                        Text(
                            text = stringResource(R.string.section_in_deck),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp, top = 24.dp, bottom = 10.dp)
                        )
                    }

                    item(key = "stacked_siblings") {
                        val preview = siblingTasks.take(4)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = (preview.size * 18).dp)
                        ) {
                            preview.forEachIndexed { index, sibling ->
                                val isLast = index == preview.lastIndex
                                PriorityTaskCard(
                                    task = sibling,
                                    onCardClick = { onSelectSibling(sibling) },
                                    onToggleComplete = { onToggleComplete(sibling) },
                                    onShareClick = { shareTask(context, sibling) },
                                    isCompactPeek = !isLast,
                                    modifier = Modifier
                                        .offset(y = (index * 58).dp)
                                        .zIndex(index.toFloat())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
