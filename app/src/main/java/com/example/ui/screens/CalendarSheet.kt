package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateHelper
import com.example.data.TaskItem
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.CircularCheckButton
import com.example.ui.components.SettlePhysics
import com.example.ui.components.springClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.LocalFichasPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val CalendarSpanishLocale = Locale.forLanguageTag("es-ES")
private val CalendarWeekDays = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

private data class MonthDayCell(
    val isoDate: String,
    val dayNumber: String
)

private fun parseIsoYearMonth(isoDate: String): Pair<Int, Int> {
    val parts = isoDate.split("-")
    if (parts.size == 3) {
        val year = parts[0].toIntOrNull()
        val monthZeroBased = parts[1].toIntOrNull()?.minus(1)
        if (year != null && monthZeroBased != null && monthZeroBased in 0..11) {
            return year to monthZeroBased
        }
    }
    val now = Calendar.getInstance()
    return now.get(Calendar.YEAR) to now.get(Calendar.MONTH)
}

private fun buildMonthWeeks(year: Int, monthZeroBased: Int): List<List<MonthDayCell?>> {
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    // Calendar: SUNDAY=1, MONDAY=2, ..., SATURDAY=7 -> Monday=0..Sunday=6
    val leadingEmpty = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val cells = mutableListOf<MonthDayCell?>()
    repeat(leadingEmpty) { cells.add(null) }
    for (day in 1..daysInMonth) {
        val iso = String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)
        cells.add(MonthDayCell(isoDate = iso, dayNumber = day.toString()))
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells.chunked(7)
}

