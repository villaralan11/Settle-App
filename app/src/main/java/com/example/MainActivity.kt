package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.FichasRepository
import com.example.data.LocalAppPrefs
import com.example.data.LocalPrefsStore
import com.example.data.TaskPriority
import com.example.data.TaskRepeat
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.notifications.ReminderScheduler
import com.example.ui.FichasTab
import com.example.ui.FichasViewModel
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.SettlePhysics
import com.example.ui.components.ambientLiquidBackdrop
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ListsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SummaryScreen
import com.example.ui.screens.TaskDetailScreen
import com.example.ui.screens.TaskEditorSheet
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.FichasTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefsStore = remember(applicationContext) { LocalPrefsStore(applicationContext) }
            var localPrefs by remember { mutableStateOf(prefsStore.load()) }

            FichasTheme(darkTheme = localPrefs.themeMode.resolveDarkTheme()) {
                AppContent(
                    localPrefs = localPrefs,
                    onUpdatePreferredName = { name ->
                        prefsStore.savePreferredName(name)
                        localPrefs = localPrefs.copy(preferredName = name.trim())
                    },
                    onUpdateThemeMode = { mode ->
                        prefsStore.saveThemeMode(mode)
                        localPrefs = localPrefs.copy(themeMode = mode)
                    },
                    onUpdateOnboardingPriority = { priority ->
                        prefsStore.saveDefaultPriority(priority, markPendingSync = true)
                        localPrefs = localPrefs.copy(
                            defaultPriority = priority,
                            pendingOnboardingPrioritySync = true
                        )
                    },
                    onClearPendingPrioritySync = {
                        prefsStore.clearPendingPrioritySync()
                        localPrefs = localPrefs.copy(pendingOnboardingPrioritySync = false)
                    }
                )
            }
        }
    }
}

