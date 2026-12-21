package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DateHelper
import com.example.data.DayChip
import com.example.data.TaskItem
import com.example.ui.FichasTab
import com.example.ui.theme.LocalFichasPalette
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

fun shareTask(context: Context, task: TaskItem) {
    val todayLabel = context.getString(R.string.label_today)
    val tomorrowLabel = context.getString(R.string.label_tomorrow)
    val builder = StringBuilder().apply {
        append(task.title)
        if (task.notes.isNotBlank()) {
            append("\n").append(task.notes)
        }
        val dateText = DateHelper.formatShortDate(task.dueDate, todayLabel, tomorrowLabel)
        if (dateText.isNotBlank() || task.dueTime.isNotBlank()) {
            append("\n")
            if (dateText.isNotBlank()) append(dateText)
            if (dateText.isNotBlank() && task.dueTime.isNotBlank()) append(" · ")
            if (task.dueTime.isNotBlank()) append(DateHelper.formatTime(task.dueTime))
        }
        if (task.subtasks.isNotEmpty()) {
            append("\n")
            task.subtasks.forEach { step ->
                append(if (step.done) "\n✓ " else "\n○ ").append(step.title)
            }
        }
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, builder.toString())
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.action_share)))
}

@Composable
fun PriorityTaskCard(
    task: TaskItem,
    onCardClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompactPeek: Boolean = false,
    onDeleteSwipe: (() -> Unit)? = null
) {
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
    val offsetX = remember(task.id) { Animatable(0f) }
    val swipeThresholdPx = with(density) { 88.dp.toPx() }
    val maxSwipePx = with(density) { 128.dp.toPx() }
    var triggeredHaptic by remember(task.id) { mutableStateOf(false) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.972f else 1f,
        animationSpec = SettlePhysics.TactileBounce,
        label = "card_press_scale"
    )

    val cardAlpha = if (task.completed) 0.62f else 1f
    val cardShape = RoundedCornerShape(30.dp)
    val specularRim = Brush.linearGradient(
        colors = if (palette.isDark) {
            listOf(Color.White.copy(alpha = 0.22f), tokens.border.copy(alpha = 0.55f), tokens.border)
        } else {
            listOf(Color.White.copy(alpha = 0.85f), tokens.border.copy(alpha = 0.65f), tokens.border)
        }
    )

    val enableSwipe = !isCompactPeek && onDeleteSwipe != null
    val dragProgress = (abs(offsetX.value) / swipeThresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
    ) {
        // Tactile reveal actions behind card when swiping horizontally
        if (enableSwipe && abs(offsetX.value) > 4f) {
            val isSwipingRight = offsetX.value > 0f
            val revealColor = if (isSwipingRight) palette.accentGreen.copy(alpha = 0.20f + 0.14f * dragProgress)
            else palette.accentRed.copy(alpha = 0.20f + 0.14f * dragProgress)
            val iconScale = 0.82f + 0.28f * dragProgress

            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(cardShape)
                    .background(revealColor)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isSwipingRight) Arrangement.Start else Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                        .clip(CircleShape)
                        .background(if (isSwipingRight) palette.accentGreen else palette.accentRed),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSwipingRight) Icons.Rounded.Check else Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .alpha(cardAlpha)
                .shadow(
                    elevation = if (isCompactPeek) 2.dp else 6.dp,
                    shape = cardShape,
                    ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.32f else 0.07f),
                    spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.32f else 0.07f)
                )
                .clip(cardShape)
                .then(
                    if (enableSwipe) {
                        Modifier.draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { delta ->
                                val next = (offsetX.value + delta * 0.85f)
                                    .coerceIn(-maxSwipePx, maxSwipePx)
                                if (abs(next) >= swipeThresholdPx && !triggeredHaptic) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    triggeredHaptic = true
                                } else if (abs(next) < swipeThresholdPx * 0.85f) {
                                    triggeredHaptic = false
                                }
                                scope.launch { offsetX.snapTo(next) }
                            },
                            onDragStopped = {
                                val finalX = offsetX.value
                                triggeredHaptic = false
                                if (finalX >= swipeThresholdPx) {
                                    onToggleComplete()
                                    scope.launch {
                                        offsetX.animateTo(0f, SettlePhysics.SpatialSpring)
                                    }
                                } else if (finalX <= -swipeThresholdPx && onDeleteSwipe != null) {
                                    scope.launch {
                                        offsetX.animateTo(-maxSwipePx * 1.4f, SettlePhysics.SpatialSpring)
                                        onDeleteSwipe()
                                    }
                                } else {
                                    scope.launch {
                                        offsetX.animateTo(0f, SettlePhysics.SpatialSpring)
                                    }
                                }
                            }
                        )
                    } else Modifier
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCardClick()
                    }
                )
                .testTag("task_card_${task.id}"),
            shape = cardShape,
            color = tokens.container,
            border = BorderStroke(1.dp, specularRim)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.06f else 0.30f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = if (isCompactPeek) 14.dp else 18.dp)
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
                        onClick = onToggleComplete,
                        modifier = Modifier
                            .padding(top = 0.dp)
                            .testTag("toggle_task_${task.id}")
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Column(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 19.sp,
                                lineHeight = 24.sp
                            ),
                            color = tokens.contentInk,
                            maxLines = if (isCompactPeek) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                        )
                        if (!isCompactPeek && task.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = task.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.secondaryInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShareClick()
                        },
                        modifier = Modifier.testTag("share_task_${task.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(tokens.contentInk.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.action_share),
                                tint = tokens.contentInk,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (!isCompactPeek) {
                    if (formattedDate.isNotBlank() || formattedTime.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.padding(start = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (formattedDate.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        tint = if (isOverdue) palette.accentRed else tokens.secondaryInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = formattedDate,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isOverdue) palette.accentRed else tokens.secondaryInk
                                    )
                                }
                            }
                            if (formattedTime.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = tokens.secondaryInk,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tokens.secondaryInk
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Concentric inner translucent pill tray (R_inner = 30 - 14 = 16dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.tray)
                            .border(
                                width = 0.75.dp,
                                color = Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.65f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = task.listName,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.secondaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (task.subtasks.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = tokens.secondaryInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${task.completedSubtasksCount}/${task.subtasks.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.secondaryInk
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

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
                }
            }
        }
    }
}

