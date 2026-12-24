package com.example.ui.components

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateHelper
import com.example.data.DayChip
import com.example.data.TaskItem
import com.example.ui.FichasTab
import com.example.ui.theme.LocalFichasPalette
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

fun shareTask(context: Context, task: TaskItem) {
    val lines = buildList {
        add(task.title)
        if (task.notes.isNotBlank()) add(task.notes)
        val meta = listOfNotNull(
            task.dueDate.takeIf { it.isNotBlank() },
            task.dueTime.takeIf { it.isNotBlank() }
        ).joinToString(" · ")
        if (meta.isNotBlank()) add(meta)
        if (task.subtasks.isNotEmpty()) {
            add("")
            task.subtasks.forEach { step ->
                add("${if (step.done) "[x]" else "[ ]"} ${step.title}")
            }
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, task.title)
        putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n"))
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.action_share)))
}

/**
 * Minimalist Apple HIG neutral task card with priority expressed ONLY via
 * the checkbox ring accent and a small indicator dot.
 * Supports rubber-band horizontal swipe-to-complete (right) and swipe-to-delete (left).
 */
@Composable
fun PriorityTaskCard(
    task: TaskItem,
    onCardClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onShareClick: () -> Unit = {},
    onDeleteSwipe: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val tokens = task.priorityEnum.surfaceTokens(palette)
    val formattedTime = DateHelper.formatTime(task.dueTime)
    val isOverdue = DateHelper.isOverdue(task.dueDate, task.completed)

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val swipeOffsetX = remember(task.id) { Animatable(0f) }
    val thresholdPx = with(density) { 82.dp.toPx() }
    val maxDragPx = with(density) { 126.dp.toPx() }
    var triggeredThresholdHaptic by remember(task.id) { mutableStateOf(false) }

    val cardShape = RoundedCornerShape(20.dp)
    val revealFraction = (abs(swipeOffsetX.value) / thresholdPx).coerceIn(0f, 1f)
    val isSwipingRight = swipeOffsetX.value > 0f
    val isSwipingLeft = swipeOffsetX.value < 0f && onDeleteSwipe != null

    val metaParts = buildList {
        if (task.listName.isNotBlank()) add(task.listName)
        if (formattedTime.isNotBlank()) add(formattedTime)
        if (task.subtasks.isNotEmpty()) {
            add("${task.completedSubtasksCount}/${task.subtasks.size}")
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
    ) {
        if (abs(swipeOffsetX.value) > 4f) {
            val revealColor = when {
                isSwipingRight -> palette.accentGreen.copy(alpha = 0.22f + 0.65f * revealFraction)
                isSwipingLeft -> palette.accentRed.copy(alpha = 0.22f + 0.65f * revealFraction)
                else -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(revealColor, cardShape)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (isSwipingRight) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = if (isSwipingRight) Icons.Rounded.Check else Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.5f + 0.5f * revealFraction),
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            val s = 0.78f + 0.30f * revealFraction
                            scaleX = s
                            scaleY = s
                        }
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(swipeOffsetX.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val next = swipeOffsetX.value + delta
                            val clamped = when {
                                next > 0f -> next.coerceAtMost(maxDragPx)
                                onDeleteSwipe != null -> next.coerceAtLeast(-maxDragPx)
                                else -> 0f
                            }
                            swipeOffsetX.snapTo(clamped)
                            val crossed = abs(clamped) >= thresholdPx
                            if (crossed && !triggeredThresholdHaptic) {
                                triggeredThresholdHaptic = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else if (!crossed && triggeredThresholdHaptic) {
                                triggeredThresholdHaptic = false
                            }
                        }
                    },
                    onDragStopped = {
                        val finalOffset = swipeOffsetX.value
                        triggeredThresholdHaptic = false
                        when {
                            finalOffset >= thresholdPx -> {
                                onToggleComplete()
                                scope.launch { swipeOffsetX.animateTo(0f, SettlePhysics.SpatialSpring) }
                            }
                            onDeleteSwipe != null && finalOffset <= -thresholdPx -> {
                                onDeleteSwipe()
                                scope.launch { swipeOffsetX.animateTo(0f, SettlePhysics.SpatialSpring) }
                            }
                            else -> {
                                scope.launch { swipeOffsetX.animateTo(0f, SettlePhysics.TactileBounce) }
                            }
                        }
                    }
                )
                .springClickable(pressedScale = 0.98f, onClick = onCardClick)
                .alpha(if (task.completed) 0.55f else 1f)
                .testTag("task_card_${task.id}"),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, palette.hairline),
            shadowElevation = if (palette.isDark) 0.dp else 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (compact) 14.dp else 16.dp),
                verticalAlignment = Alignment.Top
            ) {
                CircularCheckButton(
                    checked = task.completed,
                    ringColor = if (task.completed) palette.accentGray else tokens.accent,
                    onClick = onToggleComplete,
                    modifier = Modifier
                        .offset(y = (-10).dp, x = (-10).dp)
                        .testTag("task_check_${task.id}")
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 0.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (task.completed) palette.tertiaryInk else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!compact && task.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = task.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!compact) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = metaParts.joinToString("  ·  ").ifEmpty {
                                    stringResource(R.string.label_default_list)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isOverdue) palette.accentRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(tokens.accent)
                                )
                                Text(
                                    text = stringResource(task.priorityEnum.labelRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact completed row without heavy card chrome, matching iOS Reminders completed section.
 */
@Composable
fun CompletedTaskRow(
    task: TaskItem,
    onClick: () -> Unit,
    onToggleComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularCheckButton(
            checked = true,
            ringColor = palette.accentGray,
            onClick = onToggleComplete,
            visualSize = 22.dp,
            modifier = Modifier.testTag("task_check_${task.id}")
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyLarge.copy(
                textDecoration = TextDecoration.LineThrough
            ),
            color = palette.tertiaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun CircularCheckButton(
    checked: Boolean,
    ringColor: Color,
    onClick: () -> Unit,
    visualSize: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val haptics = LocalHapticFeedback.current
    var burstTrigger by remember { mutableIntStateOf(0) }
    val scale by animateFloatAsState(
        targetValue = if (checked) 1.08f else 1f,
        animationSpec = SettlePhysics.BouncyPop,
        label = "check_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (checked) ringColor else Color.Transparent,
        animationSpec = tween(180),
        label = "check_bg"
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable {
                if (!checked) {
                    burstTrigger += 1
                }
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        CompletionBurstEffect(
            burstTrigger = burstTrigger,
            accentColor = ringColor,
            size = visualSize * 2.15f
        )
        Box(
            modifier = Modifier
                .size(visualSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(bgColor)
                .border(
                    width = if (checked) 0.dp else 2.dp,
                    color = if (checked) Color.Transparent else ringColor,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = checked,
                enter = scaleIn(
                    initialScale = 0.25f,
                    animationSpec = spring(
                        dampingRatio = 0.55f,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(tween(120)),
                exit = scaleOut(targetScale = 0.2f, animationSpec = tween(120)) + fadeOut(tween(100))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.cd_toggle_incomplete),
                    tint = if (palette.isDark) Color(0xFF000000) else Color.White,
                    modifier = Modifier.size(visualSize * 0.6f)
                )
            }
        }
    }
}

/**
 * Clean Apple-style horizontal week selector with discrete priority dots beneath days that have tasks.
 */
@Composable
fun DayPillStrip(
    days: List<DayChip>,
    selectedDateIso: String,
    dotsByDate: Map<String, Color>,
    onSelectDate: (String) -> Unit,
    onCalendarClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val haptics = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(0.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            items(days, key = { it.isoDate }) { day ->
                val selected = selectedDateIso == day.isoDate
                val dotColor = dotsByDate[day.isoDate]

                val circleBg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = tween(180),
                    label = "day_circle_bg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                    animationSpec = tween(180),
                    label = "day_text"
                )
                val dayNameColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "day_name"
                )

                val pillScale by animateFloatAsState(
                    targetValue = if (selected) 1.05f else 1f,
                    animationSpec = SettlePhysics.BouncyPop,
                    label = "day_pill_scale"
                )
                val dotScale by animateFloatAsState(
                    targetValue = if (dotColor != null && !selected) 1f else 0f,
                    animationSpec = SettlePhysics.BouncyPop,
                    label = "day_dot_scale"
                )

                Column(
                    modifier = Modifier
                        .widthIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .springClickable(pressedScale = 0.90f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            // Tapping the already-selected day toggles showing all dates
                            onSelectDate(if (selected) "" else day.isoDate)
                        }
                        .testTag("date_pill_${day.isoDate}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 54.dp)
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .clip(CircleShape)
                            .background(circleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = day.dayShort,
                                style = MaterialTheme.typography.labelSmall,
                                color = dayNameColor
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = day.dayNumber,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = textColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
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

        Spacer(modifier = Modifier.width(4.dp))

        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 54.dp)
                .clip(CircleShape)
                .springClickable(pressedScale = 0.90f) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCalendarClick()
                }
                .testTag("open_calendar_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, palette.hairline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = stringResource(R.string.cd_open_calendar),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Floating Apple Liquid Glass Tab Bar with fixed 4 tabs:
 * Hoy · Listas · Resumen · Ajustes
 */
@Composable
fun FloatingPillBottomBar(
    selectedTab: FichasTab,
    onSelectTab: (FichasTab) -> Unit,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val items = listOf(
        Triple(FichasTab.TODAY, R.string.nav_today, Icons.Rounded.CalendarToday to Icons.Outlined.CalendarToday),
        Triple(FichasTab.LISTS, R.string.nav_lists, Icons.Rounded.FormatListBulleted to Icons.Outlined.FormatListBulleted),
        Triple(FichasTab.SUMMARY, R.string.nav_summary, Icons.Rounded.Analytics to Icons.Outlined.Analytics),
        Triple(FichasTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings to Icons.Outlined.Settings)
    )
    val dockShape = RoundedCornerShape(36.dp)

    val selectedIndex = items.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = SettlePhysics.IndicatorSpring,
        label = "dock_sliding_index"
    )
    val pillColor = if (palette.isDark) Color(0x26FFFFFF) else Color(0x14000000)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .height(64.dp)
                .liquidGlass(backdrop = backdrop, shape = dockShape, elevation = 18.dp)
                .glassSheenOnEnter(key = "dock_sheen", delayMs = 220L)
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            val tabWidth = maxWidth / items.size.toFloat()
            val density = LocalDensity.current

            // Sliding translucent capsule indicator
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(tabWidth)
                    .offset {
                        IntOffset(
                            x = with(density) { (tabWidth * animatedIndex).toPx() }.roundToInt(),
                            y = 0
                        )
                    }
                    .clip(RoundedCornerShape(30.dp))
                    .background(pillColor)
                    .border(
                        width = 0.6.dp,
                        color = if (palette.isDark) Color(0x1FFFFFFF) else Color(0x14000000),
                        shape = RoundedCornerShape(30.dp)
                    )
            )

            Row(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (tab, labelRes, iconPair) ->
                    val selected = selectedTab == tab
                    val tint by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "tab_tint_${tab.name}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 0.96f,
                        animationSpec = SettlePhysics.BouncyPop,
                        label = "tab_icon_scale_${tab.name}"
                    )
                    val iconLift by animateFloatAsState(
                        targetValue = if (selected) -1.5f else 0f,
                        animationSpec = SettlePhysics.BouncyPop,
                        label = "tab_icon_lift_${tab.name}"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(30.dp))
                            .springClickable(pressedScale = 0.91f) { onSelectTab(tab) }
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) iconPair.first else iconPair.second,
                                contentDescription = stringResource(labelRes),
                                tint = tint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                        translationY = iconLift.dp.toPx()
                                    }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Native iOS-style Segmented Control with smoothly sliding spring thumb.
 */
@Composable
fun <T> IosSegmentedControl(
    options: List<T>,
    selectedOption: T,
    onSelect: (T) -> Unit,
    labelProvider: @Composable (T) -> String,
    leadingDotColor: ((T) -> Color?)? = null,
    trackShape: Shape = RoundedCornerShape(12.dp),
    thumbShape: Shape = RoundedCornerShape(9.dp),
    testTagPrefix: String = "segment",
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = SettlePhysics.IndicatorSpring,
        label = "seg_sliding_index"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(trackShape)
            .background(if (palette.isDark) Color(0xFF1C1C1E) else palette.surfaceElevated)
            .border(1.dp, palette.hairline, trackShape)
            .padding(3.dp)
    ) {
        val segmentWidth = if (options.isEmpty()) 0.dp else maxWidth / options.size.toFloat()

        // Single sliding iOS thumb
        if (options.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .width(segmentWidth)
                    .height(36.dp)
                    .offset {
                        IntOffset(
                            x = with(density) { (segmentWidth * animatedIndex).toPx() }.roundToInt(),
                            y = 0
                        )
                    }
                    .clip(thumbShape)
                    .background(palette.segmentThumb)
                    .border(
                        width = 0.5.dp,
                        color = if (palette.isDark) Color(0x1FFFFFFF) else Color(0x10000000),
                        shape = thumbShape
                    )
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEach { option ->
                val selected = option == selectedOption
                val dotColor = leadingDotColor?.invoke(option)
                val textColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(160),
                    label = "seg_text_color"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .minimumInteractiveComponentSize()
                        .clip(thumbShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option)
                        }
                        .testTag("${testTagPrefix}_${option.toString().lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnimatedVisibility(
                            visible = selected && dotColor != null,
                            enter = scaleIn(
                                initialScale = 0.2f,
                                animationSpec = spring(
                                    dampingRatio = 0.55f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + fadeIn(tween(120)),
                            exit = scaleOut(targetScale = 0.2f, animationSpec = tween(100)) + fadeOut(tween(100))
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor ?: Color.Transparent)
                            )
                        }
                        Text(
                            text = labelProvider(option),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
    val palette = LocalFichasPalette.current
    val initial = (displayName.ifBlank { email }.firstOrNull() ?: 'S').uppercaseChar().toString()
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .springClickable(pressedScale = 0.90f, onClick = onClick)
            .testTag("profile_avatar_button"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, palette.hairline, CircleShape),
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
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .staggeredEntrance(index = 0, key = title, initialScale = 0.80f)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, palette.hairline, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.staggeredEntrance(index = 1, key = title)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.staggeredEntrance(index = 2, key = title)
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                modifier = Modifier
                    .height(48.dp)
                    .springClickable(pressedScale = 0.94f, onClick = onActionClick),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
