package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ShortText
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DateHelper
import com.example.data.TaskItem
import com.example.data.TaskList
import com.example.data.TaskPriority
import com.example.data.UiState
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.CircularCheckButton
import com.example.ui.components.EmptyDeckState
import com.example.ui.components.RotatingChevron
import com.example.ui.components.SettlePhysics
import com.example.ui.components.springClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.FichasPalette
import com.example.ui.theme.LocalFichasPalette

@Composable
fun ListsScreen(
    tasksState: UiState<List<TaskItem>>,
    availableLists: List<TaskList>,
    selectedListId: String,
    selectedPriority: TaskPriority?,
    searchQuery: String,
    onSelectList: (String) -> Unit,
    onSelectPriority: (TaskPriority?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCreateList: (String) -> Unit,
    onDeleteList: (TaskList) -> Unit,
    onTaskClick: (TaskItem) -> Unit,
    onToggleComplete: (TaskItem) -> Unit,
    onDeleteTask: (TaskItem) -> Unit,
    onNewTaskClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    var showNewListDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var listToDelete by remember { mutableStateOf<TaskList?>(null) }
    var listsExpanded by remember { mutableStateOf(true) }
    var showFilterDialog by remember { mutableStateOf(false) }

    if (showNewListDialog) {
        AlertDialog(
            onDismissRequest = {
                showNewListDialog = false
                newListName = ""
            },
            title = { Text(stringResource(R.string.action_new_list)) },
            text = {
                OutlinedTextField(
                    value = newListName,
                    onValueChange = { if (it.length <= TaskItem.MAX_LIST_NAME_LENGTH) newListName = it },
                    placeholder = { Text(stringResource(R.string.label_list_name_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_list_name_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newListName.isNotBlank()) {
                            onCreateList(newListName)
                            newListName = ""
                            showNewListDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_list_button")
                ) {
                    Text(stringResource(R.string.action_create_task).replace(" ficha", ""))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewListDialog = false; newListName = "" }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    listToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { listToDelete = null },
            title = { Text(stringResource(R.string.dialog_delete_list_title)) },
            text = { Text(stringResource(R.string.dialog_delete_list_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteList(target)
                        listToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = palette.accentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { listToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text(stringResource(R.string.label_priority)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChoiceRow(
                        label = stringResource(R.string.label_all_dates),
                        dotColor = null,
                        selected = selectedPriority == null,
                        onClick = {
                            onSelectPriority(null)
                            showFilterDialog = false
                        }
                    )
                    TaskPriority.entries.forEach { priority ->
                        FilterChoiceRow(
                            label = stringResource(priority.labelRes),
                            dotColor = priority.surfaceTokens(palette).accent,
                            selected = selectedPriority == priority,
                            onClick = {
                                onSelectPriority(priority)
                                showFilterDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilterDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val pendingTasks = remember(allTasks) { allTasks.filter { !it.completed } }
    val filteredTasks = remember(allTasks, selectedListId, selectedPriority, searchQuery) {
        val query = searchQuery.trim().lowercase()
        allTasks.filter { task ->
            val matchesList = selectedListId.isEmpty() || task.listId == selectedListId
            val matchesPriority = selectedPriority == null || task.priorityEnum == selectedPriority
            val matchesSearch = query.isEmpty() ||
                task.title.lowercase().contains(query) ||
                task.notes.lowercase().contains(query) ||
                task.listName.lowercase().contains(query)
            matchesList && matchesPriority && matchesSearch
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 128.dp)
        ) {
            // Header
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 0, key = "lists_header", offsetYDp = 12.dp)
                        .padding(start = 20.dp, end = 14.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.screen_lists_title),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .springClickable(pressedScale = 0.90f) { showNewListDialog = true }
                            .testTag("new_list_button"),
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
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.action_new_list),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Native iOS filled search bar (no floating label cutting border)
            item(key = "search") {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.label_search_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.tertiaryInk
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 1, key = "lists_search", offsetYDp = 12.dp)
                        .padding(horizontal = 20.dp)
                        .border(1.dp, palette.hairline, RoundedCornerShape(14.dp))
                        .testTag("lists_search_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Single horizontal chip bar + trailing compact filter button
            item(key = "chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 2, key = "lists_chips", offsetYDp = 10.dp)
                        .padding(end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 20.dp, end = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item(key = "list_all") {
                            val selected = selectedListId.isEmpty()
                            ListFilterChip(
                                label = stringResource(R.string.label_all_dates),
                                selected = selected,
                                onClick = { onSelectList("") },
                                tag = "filter_list_all"
                            )
                        }
                        items(availableLists, key = { it.id }) { list ->
                            val selected = selectedListId == list.id
                            val isCustom = list.id != TaskItem.DEFAULT_LIST_ID
                            ListFilterChip(
                                label = list.name,
                                selected = selected,
                                onClick = { onSelectList(list.id) },
                                trailingIcon = if (isCustom && selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { listToDelete = list }
                                        )
                                    }
                                } else null,
                                tag = "filter_list_${list.id}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { showFilterDialog = true }
                            .testTag("lists_filter_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selectedPriority != null) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(1.dp, palette.hairline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = stringResource(R.string.cd_filter_tasks),
                                tint = if (selectedPriority != null) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Compact 2×2 Priority bento grid
            item(key = "priority_bento") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 3, key = "lists_bento", offsetYDp = 14.dp)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PriorityBentoTile(
                            priority = TaskPriority.HIGH,
                            icon = Icons.Outlined.NotificationsActive,
                            count = pendingTasks.count { it.priorityEnum == TaskPriority.HIGH },
                            selected = selectedPriority == TaskPriority.HIGH,
                            onClick = {
                                onSelectPriority(if (selectedPriority == TaskPriority.HIGH) null else TaskPriority.HIGH)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PriorityBentoTile(
                            priority = TaskPriority.MEDIUM,
                            icon = Icons.Outlined.Notifications,
                            count = pendingTasks.count { it.priorityEnum == TaskPriority.MEDIUM },
                            selected = selectedPriority == TaskPriority.MEDIUM,
                            onClick = {
                                onSelectPriority(if (selectedPriority == TaskPriority.MEDIUM) null else TaskPriority.MEDIUM)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PriorityBentoTile(
                            priority = TaskPriority.LOW,
                            icon = Icons.Rounded.FormatAlignLeft,
                            count = pendingTasks.count { it.priorityEnum == TaskPriority.LOW },
                            selected = selectedPriority == TaskPriority.LOW,
                            onClick = {
                                onSelectPriority(if (selectedPriority == TaskPriority.LOW) null else TaskPriority.LOW)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PriorityBentoTile(
                            priority = TaskPriority.NONE,
                            icon = Icons.Rounded.ShortText,
                            count = pendingTasks.count { it.priorityEnum == TaskPriority.NONE },
                            selected = selectedPriority == TaskPriority.NONE,
                            onClick = {
                                onSelectPriority(if (selectedPriority == TaskPriority.NONE) null else TaskPriority.NONE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Grouped Tasks Section
            when (tasksState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onBackground,
                                strokeWidth = 2.dp
                            )
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tasksState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.accentRed
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val filtered = filteredTasks
                    val showFolderMode = selectedListId.isEmpty() &&
                        selectedPriority == null &&
                        searchQuery.isBlank()
                    val headerCount = if (showFolderMode) availableLists.size else filtered.size

                    item(key = "section_header") {
                        val headerTitle = when {
                            selectedListId.isNotEmpty() -> availableLists
                                .firstOrNull { it.id == selectedListId }?.name
                                ?: stringResource(R.string.section_my_lists)
                            selectedPriority != null -> stringResource(selectedPriority.labelRes)
                            searchQuery.isNotBlank() -> stringResource(R.string.screen_lists_title)
                            else -> stringResource(R.string.section_my_lists)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(index = 4, key = "lists_sec_header", offsetYDp = 10.dp)
                                .minimumInteractiveComponentSize()
                                .clickable { listsExpanded = !listsExpanded }
                                .padding(horizontal = 22.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AnimatedCounterText(
                                    count = headerCount,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                RotatingChevron(
                                    expanded = listsExpanded,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    size = 20.dp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    item(key = "grouped_tasks") {
                        AnimatedVisibility(
                            visible = listsExpanded,
                            enter = expandVertically(
                                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                        ) {
                            AnimatedContent(
                                targetState = Triple(showFolderMode, selectedListId, filtered.isEmpty()),
                                transitionSpec = {
                                    val enteringFolder = targetState.first && !initialState.first
                                    (slideInHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = 0.84f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    ) { if (enteringFolder) -it / 5 else it / 5 } + fadeIn(tween(200))) togetherWith
                                        (slideOutHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = 0.84f,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        ) { if (enteringFolder) it / 5 else -it / 5 } + fadeOut(tween(150)))
                                },
                                label = "lists_folder_switch"
                            ) { (isFolder, _, isEmpty) ->
                                if (isFolder) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, palette.hairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .staggeredEntrance(index = 5, key = "lists_folders_card", offsetYDp = 14.dp)
                                            .padding(horizontal = 20.dp)
                                    ) {
                                        Column {
                                            availableLists.forEachIndexed { index, list ->
                                                val pendingCount = pendingTasks.count { it.listId == list.id }
                                                ListFolderRow(
                                                    list = list,
                                                    pendingCount = pendingCount,
                                                    accentColor = listAccentColor(list, palette),
                                                    icon = listFolderIcon(list),
                                                    onClick = { onSelectList(list.id) }
                                                )
                                                if (index < availableLists.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.separator.copy(alpha = 0.65f),
                                                        thickness = 0.5.dp,
                                                        modifier = Modifier.padding(start = 62.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else if (isEmpty) {
                                    EmptyDeckState(
                                        icon = Icons.Outlined.SearchOff,
                                        title = stringResource(R.string.empty_lists_title),
                                        body = if (selectedListId.isNotEmpty() && selectedPriority == null && searchQuery.isBlank()) {
                                            stringResource(R.string.empty_folder_body)
                                        } else {
                                            stringResource(R.string.empty_lists_body)
                                        },
                                        actionLabel = stringResource(R.string.action_new_task),
                                        onActionClick = onNewTaskClick
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, palette.hairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp)
                                    ) {
                                        Column {
                                            filtered.forEachIndexed { index, task ->
                                                GroupedTaskRow(
                                                    task = task,
                                                    onClick = { onTaskClick(task) },
                                                    onToggleComplete = { onToggleComplete(task) }
                                                )
                                                if (index < filtered.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.separator.copy(alpha = 0.65f),
                                                        thickness = 0.5.dp,
                                                        modifier = Modifier.padding(start = 54.dp)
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
    }
}

@Composable
private fun ListFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    trailingIcon: (@Composable () -> Unit)? = null,
    tag: String
) {
    val palette = LocalFichasPalette.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        animationSpec = tween(180),
        label = "chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "chip_content"
    )
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .springClickable(pressedScale = 0.92f, onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, if (selected) Color.Transparent else palette.hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1
            )
            AnimatedVisibility(
                visible = trailingIcon != null,
                enter = scaleIn(initialScale = 0.4f) + fadeIn(tween(140)),
                exit = scaleOut(targetScale = 0.4f) + fadeOut(tween(100))
            ) {
                trailingIcon?.invoke()
            }
        }
    }
}

@Composable
private fun PriorityBentoTile(
    priority: TaskPriority,
    icon: ImageVector,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val tokens = priority.surfaceTokens(palette)
    val borderColor by animateColorAsState(
        targetValue = if (selected) tokens.accent else palette.hairline,
        animationSpec = tween(200),
        label = "bento_border_${priority.name}"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.15f else 1f,
        animationSpec = SettlePhysics.BouncyPop,
        label = "bento_icon_scale_${priority.name}"
    )
    Surface(
        modifier = modifier
            .springClickable(pressedScale = 0.95f, onClick = onClick)
            .testTag("filter_priority_${priority.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                        .clip(CircleShape)
                        .background(tokens.badgeTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tokens.accent)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = stringResource(priority.labelRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AnimatedCounterText(
                    count = count,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun GroupedTaskRow(
    task: TaskItem,
    onClick: () -> Unit,
    onToggleComplete: () -> Unit
) {
    val palette = LocalFichasPalette.current
    val tokens = task.priorityEnum.surfaceTokens(palette)
    val todayLabel = stringResource(R.string.label_today)
    val tomorrowLabel = stringResource(R.string.label_tomorrow)
    val metaRight = remember(task.dueDate, task.dueTime) {
        when {
            task.dueDate == DateHelper.todayIso() && task.dueTime.isNotBlank() -> DateHelper.formatTime(task.dueTime)
            task.dueDate.isNotBlank() -> DateHelper.formatShortDate(task.dueDate, todayLabel, tomorrowLabel)
            else -> ""
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
            .alpha(if (task.completed) 0.55f else 1f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularCheckButton(
            checked = task.completed,
            ringColor = if (task.completed) palette.accentGray else tokens.accent,
            onClick = onToggleComplete,
            visualSize = 22.dp,
            modifier = Modifier.testTag("list_task_check_${task.id}")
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
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.surfaceElevated)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = task.listName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (metaRight.isNotBlank()) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = metaRight,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FilterChoiceRow(
    label: String,
    dotColor: Color?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalFichasPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.surfaceElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun listAccentColor(list: TaskList, palette: FichasPalette): Color {
    val key = list.name.trim().lowercase()
    return when {
        list.id == TaskItem.DEFAULT_LIST_ID || key.contains("personal") || key.contains("casa") -> palette.accentBlue
        key.contains("trabajo") || key.contains("work") || key.contains("oficina") -> palette.accentRed
        key.contains("estudio") || key.contains("uni") || key.contains("clase") -> palette.accentCyan
        key.contains("salud") || key.contains("gym") || key.contains("compra") -> palette.accentGreen
        else -> {
            val cycle = listOf(
                palette.accentBlue,
                palette.medium.accent,
                palette.accentGreen,
                palette.accentCyan,
                palette.accentRed
            )
            val idx = (list.id.hashCode() and 0x7FFFFFFF) % cycle.size
            cycle[idx]
        }
    }
}

private fun listFolderIcon(list: TaskList): ImageVector {
    val key = list.name.trim().lowercase()
    return when {
        list.id == TaskItem.DEFAULT_LIST_ID || key.contains("personal") -> Icons.Rounded.Home
        key.contains("trabajo") || key.contains("work") -> Icons.Rounded.Work
        key.contains("estudio") || key.contains("uni") || key.contains("clase") -> Icons.Rounded.MenuBook
        key.contains("nota") || key.contains("leer") -> Icons.Rounded.Bookmark
        else -> Icons.Rounded.Folder
    }
}

@Composable
private fun ListFolderRow(
    list: TaskList,
    pendingCount: Int,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val palette = LocalFichasPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("list_folder_${list.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = list.name,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        AnimatedCounterText(
            count = pendingCount,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.tertiaryInk,
            modifier = Modifier.size(20.dp)
        )
    }
}