@Composable
private fun AppContent(
    localPrefs: LocalAppPrefs,
    onUpdatePreferredName: (String) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateOnboardingPriority: (TaskPriority) -> Unit,
    onClearPendingPrioritySync: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    AnimatedContent(
        targetState = currentUser,
        transitionSpec = {
            (fadeIn(tween(340)) + scaleIn(
                initialScale = 0.96f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)
            )) togetherWith (fadeOut(tween(220)) + scaleOut(targetScale = 1.03f, animationSpec = tween(220)))
        },
        label = "auth_root_transition"
    ) { user ->
        if (user == null) {
            AuthScreen(
                preferredName = localPrefs.preferredName,
                themeMode = localPrefs.themeMode,
                defaultPriority = localPrefs.defaultPriority,
                onNameChange = onUpdatePreferredName,
                onThemeModeChange = onUpdateThemeMode,
                onDefaultPriorityChange = onUpdateOnboardingPriority,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        } else {
            val uid = user.uid
            val effectiveName = localPrefs.preferredName.ifBlank { user.displayName.orEmpty() }
            key(uid) {
                AuthenticatedFichasApp(
                    currentUserId = uid,
                    userDisplayName = effectiveName,
                    userEmail = user.email.orEmpty(),
                    localPrefs = localPrefs,
                    onUpdatePreferredName = onUpdatePreferredName,
                    onUpdateThemeMode = onUpdateThemeMode,
                    onClearPendingPrioritySync = onClearPendingPrioritySync
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedFichasApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    localPrefs: LocalAppPrefs,
    onUpdatePreferredName: (String) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onClearPendingPrioritySync: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: FichasViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FichasViewModel(
                    repository = FichasRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    localPrefsStore = LocalPrefsStore(app),
                    onScheduleReminder = { task -> ReminderScheduler.schedule(app, task) },
                    onCancelReminder = { taskId -> ReminderScheduler.cancel(app, taskId) }
                )
            }
        }
    )

    // Sync onboarding priority choice to Firestore once authenticated
    LaunchedEffect(currentUserId, localPrefs.pendingOnboardingPrioritySync) {
        if (localPrefs.pendingOnboardingPrioritySync) {
            vm.updateDefaultPriority(localPrefs.defaultPriority)
            onClearPendingPrioritySync()
        }
    }

    val tasksState by vm.tasksState.collectAsStateWithLifecycle()
    val listsState by vm.listsState.collectAsStateWithLifecycle()
    val preferences by vm.preferencesState.collectAsStateWithLifecycle()
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val selectedDateIso by vm.selectedDateIso.collectAsStateWithLifecycle()
    val selectedListId by vm.selectedListId.collectAsStateWithLifecycle()
    val selectedPriorityFilter by vm.selectedPriorityFilter.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedTaskId by vm.selectedTaskId.collectAsStateWithLifecycle()
    val editingTask by vm.editingTask.collectAsStateWithLifecycle()
    val editorInitialDate by vm.editorInitialDate.collectAsStateWithLifecycle()
    val isEditorOpen by vm.isEditorOpen.collectAsStateWithLifecycle()
    val isSaving by vm.isSaving.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Alarms still fire silently if denied; handled safely in ReminderReceiver */ }

    LaunchedEffect(vm) {
        vm.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message.text,
                actionLabel = message.actionLabel,
                duration = if (message.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                message.onAction?.invoke()
            }
        }
    }

    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(allTasks) {
        if (tasksState is UiState.Success) {
            withContext(Dispatchers.IO) {
                ReminderScheduler.syncAll(context, allTasks)
            }
        }
    }
    val customLists = (listsState as? UiState.Success)?.data.orEmpty()
    val availableLists = remember(customLists, currentUserId) {
        vm.availableLists(customLists)
    }
    val focusedTask = remember(allTasks, selectedTaskId) {
        selectedTaskId?.let { id -> allTasks.firstOrNull { it.id == id } }
    }
    val summaryMetrics = remember(allTasks) { vm.computeMetrics(allTasks) }

    var lastFocusedTask by remember { mutableStateOf(focusedTask) }
    if (focusedTask != null) {
        lastFocusedTask = focusedTask
    }
    val modalOpen = focusedTask != null
    val bgScale by animateFloatAsState(
        targetValue = if (modalOpen) 0.95f else 1f,
        animationSpec = SettlePhysics.SpatialSpring,
        label = "modal_bg_scale"
    )
    val bgCorner by animateDpAsState(
        targetValue = if (modalOpen) 26.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "modal_bg_corner"
    )

    BackHandler(enabled = focusedTask == null && selectedTab != FichasTab.TODAY) {
        vm.selectTab(FichasTab.TODAY)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .ambientLiquidBackdrop()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
        val backgroundColor by rememberUpdatedState(MaterialTheme.colorScheme.background)
        val tabBackdrop = rememberLayerBackdrop {
            drawRect(backgroundColor)
            drawContent()
        }

        // Active tab recedes smoothly behind TaskDetailScreen for authentic iOS sheet depth
        val isReceding = modalOpen || bgScale < 0.999f || bgCorner > 0.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (isReceding) {
                        scaleX = bgScale
                        scaleY = bgScale
                        if (bgCorner > 0.dp) {
                            shape = RoundedCornerShape(bgCorner)
                            clip = true
                        } else {
                            clip = false
                        }
                    } else {
                        scaleX = 1f
                        scaleY = 1f
                        clip = false
                    }
                }
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally(
                        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                    ) { if (forward) it / 8 else -it / 8 } + scaleIn(
                        initialScale = 0.98f,
                        animationSpec = tween(220)
                    ) + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                        ) { if (forward) -it / 8 else it / 8 } + fadeOut(tween(160)))
                },
                modifier = Modifier.layerBackdrop(tabBackdrop),
                label = "tab_content"
            ) { tab ->
                when (tab) {
                    FichasTab.TODAY -> TodayScreen(
                        tasksState = tasksState,
                        selectedDateIso = selectedDateIso,
                        showCompleted = preferences.showCompleted,
                        userDisplayName = userDisplayName,
                        userEmail = userEmail,
                        onSelectDate = { vm.selectDateFilter(it) },
                        onNewTaskClick = { vm.openNewTaskEditor() },
                        onNewTaskForDate = { vm.openNewTaskEditor(it) },
                        onSeeAllClick = { vm.selectTab(FichasTab.LISTS) },
                        onProfileClick = { vm.selectTab(FichasTab.SETTINGS) },
                        onTaskClick = { vm.openTaskDetail(it.id) },
                        onToggleComplete = { vm.toggleTaskCompleted(it) },
                        onDeleteTask = { vm.deleteTask(it) }
                    )

                    FichasTab.LISTS -> ListsScreen(
                        tasksState = tasksState,
                        availableLists = availableLists,
                        selectedListId = selectedListId,
                        selectedPriority = selectedPriorityFilter,
                        searchQuery = searchQuery,
                        onSelectList = { vm.selectListFilter(it) },
                        onSelectPriority = { vm.selectPriorityFilter(it) },
                        onSearchQueryChange = { vm.updateSearchQuery(it) },
                        onCreateList = { name -> vm.createList(name, customLists.size) },
                        onDeleteList = { vm.deleteList(it) },
                        onTaskClick = { vm.openTaskDetail(it.id) },
                        onToggleComplete = { vm.toggleTaskCompleted(it) },
                        onDeleteTask = { vm.deleteTask(it) },
                        onNewTaskClick = { vm.openNewTaskEditor() }
                    )

                    FichasTab.SUMMARY -> SummaryScreen(
                        metrics = summaryMetrics,
                        onPriorityClick = { priority ->
                            vm.selectPriorityFilter(priority)
                            vm.selectTab(FichasTab.LISTS)
                        }
                    )

                    FichasTab.SETTINGS -> SettingsScreen(
                        displayName = userDisplayName,
                        email = userEmail,
                        themeMode = localPrefs.themeMode,
                        preferences = preferences,
                        onUpdateDisplayName = onUpdatePreferredName,
                        onSelectThemeMode = onUpdateThemeMode,
                        onToggleShowCompleted = { vm.updateShowCompleted(it) },
                        onSelectDefaultPriority = { vm.updateDefaultPriority(it) },
                        onSignOut = {
                            signOutUser(
                                credentialManager = CredentialManager.create(context),
                                scope = scope
                            )
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = !modalOpen,
                enter = slideInVertically(
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                ) { it / 2 } + fadeIn(tween(200)),
                exit = slideOutVertically(animationSpec = tween(180)) { it / 2 } + fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                FloatingPillBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { vm.selectTab(it) },
                    backdrop = tabBackdrop
                )
            }
        }

        // Animated modal sheet overlay for TaskDetailScreen
        AnimatedVisibility(
            visible = modalOpen && lastFocusedTask != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180))
        ) {
            val taskToShow = focusedTask ?: lastFocusedTask
            if (taskToShow != null) {
                TaskDetailScreen(
                    task = taskToShow,
                    onBack = { vm.closeTaskDetail() },
                    onEditClick = { vm.openEditTaskEditor(it) },
                    onToggleComplete = { vm.toggleTaskCompleted(it) },
                    onToggleSubtask = { task, stepId -> vm.toggleSubtask(task, stepId) },
                    onAddSubtask = { task, stepTitle -> vm.addSubtaskToTask(task, stepTitle) },
                    onRemoveSubtask = { task, stepId -> vm.removeSubtaskFromTask(task, stepId) },
                    onDeleteTask = { vm.deleteTask(it) },
                    modifier = Modifier.animateEnterExit(
                        enter = slideInVertically(
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { it / 2 } + scaleIn(
                            initialScale = 0.96f,
                            animationSpec = tween(260)
                        ),
                        exit = slideOutVertically(
                            animationSpec = tween(200)
                        ) { it / 2 } + fadeOut(tween(160))
                    )
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (focusedTask == null) 92.dp else 16.dp)
        )
    }

    if (isEditorOpen) {
        TaskEditorSheet(
            existingTask = editingTask,
            defaultPriority = preferences.defaultPriorityEnum,
            availableLists = availableLists,
            isSaving = isSaving,
            initialDueDate = editorInitialDate,
            initialRepeat = editingTask?.let { vm.loadTaskRepeat(it.id) } ?: TaskRepeat.NONE,
            onDismiss = { vm.closeEditor() },
            onSave = { title, notes, priority, listId, listName, dueDate, dueTime, subtasks, repeat ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    dueDate.isNotBlank() && dueTime.isNotBlank()
                ) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                vm.saveTask(
                    existingTask = editingTask,
                    title = title,
                    notes = notes,
                    priority = priority,
                    listId = listId,
                    listName = listName,
                    dueDate = dueDate,
                    dueTime = dueTime,
                    subtasks = subtasks,
                    repeat = repeat
                )
            }
        )
    }
}
