package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateHelper
import com.example.data.TaskItem
import com.example.data.UiState
import com.example.ui.components.CompletedTaskRow
import com.example.ui.components.DayPillStrip
import com.example.ui.components.EmptyDeckState
import com.example.ui.components.PriorityTaskCard
import com.example.ui.components.RotatingChevron
import com.example.ui.components.UserInitialAvatar
import com.example.ui.components.glassSheenOnEnter
import com.example.ui.components.liquidGlass
import com.example.ui.components.shareTask
import com.example.ui.components.springClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.LocalFichasPalette
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

@Composable
fun TodayScreen(
    tasksState: UiState<List<TaskItem>>,
    selectedDateIso: String,
    showCompleted: Boolean,
    userDisplayName: String,
    userEmail: String,
    onSelectDate: (String) -> Unit,
    onNewTaskClick: () -> Unit,
    onNewTaskForDate: (String) -> Unit = { onNewTaskClick() },
    onSeeAllClick: () -> Unit,
    onProfileClick: () -> Unit,
    onTaskClick: (TaskItem) -> Unit,
    onToggleComplete: (TaskItem) -> Unit,
    onDeleteTask: (TaskItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalFichasPalette.current
    val upcomingDays = remember { DateHelper.buildUpcomingDays(count = 7) }
    var completedExpanded by remember { mutableStateOf(true) }
    var showCalendarSheet by remember { mutableStateOf(false) }

    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val dotsByDate: Map<String, Color> = remember(allTasks, palette) {
        allTasks
            .filter { !it.completed && it.dueDate.isNotBlank() }
            .groupBy { it.dueDate }
            .mapValues { (_, list) ->
                val highest = list.minBy { it.priorityEnum.sortRank }.priorityEnum
                highest.surfaceTokens(palette).accent
            }
    }

    val firstName = remember(userDisplayName) {
        userDisplayName.trim().substringBefore(" ").ifBlank { "" }
    }

    val backgroundColor by rememberUpdatedState(MaterialTheme.colorScheme.background)
    val contentBackdrop = rememberLayerBackdrop {
        drawRect(backgroundColor)
        drawContent()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .layerBackdrop(contentBackdrop)
        ) {
            // Minimalist Apple Header: greeting eyebrow + large bold title + avatar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(index = 0, key = "today_header", offsetYDp = 12.dp)
                    .padding(start = 20.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (firstName.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.greeting_named, firstName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = stringResource(R.string.screen_today_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                UserInitialAvatar(
                    displayName = userDisplayName,
                    email = userEmail,
                    onClick = onProfileClick
                )
            }

            // Clean horizontal week strip with discrete priority dots
            DayPillStrip(
                days = upcomingDays,
                selectedDateIso = selectedDateIso,
                dotsByDate = dotsByDate,
                onSelectDate = onSelectDate,
                onCalendarClick = { showCalendarSheet = true },
                modifier = Modifier.staggeredEntrance(index = 1, key = "today_strip", offsetYDp = 12.dp)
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
                            color = MaterialTheme.colorScheme.onBackground,
                            strokeWidth = 2.dp
                        )
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        ) {
                            Text(
                                text = tasksState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.accentRed
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onSeeAllClick) {
                                Text(stringResource(R.string.action_retry))
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    val filtered = remember(tasksState.data, selectedDateIso, showCompleted) {
                        tasksState.data.filter { task ->
                            val matchesDate = selectedDateIso.isEmpty() || task.dueDate == selectedDateIso
                            val matchesDone = showCompleted || !task.completed
                            matchesDate && matchesDone
                        }
                    }
                    val pending = remember(filtered) { filtered.filter { !it.completed } }
                    val completed = remember(filtered) { filtered.filter { it.completed } }

                    AnimatedContent(
                        targetState = selectedDateIso to (pending.isEmpty() && completed.isEmpty()),
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                            ) { it / 18 }) togetherWith fadeOut(tween(150))
                        },
                        modifier = Modifier.weight(1f),
                        label = "today_date_switch"
                    ) { (_, isEmpty) ->
                        if (isEmpty) {
                            EmptyDeckState(
                                icon = Icons.Outlined.Inbox,
                                title = stringResource(R.string.empty_today_title),
                                body = stringResource(R.string.empty_today_body),
                                actionLabel = stringResource(R.string.action_new_task),
                                onActionClick = onNewTaskClick,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 18.dp,
                                    end = 18.dp,
                                    top = 4.dp,
                                    bottom = 168.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(pending, key = { _, it -> it.id }) { idx, task ->
                                    PriorityTaskCard(
                                        task = task,
                                        onCardClick = { onTaskClick(task) },
                                        onToggleComplete = { onToggleComplete(task) },
                                        onShareClick = { shareTask(context, task) },
                                        onDeleteSwipe = { onDeleteTask(task) },
                                        modifier = Modifier
                                            .animateItem(
                                                placementSpec = spring(
                                                    dampingRatio = 0.80f,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                            .staggeredEntrance(
                                                index = idx + 2,
                                                key = "${selectedDateIso}_${task.id}",
                                                offsetYDp = 16.dp
                                            )
                                    )
                                }

                                if (showCompleted && completed.isNotEmpty()) {
                                    item(key = "completed_header") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .padding(top = 10.dp)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { completedExpanded = !completedExpanded }
                                                .padding(horizontal = 4.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            RotatingChevron(
                                                expanded = completedExpanded,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                size = 18.dp
                                            )
                                            Text(
                                                text = "${stringResource(R.string.section_completed)} (${completed.size})",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    item(key = "completed_list") {
                                        AnimatedVisibility(
                                            visible = completedExpanded,
                                            enter = expandVertically(
                                                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                                            ) + fadeIn(tween(180)),
                                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                                            modifier = Modifier.animateItem()
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                completed.forEachIndexed { idx, task ->
                                                    CompletedTaskRow(
                                                        task = task,
                                                        onClick = { onTaskClick(task) },
                                                        onToggleComplete = { onToggleComplete(task) },
                                                        modifier = Modifier.staggeredEntrance(
                                                            index = idx,
                                                            key = "done_${task.id}",
                                                            offsetYDp = 8.dp
                                                        )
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

        // Thumb-zone circular glass FAB above the Liquid Glass tab bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 22.dp, bottom = 92.dp)
                .staggeredEntrance(index = 4, key = "today_fab", initialScale = 0.72f, offsetYDp = 24.dp)
                .size(56.dp)
                .liquidGlass(backdrop = contentBackdrop, shape = CircleShape, elevation = 14.dp)
                .glassSheenOnEnter(key = "fab_sheen", delayMs = 300L)
                .springClickable(pressedScale = 0.88f, onClick = onNewTaskClick)
                .testTag("create_new_task_pill"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_new_task),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (showCalendarSheet) {
        CalendarSheet(
            tasks = allTasks,
            initialSelectedDateIso = selectedDateIso,
            dotsByDate = dotsByDate,
            onDismiss = { showCalendarSheet = false },
            onTaskClick = onTaskClick,
            onToggleComplete = onToggleComplete,
            onNewTaskForDate = onNewTaskForDate
        )
    }
}