private fun formatMonthYearSpanish(year: Int, monthZeroBased: Int): String {
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val formatter = SimpleDateFormat("MMMM yyyy", CalendarSpanishLocale)
    val raw = formatter.format(cal.time)
    return raw.replaceFirstChar {
        if (it.isLowerCase()) it.titlecase(CalendarSpanishLocale) else it.toString()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarSheet(
    tasks: List<TaskItem>,
    initialSelectedDateIso: String,
    dotsByDate: Map<String, Color>,
    onDismiss: () -> Unit,
    onTaskClick: (TaskItem) -> Unit,
    onToggleComplete: (TaskItem) -> Unit,
    onNewTaskForDate: (String) -> Unit
) {
    val palette = LocalFichasPalette.current
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val todayIso = remember { DateHelper.todayIso() }
    val todayLabel = stringResource(R.string.label_today)
    val tomorrowLabel = stringResource(R.string.label_tomorrow)

    val startIso = initialSelectedDateIso.ifBlank { todayIso }
    val initialYearMonth = remember(startIso) { parseIsoYearMonth(startIso) }

    var displayedYear by remember { mutableIntStateOf(initialYearMonth.first) }
    var displayedMonth by remember { mutableIntStateOf(initialYearMonth.second) }
    var selectedDate by remember { mutableStateOf(startIso) }

    val monthTitle = remember(displayedYear, displayedMonth) {
        formatMonthYearSpanish(displayedYear, displayedMonth)
    }
    val weeks = remember(displayedYear, displayedMonth) {
        buildMonthWeeks(displayedYear, displayedMonth)
    }
    val selectedDayTasks = remember(tasks, selectedDate) {
        tasks
            .filter { it.dueDate == selectedDate }
            .sortedWith(
                compareBy<TaskItem>(
                    { it.completed },
                    { it.priorityEnum.sortRank },
                    { it.dueTime.ifBlank { "99:99" } }
                )
            )
    }

    val sheetContainerColor = if (palette.isDark) Color(0xFF141416) else Color(0xFFF2F2F7)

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Month & Year header with prev/next arrows
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (displayedMonth == 0) {
                            displayedMonth = 11
                            displayedYear -= 1
                        } else {
                            displayedMonth -= 1
                        }
                    },
                    modifier = Modifier.testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_previous_month),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                AnimatedContent(
                    targetState = (displayedYear * 12 + displayedMonth) to monthTitle,
                    transitionSpec = {
                        val forward = targetState.first >= initialState.first
                        (slideInHorizontally(tween(220)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(180)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(140)))
                    },
                    label = "calendar_month_title"
                ) { (_, label) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (displayedMonth == 11) {
                            displayedMonth = 0
                            displayedYear += 1
                        } else {
                            displayedMonth += 1
                        }
                    },
                    modifier = Modifier.testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_next_month),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Monthly calendar card (Mon - Sun)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        CalendarWeekDays.forEach { dayName ->
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    AnimatedContent(
                        targetState = (displayedYear * 12 + displayedMonth) to weeks,
                        transitionSpec = {
                            val forward = targetState.first >= initialState.first
                            (slideInHorizontally(
                                animationSpec = spring(
                                    dampingRatio = 0.85f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) { if (forward) it / 2 else -it / 2 } + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = 0.85f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) { if (forward) -it / 2 else it / 2 } + fadeOut(tween(150)))
                        },
                        label = "calendar_month_grid"
                    ) { (_, monthWeeks) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            monthWeeks.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    week.forEach { cell ->
                                        if (cell == null) {
                                            Spacer(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            )
                                        } else {
                                            val isSelected = cell.isoDate == selectedDate
                                            val isToday = cell.isoDate == todayIso
                                            val dotColor = dotsByDate[cell.isoDate]
                                            val cellBg by animateColorAsState(
                                                targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                                                else Color.Transparent,
                                                animationSpec = tween(160),
                                                label = "cal_cell_bg"
                                            )
                                            val cellScale by animateFloatAsState(
                                                targetValue = if (isSelected) 1.08f else 1f,
                                                animationSpec = SettlePhysics.BouncyPop,
                                                label = "cal_cell_scale"
                                            )
                                            val dotScale by animateFloatAsState(
                                                targetValue = if (dotColor != null) 1f else 0f,
                                                animationSpec = SettlePhysics.BouncyPop,
                                                label = "cal_dot_scale"
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        selectedDate = cell.isoDate
                                                    }
                                                    .testTag("calendar_day_${cell.isoDate}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .graphicsLayer {
                                                                scaleX = cellScale
                                                                scaleY = cellScale
                                                            }
                                                            .clip(CircleShape)
                                                            .background(cellBg)
                                                            .then(
                                                                if (isToday && !isSelected) {
                                                                    Modifier.border(
                                                                        width = 1.5.dp,
                                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                                                        shape = CircleShape
                                                                    )
                                                                } else Modifier
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = cell.dayNumber,
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontWeight = when {
                                                                    isSelected -> FontWeight.Bold
                                                                    isToday -> FontWeight.SemiBold
                                                                    else -> FontWeight.Medium
                                                                }
                                                            ),
                                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                            else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .graphicsLayer {
                                                                scaleX = dotScale
                                                                scaleY = dotScale
                                                                alpha = dotScale
                                                            }
                                                            .clip(CircleShape)
                                                            .background(dotColor ?: Color.Transparent)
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

            // Selected day header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnimatedContent(
                    targetState = DateHelper.formatShortDate(selectedDate, todayLabel, tomorrowLabel),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "cal_day_header"
                ) { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (selectedDayTasks.isNotEmpty()) {
                    AnimatedCounterText(
                        count = selectedDayTasks.size,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Tasks for selected day (pending & completed) or empty message
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = selectedDate to selectedDayTasks.isEmpty(),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "cal_day_tasks"
                ) { (_, isEmpty) ->
                    if (isEmpty) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.empty_calendar_day),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            selectedDayTasks.forEachIndexed { index, task ->
                                CalendarTaskRow(
                                    task = task,
                                    onClick = {
                                        onDismiss()
                                        onTaskClick(task)
                                    },
                                    onToggleComplete = { onToggleComplete(task) },
                                    modifier = Modifier.staggeredEntrance(
                                        index = index,
                                        key = "${selectedDate}_${task.id}",
                                        offsetYDp = 8.dp
                                    )
                                )
                                if (index < selectedDayTasks.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.separator.copy(alpha = 0.55f),
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 54.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // CTA: Nueva ficha este día
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .springClickable(pressedScale = 0.97f) {
                        onDismiss()
                        onNewTaskForDate(selectedDate)
                    }
                    .testTag("calendar_new_task_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_new_task_this_day),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarTaskRow(
    task: TaskItem,
    onClick: () -> Unit,
    onToggleComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val tokens = task.priorityEnum.surfaceTokens(palette)
    val timeLabel = DateHelper.formatTime(task.dueTime)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)
            .alpha(if (task.completed) 0.55f else 1f)
            .testTag("calendar_task_row_${task.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularCheckButton(
            checked = task.completed,
            ringColor = if (task.completed) palette.accentGray else tokens.accent,
            onClick = onToggleComplete,
            visualSize = 22.dp,
            modifier = Modifier.testTag("calendar_task_check_${task.id}")
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (task.listName.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = task.listName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        if (timeLabel.isNotBlank()) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
