package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.data.TaskItem
import com.example.data.TaskList
import com.example.data.TaskPriority
import com.example.data.UiState
import com.example.ui.components.EmptyDeckState
import com.example.ui.components.PriorityTaskCard
import com.example.ui.components.shareTask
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
    val context = LocalContext.current
    val palette = LocalFichasPalette.current
    var showNewListDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var listToDelete by remember { mutableStateOf<TaskList?>(null) }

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
                    shape = RoundedCornerShape(16.dp),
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
                TextButton(
                    onClick = {
                        showNewListDialog = false
                        newListName = ""
                    }
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    listToDelete?.let { pendingDelete ->
        AlertDialog(
            onDismissRequest = { listToDelete = null },
            title = { Text(stringResource(R.string.dialog_delete_list_title)) },
            text = { Text(stringResource(R.string.dialog_delete_list_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteList(pendingDelete)
                        listToDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = palette.accentRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { listToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.screen_lists_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { showNewListDialog = true }
                        .testTag("new_list_button"),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_new_list),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.label_search_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.outline,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("lists_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Lists horizontal chip bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "list_all") {
                    val selected = selectedListId.isEmpty()
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectList("") }
                            .testTag("list_chip_all"),
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.label_all_dates),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                items(availableLists, key = { it.id }) { list ->
                    val selected = selectedListId == list.id
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectList(list.id) }
                            .testTag("list_chip_${list.id}"),
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = if (selected && list.id != TaskItem.DEFAULT_LIST_ID) 6.dp else 16.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = list.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            if (selected && list.id != TaskItem.DEFAULT_LIST_ID) {
                                Spacer(modifier = Modifier.width(2.dp))
                                IconButton(
                                    onClick = { listToDelete = list }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Color-coded priority filter pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TaskPriority.entries, key = { it.name }) { priority ->
                    val selected = selectedPriority == priority
                    val tokens = priority.surfaceTokens(palette)
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectPriority(priority) }
                            .testTag("filter_priority_${priority.name.lowercase()}"),
                        shape = RoundedCornerShape(50),
                        color = if (selected) tokens.container else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) tokens.contentInk.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (priority == TaskPriority.NONE) Color(0xFFB0B0B6) else tokens.pillInk)
                            )
                            Text(
                                text = stringResource(priority.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) tokens.contentInk else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (tasksState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.5.dp)
                    }
                }

                is UiState.Error -> {
                    EmptyDeckState(
                        icon = Icons.Outlined.SearchOff,
                        title = stringResource(R.string.empty_lists_title),
                        body = tasksState.message
                    )
                }

                is UiState.Success -> {
                    val filtered = remember(tasksState.data, selectedListId, selectedPriority, searchQuery) {
                        val query = searchQuery.trim().lowercase()
                        tasksState.data.filter { task ->
                            val matchesList = selectedListId.isEmpty() || task.listId == selectedListId
                            val matchesPrio = selectedPriority == null || task.priorityEnum == selectedPriority
                            val matchesQuery = query.isEmpty() ||
                                task.title.lowercase().contains(query) ||
                                task.notes.lowercase().contains(query) ||
                                task.listName.lowercase().contains(query)
                            matchesList && matchesPrio && matchesQuery
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyDeckState(
                            icon = Icons.Outlined.SearchOff,
                            title = stringResource(R.string.empty_lists_title),
                            body = stringResource(R.string.empty_lists_body),
                            actionLabel = stringResource(R.string.action_new_task),
                            onAction = onNewTaskClick
                        )
                    } else {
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
                            items(filtered, key = { it.id }) { task ->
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