@Composable
fun CircularCheckButton(
    checked: Boolean,
    tint: Color,
    fillColor: Color,
    checkColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val description = stringResource(
        if (checked) R.string.cd_toggle_incomplete else R.string.cd_toggle_complete
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "check_pop"
    )
    IconButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier.semantics { contentDescription = description }
    ) {
        val bg by animateColorAsState(
            targetValue = if (checked) fillColor else Color.Transparent,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "check_bg"
        )
        Box(
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = checkScale
                    scaleY = checkScale
                }
                .clip(CircleShape)
                .background(bg)
                .border(
                    width = 1.8.dp,
                    color = if (checked) fillColor else tint.copy(alpha = 0.55f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = checkColor,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun DayPillStrip(
    days: List<DayChip>,
    selectedIso: String,
    onSelectIso: (String) -> Unit,
    includeAllPill: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onAccentColor: Color = MaterialTheme.colorScheme.onPrimary,
    unselectedBg: Color = MaterialTheme.colorScheme.surface,
    unselectedText: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (includeAllPill) {
            item(key = "all_dates") {
                val selected = selectedIso.isEmpty()
                val bg by animateColorAsState(
                    targetValue = if (selected) accentColor else unselectedBg,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "all_pill_bg"
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .springClickable(pressedScale = 0.94f) { onSelectIso("") }
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .border(
                            width = if (selected) 0.dp else 1.dp,
                            color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 16.dp)
                        .testTag("date_pill_all"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.label_all_dates),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) onAccentColor else unselectedText
                    )
                }
            }
        }

        items(days, key = { it.isoDate }) { day ->
            val selected = selectedIso == day.isoDate
            val bg by animateColorAsState(
                targetValue = if (selected) accentColor else unselectedBg,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "day_pill_bg"
            )
            val widthPadding by animateDpAsState(
                targetValue = if (selected) 16.dp else 14.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "day_pill_pad"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .springClickable(pressedScale = 0.94f) { onSelectIso(day.isoDate) }
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .border(
                        width = if (selected) 0.dp else 1.dp,
                        color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = widthPadding)
                    .testTag("date_pill_${day.isoDate}"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (day.isToday) stringResource(R.string.label_today) else day.dayShort,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected || day.isToday) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) onAccentColor else unselectedText,
                        maxLines = 1
                    )
                    Text(
                        text = day.dayNumber,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) onAccentColor else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private data class DockItem(
    val tab: FichasTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun FloatingPillBottomBar(
    selectedTab: FichasTab,
    onSelectTab: (FichasTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            DockItem(FichasTab.TODAY, R.string.nav_today, Icons.Rounded.Home, Icons.Outlined.Home, "nav_today"),
            DockItem(FichasTab.LISTS, R.string.nav_lists, Icons.Rounded.Checklist, Icons.Outlined.Checklist, "nav_lists"),
            DockItem(FichasTab.SUMMARY, R.string.nav_summary, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_summary"),
            DockItem(FichasTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        // True Liquid Glass floating capsule dock with specular rim
        Row(
            modifier = Modifier
                .liquidGlassSurface(shape = RoundedCornerShape(34.dp), elevation = 14.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = selectedTab == item.tab
                val bg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "dock_bg"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "dock_tint"
                )
                val hPad by animateDpAsState(
                    targetValue = if (selected) 18.dp else 13.dp,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "dock_pad"
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .springClickable(pressedScale = 0.92f) { onSelectTab(item.tab) }
                        .clip(CircleShape)
                        .background(bg)
                        .padding(horizontal = hPad)
                        .testTag(item.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = stringResource(item.labelRes),
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        if (selected) {
                            Text(
                                text = stringResource(item.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = iconTint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserInitialAvatar(
    displayName: String,
    email: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val initial = remember(displayName, email) {
        val source = displayName.ifBlank { email }.trim()
        source.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    }
    IconButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier.testTag("profile_avatar_button")
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .liquidGlassSurface(shape = CircleShape, elevation = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun EmptyDeckState(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .liquidGlassSurface(shape = RoundedCornerShape(22.dp), elevation = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .springClickable(pressedScale = 0.94f, onClick = onAction)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 24.dp, vertical = 14.dp)
                    .testTag("empty_state_action_button")
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}
