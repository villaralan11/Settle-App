package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateHelper
import com.example.data.TaskItem
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.CircularCheckButton
import com.example.ui.components.SettlePhysics
import com.example.ui.components.shareTask
import com.example.ui.components.springClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.LocalFichasPalette
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Clean iOS Modal Bottom Sheet presentation for task detail.
 * No stacked sibling cards ("En tu pila"), real thin subtask progress bar,
 * inline "+ Añadir paso" input, single share action, and clean red delete CTA.
 */
@Composable
fun TaskDetailScreen(
    task: TaskItem,
    siblingTasks: List<TaskItem> = emptyList(),
    onBack: () -> Unit,
    onEditClick: (TaskItem) -> Unit,
    onSelectSibling: (TaskItem) -> Unit = {},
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
    val dateTimeMeta = listOf(formattedDate, formattedTime).filter { it.isNotBlank() }.joinToString(" · ")

    var newStepText by remember(task.id) { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 100.dp.toPx() }
    var triggeredDismissHaptic by remember { mutableStateOf(false) }

    val progressTarget = if (task.subtasks.isEmpty()) 0f
    else task.completedSubtasksCount.toFloat() / task.subtasks.size.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "subtask_progress"
    )
    val animatedAccent by animateColorAsState(
        targetValue = tokens.accent,
        animationSpec = tween(220),
        label = "detail_accent"
    )

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.dialog_delete_task_title)) },
            text = { Text(stringResource(R.string.dialog_delete_task_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteTask(task)
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = palette.accentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (palette.isDark) 0.56f else 0.36f))
            .clickable(onClick = onBack),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, palette.hairline),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .offset { IntOffset(0, dragY.value.roundToInt()) }
                .graphicsLayer {
                    val f = (dragY.value / (dismissThresholdPx * 3f)).coerceIn(0f, 0.08f)
                    scaleX = 1f - f * 0.45f
                    scaleY = 1f - f * 0.45f
                }
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                // Draggable grabber & sheet header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { delta ->
                                scope.launch {
                                    val next = (dragY.value + delta).coerceAtLeast(0f)
                                    dragY.snapTo(next)
                                    val crossed = next >= dismissThresholdPx
                                    if (crossed && !triggeredDismissHaptic) {
                                        triggeredDismissHaptic = true
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else if (!crossed && triggeredDismissHaptic) {
                                        triggeredDismissHaptic = false
                                    }
                                }
                            },
                            onDragStopped = {
                                val shouldDismiss = dragY.value >= dismissThresholdPx
                                triggeredDismissHaptic = false
                                if (shouldDismiss) {
                                    onBack()
                                } else {
                                    scope.launch { dragY.animateTo(0f, SettlePhysics.TactileBounce) }
                                }
                            }
                        )
                        .padding(top = 10.dp, start = 12.dp, end = 12.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(palette.tertiaryInk.copy(alpha = 0.55f))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .springClickable(pressedScale = 0.88f, onClick = onBack)
                                .testTag("detail_back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceElevated)
                                    .border(1.dp, palette.hairline, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.surfaceElevated)
                                    .border(1.dp, palette.hairline, RoundedCornerShape(50))
                                    .springClickable(pressedScale = 0.92f) { onEditClick(task) }
                                    .padding(horizontal = 16.dp)
                                    .testTag("detail_edit_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.action_edit_task),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .springClickable(pressedScale = 0.88f) { shareTask(context, task) }
                                    .testTag("detail_share_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.surfaceElevated)
                                        .border(1.dp, palette.hairline, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.IosShare,
                                        contentDescription = stringResource(R.string.action_share),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Scrollable body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    // Title + ring
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularCheckButton(
                            checked = task.completed,
                            ringColor = if (task.completed) palette.accentGray else tokens.accent,
                            onClick = { onToggleComplete(task) },
                            visualSize = 26.dp,
                            modifier = Modifier
                                .offset(x = (-10).dp)
                                .testTag("detail_task_check")
                        )
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .offset(x = (-6).dp)
                        )
                    }

                    if (task.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = task.notes,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Discrete metadata chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (task.listName.isNotBlank()) {
                            MetaChip(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = task.listName
                            )
                        }
                        if (dateTimeMeta.isNotBlank()) {
                            MetaChip(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarToday,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                label = dateTimeMeta
                            )
                        }
                        MetaChip(
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(tokens.accent)
                                )
                            },
                            label = stringResource(task.priorityEnum.labelRes)
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                    HorizontalDivider(color = palette.separator.copy(alpha = 0.65f), thickness = 0.5.dp)
                    Spacer(modifier = Modifier.height(18.dp))

                    // Pasos header + progress counter + thin animated progress bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.section_subtasks),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (task.subtasks.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AnimatedCounterText(
                                    count = task.completedSubtasksCount,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "/${task.subtasks.size}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(animatedAccent)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    task.subtasks.forEachIndexed { index, step ->
                        val stepTextColor by animateColorAsState(
                            targetValue = if (step.done) palette.tertiaryInk else MaterialTheme.colorScheme.onSurface,
                            animationSpec = tween(180),
                            label = "detail_step_color_${step.id}"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(index = index, key = "detail_step_${step.id}", offsetYDp = 8.dp)
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularCheckButton(
                                checked = step.done,
                                ringColor = if (step.done) palette.accentGray else palette.tertiaryInk,
                                onClick = { onToggleSubtask(task, step.id) },
                                visualSize = 20.dp,
                                modifier = Modifier
                                    .offset(x = (-10).dp)
                                    .testTag("detail_subtask_check_${step.id}")
                            )
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = stepTextColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .offset(x = (-6).dp)
                            )
                            IconButton(onClick = { onRemoveSubtask(task, step.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = palette.tertiaryInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (index < task.subtasks.lastIndex) {
                            HorizontalDivider(
                                color = palette.separator.copy(alpha = 0.45f),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 34.dp)
                            )
                        }
                    }

                    // Clean inline "+ Añadir paso"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = palette.tertiaryInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        BasicTextField(
                            value = newStepText,
                            onValueChange = { if (it.length <= 140) newStepText = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (newStepText.isNotBlank()) {
                                        onAddSubtask(task, newStepText.trim())
                                        newStepText = ""
                                    }
                                }
                            ),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (newStepText.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.action_add_step),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = palette.tertiaryInk
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_add_step_input")
                        )
                        AnimatedVisibility(
                            visible = newStepText.isNotBlank(),
                            enter = scaleIn(initialScale = 0.7f) + fadeIn(tween(140)),
                            exit = scaleOut(targetScale = 0.7f) + fadeOut(tween(100))
                        ) {
                            TextButton(
                                onClick = {
                                    onAddSubtask(task, newStepText.trim())
                                    newStepText = ""
                                },
                                modifier = Modifier.testTag("detail_add_step_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_save),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Clean centered destructive text button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_delete_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_delete_task),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.accentRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaChip(
    icon: @Composable () -> Unit,
    label: String
) {
    val palette = LocalFichasPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceElevated)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
