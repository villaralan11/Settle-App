package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TaskPriority
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.ui.SummaryMetrics
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.SettlePhysics
import com.example.ui.components.glassSheenOnEnter
import com.example.ui.components.springClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.LocalFichasPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SummaryScreen(
    metrics: SummaryMetrics,
    onPriorityClick: (TaskPriority) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val targetFraction = metrics.completionFraction.coerceIn(0f, 1f)
    val animatedFraction = remember { Animatable(0f) }
    LaunchedEffect(targetFraction) {
        animatedFraction.animateTo(
            targetValue = targetFraction,
            animationSpec = tween(durationMillis = 620, easing = SettlePhysics.AppleEaseOut)
        )
    }
    val displayPct = (animatedFraction.value * 100f).toInt()
    val monthLabel = remember {
        val raw = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("es-ES")).format(Date())
        raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.forLanguageTag("es-ES")) else it.toString() }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .staggeredEntrance(index = 0, key = "sum_header", offsetYDp = 12.dp)
                        .padding(bottom = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.screen_summary_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Apple Fitness-inspired completion ring hero card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 1, key = "sum_hero", offsetYDp = 16.dp)
                        .glassSheenOnEnter(key = "sum_hero_sheen", delayMs = 240L)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(92.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = palette.surfaceElevated
                            val ringBrush = Brush.sweepGradient(
                                colors = listOf(
                                    palette.accentBlue,
                                    palette.accentCyan,
                                    palette.accentBlue
                                )
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                                drawArc(
                                    brush = ringBrush,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedFraction.value,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                            Text(
                                text = "$displayPct%",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Progreso general",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${metrics.completedCount} de ${metrics.totalCount} fichas completadas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (metrics.dueTodayCount > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.accentGreen.copy(alpha = 0.16f))
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${metrics.dueTodayCount} para hoy",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accentGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Monochromatic 2x2 KPI bento grid (numbers always crisp white/black; dot denotes category)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 2, key = "sum_kpi_1", offsetYDp = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatBentoCard(
                        label = "Pendientes",
                        value = metrics.pendingCount,
                        dotColor = null,
                        modifier = Modifier.weight(1f)
                    )
                    StatBentoCard(
                        label = "Para hoy",
                        value = metrics.dueTodayCount,
                        dotColor = palette.accentBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 3, key = "sum_kpi_2", offsetYDp = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatBentoCard(
                        label = "Completadas",
                        value = metrics.completedCount,
                        dotColor = palette.accentGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatBentoCard(
                        label = if (metrics.overdueCount == 1) "Atrasada" else "Atrasadas",
                        value = metrics.overdueCount,
                        dotColor = palette.accentRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Thin accent progress bars by priority
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 4, key = "sum_bars", offsetYDp = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Por prioridad",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val maxCount = maxOf(
                            metrics.highCount,
                            metrics.mediumCount,
                            metrics.lowCount,
                            metrics.noneCount,
                            1
                        )
                        PriorityProgressBarRow(
                            priority = TaskPriority.HIGH,
                            count = metrics.highCount,
                            fraction = metrics.highCount.toFloat() / maxCount,
                            staggerIndex = 0,
                            onClick = { onPriorityClick(TaskPriority.HIGH) }
                        )
                        PriorityProgressBarRow(
                            priority = TaskPriority.MEDIUM,
                            count = metrics.mediumCount,
                            fraction = metrics.mediumCount.toFloat() / maxCount,
                            staggerIndex = 1,
                            onClick = { onPriorityClick(TaskPriority.MEDIUM) }
                        )
                        PriorityProgressBarRow(
                            priority = TaskPriority.LOW,
                            count = metrics.lowCount,
                            fraction = metrics.lowCount.toFloat() / maxCount,
                            staggerIndex = 2,
                            onClick = { onPriorityClick(TaskPriority.LOW) }
                        )
                        PriorityProgressBarRow(
                            priority = TaskPriority.NONE,
                            count = metrics.noneCount,
                            fraction = metrics.noneCount.toFloat() / maxCount,
                            staggerIndex = 3,
                            onClick = { onPriorityClick(TaskPriority.NONE) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBentoCard(
    label: String,
    value: Int,
    dotColor: Color?,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, palette.hairline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            AnimatedCounterText(
                count = value,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (dotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PriorityProgressBarRow(
    priority: TaskPriority,
    count: Int,
    fraction: Float,
    staggerIndex: Int = 0,
    onClick: () -> Unit
) {
    val palette = LocalFichasPalette.current
    val tokens = priority.surfaceTokens(palette)
    val targetBar = fraction.coerceIn(if (count > 0) 0.06f else 0f, 1f)
    val animatedBar = remember { Animatable(0f) }
    LaunchedEffect(targetBar) {
        delay(80L + staggerIndex * 55L)
        animatedBar.animateTo(
            targetValue = targetBar,
            animationSpec = tween(durationMillis = 480, easing = SettlePhysics.AppleEaseOut)
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .springClickable(pressedScale = 0.97f, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(priority.labelRes),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            AnimatedCounterText(
                count = count,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(palette.surfaceElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedBar.value.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(tokens.accent)
            )
        }
    }
}

@Composable
fun SettingsScreen(
    displayName: String,
    email: String,
    themeMode: ThemeMode,
    preferences: UserPreferences,
    onUpdateDisplayName: (String) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleShowCompleted: (Boolean) -> Unit,
    onSelectDefaultPriority: (TaskPriority) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    var showNameDialog by remember { mutableStateOf(false) }
    var showPriorityDialog by remember { mutableStateOf(false) }
    var nameDraft by remember(displayName) { mutableStateOf(displayName) }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text(stringResource(R.string.settings_edit_name)) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { if (it.length <= 32) nameDraft = it },
                    placeholder = { Text(stringResource(R.string.onboarding_name_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateDisplayName(nameDraft.trim())
                        showNameDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showPriorityDialog) {
        AlertDialog(
            onDismissRequest = { showPriorityDialog = false },
            title = { Text(stringResource(R.string.settings_default_priority)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TaskPriority.entries.forEach { priority ->
                        val selected = preferences.defaultPriorityEnum == priority
                        val tokens = priority.surfaceTokens(palette)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.surfaceElevated else Color.Transparent)
                                .clickable {
                                    onSelectDefaultPriority(priority)
                                    showPriorityDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accent)
                            )
                            Text(
                                text = stringResource(priority.labelRes),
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
                TextButton(onClick = { showPriorityDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column(modifier = Modifier.staggeredEntrance(index = 0, key = "set_header", offsetYDp = 12.dp)) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.screen_settings_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Compact Profile Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 1, key = "set_profile", offsetYDp = 14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    nameDraft = displayName
                                    showNameDialog = true
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_edit_name_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayName.ifBlank { email }.firstOrNull()?.uppercaseChar()?.toString() ?: "S",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName.ifBlank { stringResource(R.string.settings_name_not_set) },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = stringResource(R.string.settings_edit_name),
                                tint = palette.tertiaryInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(
                            color = palette.separator.copy(alpha = 0.65f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 16.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDone,
                                contentDescription = null,
                                tint = palette.accentGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Sincronizado con Google Cloud",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Native iOS Segmented Control for Appearance
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.staggeredEntrance(index = 2, key = "set_theme", offsetYDp = 14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_appearance).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                    IosSegmentedControl(
                        options = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK),
                        selectedOption = themeMode,
                        onSelect = onSelectThemeMode,
                        labelProvider = { mode ->
                            when (mode) {
                                ThemeMode.SYSTEM -> stringResource(R.string.onboarding_theme_system)
                                ThemeMode.LIGHT -> stringResource(R.string.onboarding_theme_light)
                                ThemeMode.DARK -> stringResource(R.string.onboarding_theme_dark)
                            }
                        },
                        testTagPrefix = "settings_theme"
                    )
                }
            }

            // Preferences grouped rows
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.staggeredEntrance(index = 3, key = "set_prefs", offsetYDp = 14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_preferences).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = stringResource(R.string.settings_show_completed),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Al final de la lista",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = preferences.showCompleted,
                                    onCheckedChange = onToggleShowCompleted,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = palette.accentGreen,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = palette.surfaceElevated,
                                        uncheckedBorderColor = Color.Transparent
                                    ),
                                    modifier = Modifier.testTag("settings_show_completed_switch")
                                )
                            }

                            HorizontalDivider(
                                color = palette.separator.copy(alpha = 0.65f),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 16.dp)
                            )

                            val defTokens = preferences.defaultPriorityEnum.surfaceTokens(palette)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { showPriorityDialog = true }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("settings_default_priority_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_default_priority),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(defTokens.accent)
                                    )
                                    Text(
                                        text = stringResource(preferences.defaultPriorityEnum.labelRes),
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
                    }
                }
            }

            // Clean iOS Sign Out row (centered red text, no icon, no thick border)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 4, key = "set_signout", offsetYDp = 14.dp)
                        .minimumInteractiveComponentSize()
                        .springClickable(pressedScale = 0.96f, onClick = onSignOut)
                        .testTag("sign_out_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_sign_out),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.accentRed,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 15.dp)
                    )
                }
            }
        }
    }
}
