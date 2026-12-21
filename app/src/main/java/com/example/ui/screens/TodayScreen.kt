package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.DateHelper
import com.example.data.TaskItem
import com.example.data.UiState
import com.example.ui.components.DayPillStrip
import com.example.ui.components.EmptyDeckState
import com.example.ui.components.PriorityTaskCard
import com.example.ui.components.UserInitialAvatar
import com.example.ui.components.shareTask
import com.example.ui.components.springClickable

@Composable
fun TodayScreen(
    tasksState: UiState<List<TaskItem>>,
    selectedDateIso: String,
    showCompleted: Boolean,
    userDisplayName: String,
    userEmail: String,
    onSelectDate: (String) -> Unit,
    onNewTaskClick: () -> Unit,
    onSeeAllClick: () -> Unit,
    onProfileClick: () -> Unit,
    onTaskClick: (TaskItem) -> Unit,
    onToggleComplete: (TaskItem) -> Unit,
    onDeleteTask: (TaskItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val upcomingDays = remember { DateHelper.buildUpcomingDays(count = 10) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Top bar matching reference structure in clean Apple light style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .springClickable(pressedScale = 0.93f, onClick = onNewTaskClick)
                        .clip(RoundedCornerShape(50))
                        .testTag("create_new_task_pill"),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_new_task),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                UserInitialAvatar(
                    displayName = userDisplayName,
                    email = userEmail,
                    onClick = onProfileClick
                )
            }

            // Editorial title row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    if (userDisplayName.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.greeting_named, userDisplayName.substringBefore(" ")),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.screen_today_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                TextButton(
                    onClick = onSeeAllClick,
                    modifier = Modifier.testTag("see_all_tasks_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_see_all),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Horizontal date pill selector
            DayPillStrip(
                days = upcomingDays,
                selectedIso = selectedDateIso,
                onSelectIso = onSelectDate,
                includeAllPill = true
            )

            Spacer(modifier = Modifier.height(14.dp))

            when (tasksState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp
                        )
                    }
                }

                is UiState.Error -> {
                    EmptyDeckState(
                        icon = Icons.Outlined.Inbox,
                        title = stringResource(R.string.empty_lists_title),
                        body = tasksState.message
                    )
                }

                is UiState.Success -> {
                    val filtered = remember(tasksState.data, selectedDateIso, showCompleted) {
                        tasksState.data.filter { task ->
                            val matchesDate = selectedDateIso.isEmpty() || task.dueDate == selectedDateIso
                            val matchesDone = showCompleted || !task.completed
                            matchesDate && matchesDone
                        }
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            EmptyDeckState(
                                icon = Icons.Outlined.Inbox,
                                title = stringResource(R.string.empty_today_title),
                                body = stringResource(R.string.empty_today_body),
                                actionLabel = stringResource(R.string.action_new_task),
                                onAction = onNewTaskClick
                            )
                        }
                    } else {
                        val pendingTasks = remember(filtered) { filtered.filter { !it.completed } }
                        val completedTasks = remember(filtered) { filtered.filter { it.completed } }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 4.dp,
                                bottom = 112.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(
                                items = pendingTasks,
                                key = { _, item -> item.id }
                            ) { index, task ->
                                PriorityTaskCard(
                                    task = task,
                                    onCardClick = { onTaskClick(task) },
                                    onToggleComplete = { onToggleComplete(task) },
                                    onShareClick = { shareTask(context, task) },
                                    onDeleteSwipe = { onDeleteTask(task) },
                                    modifier = Modifier.zIndex(index.toFloat())
                                )
                            }

                            if (completedTasks.isNotEmpty()) {
                                item(key = "completed_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp, bottom = 2.dp, start = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.section_completed),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Text(
                                                text = "${completedTasks.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                itemsIndexed(
                                    items = completedTasks,
                                    key = { _, item -> "done_${item.id}" }
                                ) { _, task ->
                                    PriorityTaskCard(
                                        task = task,
                                        onCardClick = { onTaskClick(task) },
                                        onToggleComplete = { onToggleComplete(task) },
                                        onShareClick = { shareTask(context, task) },
                                        onDeleteSwipe = { onDeleteTask(task) }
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
