package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.data.DateHelper
import com.example.data.SubtaskItem
import com.example.data.TaskItem
import com.example.data.TaskList
import com.example.data.TaskPriority
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.ui.FichasTab
import com.example.ui.SummaryMetrics
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.ambientLiquidBackdrop
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarSheet
import com.example.ui.screens.ListsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SummaryScreen
import com.example.ui.screens.TaskDetailScreen
import com.example.ui.screens.TaskEditorSheet
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.FichasTheme
import com.example.ui.theme.LocalFichasPalette
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotCaptureTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val outputDir: File by lazy {
        val candidate = File(System.getProperty("user.dir") ?: ".").let { cwd ->
            if (cwd.name == "app") File(cwd.parentFile, "screenshots") else File(cwd, "screenshots")
        }
        candidate.apply { mkdirs() }
    }

    private val today = DateHelper.todayIso()
    private val prefs = UserPreferences(
        userId = "demo",
        showCompleted = true,
        defaultPriority = TaskPriority.MEDIUM.name
    )

    private val lists = listOf(
        TaskList(id = "personal", userId = "demo", name = "Personal", sortOrder = 0),
        TaskList(id = "trabajo", userId = "demo", name = "Trabajo", sortOrder = 1),
        TaskList(id = "estudio", userId = "demo", name = "Estudio", sortOrder = 2)
    )

    private val tasks = listOf(
        TaskItem(
            id = "t1",
            userId = "demo",
            title = "Presentación del proyecto",
            notes = "Revisar las diapositivas clave y preparar el resumen ejecutivo para la junta.",
            priority = TaskPriority.HIGH.name,
            completed = false,
            listId = "trabajo",
            listName = "Trabajo",
            dueDate = today,
            dueTime = "10:30",
            subtasks = listOf(
                SubtaskItem(id = "s1", title = "Ajustar métricas finales", done = true),
                SubtaskItem(id = "s2", title = "Exportar PDF de respaldo", done = false),
                SubtaskItem(id = "s3", title = "Ensayar 5 minutos", done = false)
            )
        ),
        TaskItem(
            id = "t2",
            userId = "demo",
            title = "Comprar ingredientes para la cena",
            notes = "Pasar por el mercado local antes de las 7.",
            priority = TaskPriority.MEDIUM.name,
            completed = false,
            listId = "personal",
            listName = "Personal",
            dueDate = today,
            dueTime = "18:45",
            subtasks = listOf(
                SubtaskItem(id = "s4", title = "Aguacate y limones", done = true),
                SubtaskItem(id = "s5", title = "Salmón fresco", done = false)
            )
        ),
        TaskItem(
            id = "t3",
            userId = "demo",
            title = "Leer capítulo 4 de diseño",
            notes = "Anotar ideas sobre microinteracciones y jerarquía visual.",
            priority = TaskPriority.LOW.name,
            completed = false,
            listId = "estudio",
            listName = "Estudio",
            dueDate = DateHelper.offsetDaysIso(1),
            dueTime = "20:00"
        ),
        TaskItem(
            id = "t4",
            userId = "demo",
            title = "Agendar cita dental",
            notes = "Llamar por la mañana para confirmar horario.",
            priority = TaskPriority.NONE.name,
            completed = false,
            listId = "personal",
            listName = "Personal",
            dueDate = DateHelper.offsetDaysIso(1)
        ),
        TaskItem(
            id = "t5",
            userId = "demo",
            title = "Enviar factura mensual",
            notes = "Completada y confirmada por correo.",
            priority = TaskPriority.LOW.name,
            completed = true,
            listId = "trabajo",
            listName = "Trabajo",
            dueDate = today,
            dueTime = "09:00"
        )
    )

    private val metrics = SummaryMetrics(
        totalCount = 12,
        pendingCount = 7,
        completedCount = 5,
        overdueCount = 1,
        dueTodayCount = 3,
        highCount = 2,
        mediumCount = 2,
        lowCount = 2,
        noneCount = 1
    )

    @Suppress("UNCHECKED_CAST")
    private fun collectRootViews(fallback: View): List<View> {
        return runCatching {
            val wmgClass = Class.forName("android.view.WindowManagerGlobal")
            val getInstance = wmgClass.getMethod("getInstance")
            val wmg = getInstance.invoke(null)
            val viewsField = wmgClass.getDeclaredField("mViews").apply { isAccessible = true }
            val views = viewsField.get(wmg) as? List<View>
            if (views.isNullOrEmpty()) listOf(fallback) else views.filter { it.visibility == View.VISIBLE }
        }.getOrDefault(listOf(fallback))
    }

    private fun capture(filename: String, extraDelayMs: Long = 0L, content: @Composable () -> Unit) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent(content)
        composeRule.mainClock.advanceTimeBy(800L + extraDelayMs)
        composeRule.waitForIdle()
        composeRule.runOnUiThread { ShadowLooper.idleMainLooper() }
        composeRule.waitForIdle()

        val decorView = composeRule.activity.window.decorView
        val width = decorView.width.coerceAtLeast(1)
        val height = decorView.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val rootViews = collectRootViews(decorView)
        rootViews.forEach { view ->
            val lp = view.layoutParams as? WindowManager.LayoutParams
            if (lp != null && view !== decorView && (lp.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND) != 0) {
                canvas.drawColor(((lp.dimAmount.coerceIn(0f, 1f) * 255).toInt() shl 24))
            }
            val location = IntArray(2)
            view.getLocationOnScreen(location)
            val saveCount = canvas.save()
            canvas.translate(location[0].toFloat(), location[1].toFloat())
            view.draw(canvas)
            canvas.restoreToCount(saveCount)
        }

        val file = File(outputDir, filename)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
    }

    @Composable
    private fun AppShell(darkTheme: Boolean, content: @Composable BoxScope.() -> Unit) {
        FichasTheme(darkTheme = darkTheme) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .ambientLiquidBackdrop()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
            ) {
                content()
            }
        }
    }

    @Test
    fun shot01_bienvenida_claro() = capture("01_bienvenida_claro.png") {
        FichasTheme(darkTheme = false) {
            AuthScreen(
                preferredName = "",
                themeMode = ThemeMode.LIGHT,
                defaultPriority = TaskPriority.HIGH,
                onNameChange = {},
                onThemeModeChange = {},
                onDefaultPriorityChange = {},
                onAuthSuccess = {},
                initialStep = 0,
                enableAutoSignIn = false
            )
        }
    }

    @Test
    fun shot02_bienvenida_oscuro() = capture("02_bienvenida_oscuro.png") {
        FichasTheme(darkTheme = true) {
            AuthScreen(
                preferredName = "",
                themeMode = ThemeMode.DARK,
                defaultPriority = TaskPriority.HIGH,
                onNameChange = {},
                onThemeModeChange = {},
                onDefaultPriorityChange = {},
                onAuthSuccess = {},
                initialStep = 0,
                enableAutoSignIn = false
            )
        }
    }

    @Test
    fun shot03_nombre_claro() = capture("03_nombre_claro.png") {
        FichasTheme(darkTheme = false) {
            AuthScreen(
                preferredName = "Alan",
                themeMode = ThemeMode.LIGHT,
                defaultPriority = TaskPriority.HIGH,
                onNameChange = {},
                onThemeModeChange = {},
                onDefaultPriorityChange = {},
                onAuthSuccess = {},
                initialStep = 1,
                enableAutoSignIn = false
            )
        }
    }

    @Test
    fun shot04_estilo_auto_claro() = capture("04_estilo_auto_claro.png") {
        FichasTheme(darkTheme = false) {
            AuthScreen(
                preferredName = "Alan",
                themeMode = ThemeMode.SYSTEM,
                defaultPriority = TaskPriority.HIGH,
                onNameChange = {},
                onThemeModeChange = {},
                onDefaultPriorityChange = {},
                onAuthSuccess = {},
                initialStep = 2,
                enableAutoSignIn = false
            )
        }
    }

    @Test
    fun shot05_estilo_claro() = capture("05_estilo_claro.png") {
        FichasTheme(darkTheme = false) {
            AuthScreen(
                preferredName = "Alan",
                themeMode = ThemeMode.LIGHT,
                defaultPriority = TaskPriority.HIGH,
                onNameChange = {},
                onThemeModeChange = {},
                onDefaultPriorityChange = {},
                onAuthSuccess = {},
                initialStep = 2,
                enableAutoSignIn = false
            )
        }
    }

    @Test
    fun shot06_estilo_oscuro() = capture("06_estilo_oscuro.png") {
        FichasTheme(darkTheme = true) {
            AuthScreen(
                preferredName = "Alan",
                themeMode = ThemeMode.DARK,
                defaultPriority = TaskPriority.HIGH,
                onNameChange = {},
                onThemeModeChange = {},
                onDefaultPriorityChange = {},
                onAuthSuccess = {},
                initialStep = 2,
                enableAutoSignIn = false
            )
        }
    }

    @Test
    fun shot07_google_signin_claro() = capture("07_google_signin_claro.png") {
        FichasTheme(darkTheme = false) {
            AuthScreen(
                preferredName = "Alan",
                themeMode = ThemeMode.LIGHT,
                defaultPriority = TaskPriority.HIGH,
                onNameChange = {},
                onThemeModeChange = {},
                onDefaultPriorityChange = {},
                onAuthSuccess = {},
                initialStep = 3,
                enableAutoSignIn = false
            )
        }
    }

    @Test
    fun shot08_google_signin_oscuro() = capture("08_google_signin_oscuro.png") {
        FichasTheme(darkTheme = true) {
            AuthScreen(
                preferredName = "Alan",
                themeMode = ThemeMode.DARK,
                defaultPriority = TaskPriority.HIGH,
                onNameChange = {},
                onThemeModeChange = {},
                onDefaultPriorityChange = {},
                onAuthSuccess = {},
                initialStep = 3,
                enableAutoSignIn = false
            )
        }
    }

    @Test
    fun shot09_fichas_hoy_claro() = capture("09_fichas_hoy_claro.png") {
        AppShell(darkTheme = false) {
            TodayScreen(
                tasksState = UiState.Success(tasks),
                selectedDateIso = today,
                showCompleted = true,
                userDisplayName = "Alan",
                userEmail = "alan@settle.app",
                onSelectDate = {},
                onNewTaskClick = {},
                onSeeAllClick = {},
                onProfileClick = {},
                onTaskClick = {},
                onToggleComplete = {},
                onDeleteTask = {}
            )
            FloatingPillBottomBar(
                selectedTab = FichasTab.TODAY,
                onSelectTab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    @Test
    fun shot10_fichas_hoy_oscuro() = capture("10_fichas_hoy_oscuro.png") {
        AppShell(darkTheme = true) {
            TodayScreen(
                tasksState = UiState.Success(tasks),
                selectedDateIso = today,
                showCompleted = true,
                userDisplayName = "Alan",
                userEmail = "alan@settle.app",
                onSelectDate = {},
                onNewTaskClick = {},
                onSeeAllClick = {},
                onProfileClick = {},
                onTaskClick = {},
                onToggleComplete = {},
                onDeleteTask = {}
            )
            FloatingPillBottomBar(
                selectedTab = FichasTab.TODAY,
                onSelectTab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    @Test
    fun shot11_listas_claro() = capture("11_listas_claro.png") {
        AppShell(darkTheme = false) {
            ListsScreen(
                tasksState = UiState.Success(tasks),
                availableLists = lists,
                selectedListId = "",
                selectedPriority = null,
                searchQuery = "",
                onSelectList = {},
                onSelectPriority = {},
                onSearchQueryChange = {},
                onCreateList = {},
                onDeleteList = {},
                onTaskClick = {},
                onToggleComplete = {},
                onDeleteTask = {},
                onNewTaskClick = {}
            )
            FloatingPillBottomBar(
                selectedTab = FichasTab.LISTS,
                onSelectTab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    @Test
    fun shot12_listas_oscuro() = capture("12_listas_oscuro.png") {
        AppShell(darkTheme = true) {
            ListsScreen(
                tasksState = UiState.Success(tasks),
                availableLists = lists,
                selectedListId = "",
                selectedPriority = null,
                searchQuery = "",
                onSelectList = {},
                onSelectPriority = {},
                onSearchQueryChange = {},
                onCreateList = {},
                onDeleteList = {},
                onTaskClick = {},
                onToggleComplete = {},
                onDeleteTask = {},
                onNewTaskClick = {}
            )
            FloatingPillBottomBar(
                selectedTab = FichasTab.LISTS,
                onSelectTab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    @Test
    fun shot13_resumen_claro() = capture("13_resumen_claro.png") {
        AppShell(darkTheme = false) {
            SummaryScreen(metrics = metrics, onPriorityClick = {})
            FloatingPillBottomBar(
                selectedTab = FichasTab.SUMMARY,
                onSelectTab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    @Test
    fun shot14_resumen_oscuro() = capture("14_resumen_oscuro.png") {
        AppShell(darkTheme = true) {
            SummaryScreen(metrics = metrics, onPriorityClick = {})
            FloatingPillBottomBar(
                selectedTab = FichasTab.SUMMARY,
                onSelectTab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    @Test
    fun shot15_ajustes_claro() = capture("15_ajustes_claro.png") {
        AppShell(darkTheme = false) {
            SettingsScreen(
                displayName = "Alan",
                email = "alan@settle.app",
                themeMode = ThemeMode.LIGHT,
                preferences = prefs,
                onUpdateDisplayName = {},
                onSelectThemeMode = {},
                onToggleShowCompleted = {},
                onSelectDefaultPriority = {},
                onSignOut = {}
            )
            FloatingPillBottomBar(
                selectedTab = FichasTab.SETTINGS,
                onSelectTab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    @Test
    fun shot16_ajustes_oscuro() = capture("16_ajustes_oscuro.png") {
        AppShell(darkTheme = true) {
            SettingsScreen(
                displayName = "Alan",
                email = "alan@settle.app",
                themeMode = ThemeMode.DARK,
                preferences = prefs,
                onUpdateDisplayName = {},
                onSelectThemeMode = {},
                onToggleShowCompleted = {},
                onSelectDefaultPriority = {},
                onSignOut = {}
            )
            FloatingPillBottomBar(
                selectedTab = FichasTab.SETTINGS,
                onSelectTab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    @Test
    fun shot17_detalle_ficha_claro() = capture("17_detalle_ficha_claro.png") {
        AppShell(darkTheme = false) {
            TodayScreen(
                tasksState = UiState.Success(tasks),
                selectedDateIso = today,
                showCompleted = true,
                userDisplayName = "Alan",
                userEmail = "alan@settle.app",
                onSelectDate = {},
                onNewTaskClick = {},
                onSeeAllClick = {},
                onProfileClick = {},
                onTaskClick = {},
                onToggleComplete = {},
                onDeleteTask = {}
            )
            FloatingPillBottomBar(
                selectedTab = FichasTab.TODAY,
                onSelectTab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            TaskDetailScreen(
                task = tasks.first(),
                onBack = {},
                onEditClick = {},
                onToggleComplete = {},
                onToggleSubtask = { _, _ -> },
                onAddSubtask = { _, _ -> },
                onRemoveSubtask = { _, _ -> },
                onDeleteTask = {}
            )
        }
    }

    @Test
    fun shot18_detalle_ficha_oscuro() = capture("18_detalle_ficha_oscuro.png") {
        AppShell(darkTheme = true) {
            TodayScreen(
                tasksState = UiState.Success(tasks),
                selectedDateIso = today,
                showCompleted = true,
                userDisplayName = "Alan",
                userEmail = "alan@settle.app",
                onSelectDate = {},
                onNewTaskClick = {},
                onSeeAllClick = {},
                onProfileClick = {},
                onTaskClick = {},
                onToggleComplete = {},
                onDeleteTask = {}
            )
            FloatingPillBottomBar(
                selectedTab = FichasTab.TODAY,
                onSelectTab = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            TaskDetailScreen(
                task = tasks.first(),
                onBack = {},
                onEditClick = {},
                onToggleComplete = {},
                onToggleSubtask = { _, _ -> },
                onAddSubtask = { _, _ -> },
                onRemoveSubtask = { _, _ -> },
                onDeleteTask = {}
            )
        }
    }

    @Test
    fun shot19_editor_ficha_claro() = capture("19_editor_ficha_claro.png", extraDelayMs = 800L) {
        AppShell(darkTheme = false) {
            TodayScreen(
                tasksState = UiState.Success(tasks),
                selectedDateIso = today,
                showCompleted = true,
                userDisplayName = "Alan",
                userEmail = "alan@settle.app",
                onSelectDate = {},
                onNewTaskClick = {},
                onSeeAllClick = {},
                onProfileClick = {},
                onTaskClick = {},
                onToggleComplete = {},
                onDeleteTask = {}
            )
            TaskEditorSheet(
                existingTask = tasks.first(),
                defaultPriority = TaskPriority.HIGH,
                availableLists = lists,
                isSaving = false,
                onDismiss = {},
                onSave = { _, _, _, _, _, _, _, _ -> }
            )
        }
    }

    @Test
    fun shot20_editor_ficha_oscuro() = capture("20_editor_ficha_oscuro.png", extraDelayMs = 800L) {
        AppShell(darkTheme = true) {
            TodayScreen(
                tasksState = UiState.Success(tasks),
                selectedDateIso = today,
                showCompleted = true,
                userDisplayName = "Alan",
                userEmail = "alan@settle.app",
                onSelectDate = {},
                onNewTaskClick = {},
                onSeeAllClick = {},
                onProfileClick = {},
                onTaskClick = {},
                onToggleComplete = {},
                onDeleteTask = {}
            )
            TaskEditorSheet(
                existingTask = tasks.first(),
                defaultPriority = TaskPriority.HIGH,
                availableLists = lists,
                isSaving = false,
                onDismiss = {},
                onSave = { _, _, _, _, _, _, _, _ -> }
            )
        }
    }

    @Test
    fun shot21_calendario_claro() = capture("21_calendario_claro.png", extraDelayMs = 800L) {
        AppShell(darkTheme = false) {
            val palette = LocalFichasPalette.current
            val dots = tasks
                .filter { !it.completed && it.dueDate.isNotBlank() }
                .groupBy { it.dueDate }
                .mapValues { (_, list) ->
                    list.minBy { it.priorityEnum.sortRank }.priorityEnum.surfaceTokens(palette).accent
                }
            TodayScreen(
                tasksState = UiState.Success(tasks),
                selectedDateIso = today,
                showCompleted = true,
                userDisplayName = "Alan",
                userEmail = "alan@settle.app",
                onSelectDate = {},
                onNewTaskClick = {},
                onNewTaskForDate = {},
                onSeeAllClick = {},
                onProfileClick = {},
                onTaskClick = {},
                onToggleComplete = {},
                onDeleteTask = {}
            )
            CalendarSheet(
                tasks = tasks,
                initialSelectedDateIso = today,
                dotsByDate = dots,
                onDismiss = {},
                onTaskClick = {},
                onToggleComplete = {},
                onNewTaskForDate = {}
            )
        }
    }

    @Test
    fun shot22_calendario_oscuro() = capture("22_calendario_oscuro.png", extraDelayMs = 800L) {
        AppShell(darkTheme = true) {
            val palette = LocalFichasPalette.current
            val dots = tasks
                .filter { !it.completed && it.dueDate.isNotBlank() }
                .groupBy { it.dueDate }
                .mapValues { (_, list) ->
                    list.minBy { it.priorityEnum.sortRank }.priorityEnum.surfaceTokens(palette).accent
                }
            TodayScreen(
                tasksState = UiState.Success(tasks),
                selectedDateIso = today,
                showCompleted = true,
                userDisplayName = "Alan",
                userEmail = "alan@settle.app",
                onSelectDate = {},
                onNewTaskClick = {},
                onNewTaskForDate = {},
                onSeeAllClick = {},
                onProfileClick = {},
                onTaskClick = {},
                onToggleComplete = {},
                onDeleteTask = {}
            )
            CalendarSheet(
                tasks = tasks,
                initialSelectedDateIso = today,
                dotsByDate = dots,
                onDismiss = {},
                onTaskClick = {},
                onToggleComplete = {},
                onNewTaskForDate = {}
            )
        }
    }
}
