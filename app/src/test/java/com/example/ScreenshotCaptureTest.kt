package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.Gravity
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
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
@Config(sdk = [30], qualifiers = "w412dp-h915dp-xhdpi")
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
    private val emptyDay = DateHelper.offsetDaysIso(5)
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

    private fun clickTag(tag: String) {
        composeRule.onNodeWithTag(tag, useUnmergedTree = false)
            .performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun capture(
        filename: String,
        extraDelayMs: Long = 0L,
        expectDialog: Boolean = false,
        skipIdleAfterInteract: Boolean = false,
        interact: (() -> Unit)? = null,
        content: @Composable () -> Unit
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent(content)
        composeRule.mainClock.advanceTimeBy(800L + extraDelayMs)
        composeRule.waitForIdle()
        val baseWindows = collectRootViews(composeRule.activity.window.decorView).size
        if (interact != null) {
            interact()
            if (skipIdleAfterInteract) {
                repeat(20) {
                    composeRule.runOnUiThread { ShadowLooper.idleMainLooper() }
                    composeRule.mainClock.advanceTimeByFrame()
                }
                composeRule.runOnUiThread { ShadowLooper.idleMainLooper() }
            } else {
                composeRule.runOnUiThread { ShadowLooper.idleMainLooper() }
                composeRule.mainClock.advanceTimeBy(500L)
                composeRule.runOnUiThread { ShadowLooper.idleMainLooper() }
                composeRule.waitForIdle()
            }
        }
        composeRule.runOnUiThread { ShadowLooper.idleMainLooper() }
        if (!skipIdleAfterInteract) {
            composeRule.waitForIdle()
        }

        val decorView = composeRule.activity.window.decorView
        val width = decorView.width.coerceAtLeast(1)
        val height = decorView.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val rootViews = collectRootViews(decorView)
        if (expectDialog) {
            check(rootViews.size > baseWindows) {
                "Expected dialog/overlay window for $filename (before=$baseWindows, after=${rootViews.size})"
            }
        }
        rootViews.forEach { view ->
            val lp = view.layoutParams as? WindowManager.LayoutParams
            if (lp != null && view !== decorView && (lp.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND) != 0) {
                canvas.drawColor(((lp.dimAmount.coerceIn(0f, 1f) * 255).toInt() shl 24))
            }
            val location = IntArray(2)
            view.getLocationOnScreen(location)
            var tx = location[0].toFloat()
            var ty = location[1].toFloat()
            if (view !== decorView && location[0] == 0 && location[1] == 0 &&
                (view.width < width || view.height < height)
            ) {
                val gravity = if (lp != null && lp.gravity != Gravity.NO_GRAVITY) lp.gravity else Gravity.CENTER
                val horiz = gravity and Gravity.HORIZONTAL_GRAVITY_MASK
                val vert = gravity and Gravity.VERTICAL_GRAVITY_MASK
                tx = when (horiz) {
                    Gravity.CENTER_HORIZONTAL -> (width - view.width) / 2f
                    Gravity.RIGHT, Gravity.END -> (width - view.width).toFloat()
                    else -> if (view.width < width) (width - view.width) / 2f else 0f
                }
                ty = when (vert) {
                    Gravity.CENTER_VERTICAL -> (height - view.height) / 2f
                    Gravity.BOTTOM -> (height - view.height).toFloat()
                    else -> if (view.height < height) (height - view.height) / 2f else 0f
                }
            }
            val saveCount = canvas.save()
            canvas.translate(tx, ty)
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

    @Composable
    private fun TodayContent(taskList: List<TaskItem> = tasks, dateIso: String = today) {
        TodayScreen(
            tasksState = UiState.Success(taskList),
            selectedDateIso = dateIso,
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
    }

    @Composable
    private fun ListsContent(
        selectedListId: String = "",
        selectedPriority: TaskPriority? = null,
        searchQuery: String = ""
    ) {
        ListsScreen(
            tasksState = UiState.Success(tasks),
            availableLists = lists,
            selectedListId = selectedListId,
            selectedPriority = selectedPriority,
            searchQuery = searchQuery,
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
    }

    @Composable
    private fun SettingsContent(darkTheme: Boolean) {
        SettingsScreen(
            displayName = "Alan",
            email = "alan@settle.app",
            themeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
            preferences = prefs,
            onUpdateDisplayName = {},
            onSelectThemeMode = {},
            onToggleShowCompleted = {},
            onSelectDefaultPriority = {},
            onSignOut = {}
        )
    }

    @Composable
    private fun DetailOverlay(darkTheme: Boolean) {
        AppShell(darkTheme = darkTheme) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 0.95f
                        scaleY = 0.95f
                    }
                    .clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                TodayContent()
            }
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

    @Composable
    private fun AuthPair(step: Int, darkTheme: Boolean, mode: ThemeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT, name: String = "Alan") {
        FichasTheme(darkTheme = darkTheme) {
            AuthScreen(
                preferredName = name,
                themeMode = mode,
                defaultPriority = TaskPriority.MEDIUM,
                onNameChange = {},
                onThemeModeChange = {},
                onDefaultPriorityChange = {},
                onAuthSuccess = {},
                initialStep = step,
                enableAutoSignIn = false
            )
        }
    }

    @Composable
    private fun CalendarOverlay(darkTheme: Boolean, dateIso: String) {
        AppShell(darkTheme = darkTheme) {
            val palette = LocalFichasPalette.current
            val dots = tasks
                .filter { !it.completed && it.dueDate.isNotBlank() }
                .groupBy { it.dueDate }
                .mapValues { (_, list) ->
                    list.minBy { it.priorityEnum.sortRank }.priorityEnum.surfaceTokens(palette).accent
                }
            TodayContent()
            CalendarSheet(
                tasks = tasks,
                initialSelectedDateIso = dateIso,
                dotsByDate = dots,
                onDismiss = {},
                onTaskClick = {},
                onToggleComplete = {},
                onNewTaskForDate = {}
            )
        }
    }

    // --- 01-10: Onboarding ---
    @Test fun shot01_bienvenida_claro() = capture("01_bienvenida_claro.png") { AuthPair(0, false, name = "") }
    @Test fun shot02_bienvenida_oscuro() = capture("02_bienvenida_oscuro.png") { AuthPair(0, true, name = "") }
    @Test fun shot03_nombre_claro() = capture("03_nombre_claro.png") { AuthPair(1, false) }
    @Test fun shot04_nombre_oscuro() = capture("04_nombre_oscuro.png") { AuthPair(1, true) }
    @Test fun shot05_estilo_auto_claro() = capture("05_estilo_auto_claro.png") { AuthPair(2, false, ThemeMode.SYSTEM) }
    @Test fun shot06_estilo_auto_oscuro() = capture("06_estilo_auto_oscuro.png") { AuthPair(2, true, ThemeMode.SYSTEM) }
    @Test fun shot07_estilo_claro() = capture("07_estilo_claro.png") { AuthPair(2, false, ThemeMode.LIGHT) }
    @Test fun shot08_estilo_oscuro() = capture("08_estilo_oscuro.png") { AuthPair(2, true, ThemeMode.DARK) }
    @Test fun shot09_google_signin_claro() = capture("09_google_signin_claro.png") { AuthPair(3, false) }
    @Test fun shot10_google_signin_oscuro() = capture("10_google_signin_oscuro.png") { AuthPair(3, true) }

    // --- 11-20: Hoy + Empty + Undo Snackbar + Calendar ---
    @Test fun shot11_hoy_claro() = capture("11_hoy_claro.png") {
        AppShell(false) {
            TodayContent()
            FloatingPillBottomBar(FichasTab.TODAY, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot12_hoy_oscuro() = capture("12_hoy_oscuro.png") {
        AppShell(true) {
            TodayContent()
            FloatingPillBottomBar(FichasTab.TODAY, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot13_hoy_vacio_claro() = capture("13_hoy_vacio_claro.png") {
        AppShell(false) {
            TodayContent(taskList = emptyList())
            FloatingPillBottomBar(FichasTab.TODAY, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot14_hoy_vacio_oscuro() = capture("14_hoy_vacio_oscuro.png") {
        AppShell(true) {
            TodayContent(taskList = emptyList())
            FloatingPillBottomBar(FichasTab.TODAY, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot15_hoy_snackbar_deshacer_claro() = capture("15_hoy_snackbar_deshacer_claro.png") {
        val hostState = remember { SnackbarHostState() }
        LaunchedEffect(Unit) {
            hostState.showSnackbar("Ficha completada", actionLabel = "Deshacer", duration = SnackbarDuration.Indefinite)
        }
        AppShell(false) {
            TodayContent()
            FloatingPillBottomBar(FichasTab.TODAY, {}, Modifier.align(Alignment.BottomCenter))
            SnackbarHost(hostState, Modifier.align(Alignment.BottomCenter).padding(bottom = 92.dp))
        }
    }
    @Test fun shot16_hoy_snackbar_deshacer_oscuro() = capture("16_hoy_snackbar_deshacer_oscuro.png") {
        val hostState = remember { SnackbarHostState() }
        LaunchedEffect(Unit) {
            hostState.showSnackbar("Ficha completada", actionLabel = "Deshacer", duration = SnackbarDuration.Indefinite)
        }
        AppShell(true) {
            TodayContent()
            FloatingPillBottomBar(FichasTab.TODAY, {}, Modifier.align(Alignment.BottomCenter))
            SnackbarHost(hostState, Modifier.align(Alignment.BottomCenter).padding(bottom = 92.dp))
        }
    }
    @Test fun shot17_calendario_claro() = capture("17_calendario_claro.png", extraDelayMs = 800L) { CalendarOverlay(false, today) }
    @Test fun shot18_calendario_oscuro() = capture("18_calendario_oscuro.png", extraDelayMs = 800L) { CalendarOverlay(true, today) }
    @Test fun shot19_calendario_dia_vacio_claro() = capture("19_calendario_dia_vacio_claro.png", extraDelayMs = 800L) { CalendarOverlay(false, emptyDay) }
    @Test fun shot20_calendario_dia_vacio_oscuro() = capture("20_calendario_dia_vacio_oscuro.png", extraDelayMs = 800L) { CalendarOverlay(true, emptyDay) }

    // --- 21-32: Listas (Folders, Folder Tasks, Priority Filter, Empty Search, Dialogs) ---
    @Test fun shot21_listas_carpetas_claro() = capture("21_listas_carpetas_claro.png") {
        AppShell(false) {
            ListsContent()
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot22_listas_carpetas_oscuro() = capture("22_listas_carpetas_oscuro.png") {
        AppShell(true) {
            ListsContent()
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot23_listas_carpeta_abierta_claro() = capture("23_listas_carpeta_abierta_claro.png") {
        AppShell(false) {
            ListsContent(selectedListId = "personal")
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot24_listas_carpeta_abierta_oscuro() = capture("24_listas_carpeta_abierta_oscuro.png") {
        AppShell(true) {
            ListsContent(selectedListId = "personal")
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot25_listas_filtro_prioridad_claro() = capture("25_listas_filtro_prioridad_claro.png") {
        AppShell(false) {
            ListsContent(selectedPriority = TaskPriority.HIGH)
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot26_listas_filtro_prioridad_oscuro() = capture("26_listas_filtro_prioridad_oscuro.png") {
        AppShell(true) {
            ListsContent(selectedPriority = TaskPriority.HIGH)
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot27_listas_busqueda_vacia_claro() = capture("27_listas_busqueda_vacia_claro.png") {
        AppShell(false) {
            ListsContent(searchQuery = "zzzzz")
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot28_listas_busqueda_vacia_oscuro() = capture("28_listas_busqueda_vacia_oscuro.png") {
        AppShell(true) {
            ListsContent(searchQuery = "zzzzz")
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot29_listas_dialogo_nueva_lista_claro() = capture(
        "29_listas_dialogo_nueva_lista_claro.png",
        expectDialog = true,
        skipIdleAfterInteract = true,
        interact = { clickTag("new_list_button") }
    ) {
        AppShell(false) {
            ListsContent()
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot30_listas_dialogo_nueva_lista_oscuro() = capture(
        "30_listas_dialogo_nueva_lista_oscuro.png",
        expectDialog = true,
        skipIdleAfterInteract = true,
        interact = { clickTag("new_list_button") }
    ) {
        AppShell(true) {
            ListsContent()
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot31_listas_dialogo_filtro_claro() = capture(
        "31_listas_dialogo_filtro_claro.png",
        expectDialog = true,
        interact = { clickTag("lists_filter_button") }
    ) {
        AppShell(false) {
            ListsContent()
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot32_listas_dialogo_filtro_oscuro() = capture(
        "32_listas_dialogo_filtro_oscuro.png",
        expectDialog = true,
        interact = { clickTag("lists_filter_button") }
    ) {
        AppShell(true) {
            ListsContent()
            FloatingPillBottomBar(FichasTab.LISTS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }

    // --- 33-34: Resumen ---
    @Test fun shot33_resumen_claro() = capture("33_resumen_claro.png") {
        AppShell(false) {
            SummaryScreen(metrics = metrics, onPriorityClick = {})
            FloatingPillBottomBar(FichasTab.SUMMARY, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot34_resumen_oscuro() = capture("34_resumen_oscuro.png") {
        AppShell(true) {
            SummaryScreen(metrics = metrics, onPriorityClick = {})
            FloatingPillBottomBar(FichasTab.SUMMARY, {}, Modifier.align(Alignment.BottomCenter))
        }
    }

    // --- 35-40: Ajustes + Dialogs ---
    @Test fun shot35_ajustes_claro() = capture("35_ajustes_claro.png") {
        AppShell(false) {
            SettingsContent(false)
            FloatingPillBottomBar(FichasTab.SETTINGS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot36_ajustes_oscuro() = capture("36_ajustes_oscuro.png") {
        AppShell(true) {
            SettingsContent(true)
            FloatingPillBottomBar(FichasTab.SETTINGS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot37_ajustes_dialogo_nombre_claro() = capture(
        "37_ajustes_dialogo_nombre_claro.png",
        expectDialog = true,
        skipIdleAfterInteract = true,
        interact = { clickTag("settings_edit_name_button") }
    ) {
        AppShell(false) {
            SettingsContent(false)
            FloatingPillBottomBar(FichasTab.SETTINGS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot38_ajustes_dialogo_nombre_oscuro() = capture(
        "38_ajustes_dialogo_nombre_oscuro.png",
        expectDialog = true,
        skipIdleAfterInteract = true,
        interact = { clickTag("settings_edit_name_button") }
    ) {
        AppShell(true) {
            SettingsContent(true)
            FloatingPillBottomBar(FichasTab.SETTINGS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot39_ajustes_dialogo_prioridad_claro() = capture(
        "39_ajustes_dialogo_prioridad_claro.png",
        expectDialog = true,
        interact = { clickTag("settings_default_priority_row") }
    ) {
        AppShell(false) {
            SettingsContent(false)
            FloatingPillBottomBar(FichasTab.SETTINGS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
    @Test fun shot40_ajustes_dialogo_prioridad_oscuro() = capture(
        "40_ajustes_dialogo_prioridad_oscuro.png",
        expectDialog = true,
        interact = { clickTag("settings_default_priority_row") }
    ) {
        AppShell(true) {
            SettingsContent(true)
            FloatingPillBottomBar(FichasTab.SETTINGS, {}, Modifier.align(Alignment.BottomCenter))
        }
    }

    // --- 41-44: Detalle ficha + Delete Confirm ---
    @Test fun shot41_detalle_ficha_claro() = capture("41_detalle_ficha_claro.png") { DetailOverlay(false) }
    @Test fun shot42_detalle_ficha_oscuro() = capture("42_detalle_ficha_oscuro.png") { DetailOverlay(true) }
    @Test fun shot43_detalle_confirmar_borrar_claro() = capture(
        "43_detalle_confirmar_borrar_claro.png",
        expectDialog = true,
        interact = { clickTag("detail_delete_button") }
    ) { DetailOverlay(false) }
    @Test fun shot44_detalle_confirmar_borrar_oscuro() = capture(
        "44_detalle_confirmar_borrar_oscuro.png",
        expectDialog = true,
        interact = { clickTag("detail_delete_button") }
    ) { DetailOverlay(true) }

    // --- 45-50: Editor ficha (New, Edit, List Picker) ---
    @Test fun shot45_editor_nueva_ficha_claro() = capture("45_editor_nueva_ficha_claro.png", extraDelayMs = 800L) {
        AppShell(false) {
            TodayContent()
            TaskEditorSheet(
                existingTask = null,
                defaultPriority = TaskPriority.MEDIUM,
                availableLists = lists,
                isSaving = false,
                initialDueDate = today,
                onDismiss = {},
                onSave = { _, _, _, _, _, _, _, _, _ -> }
            )
        }
    }
    @Test fun shot46_editor_nueva_ficha_oscuro() = capture("46_editor_nueva_ficha_oscuro.png", extraDelayMs = 800L) {
        AppShell(true) {
            TodayContent()
            TaskEditorSheet(
                existingTask = null,
                defaultPriority = TaskPriority.MEDIUM,
                availableLists = lists,
                isSaving = false,
                initialDueDate = today,
                onDismiss = {},
                onSave = { _, _, _, _, _, _, _, _, _ -> }
            )
        }
    }
    @Test fun shot47_editor_editar_ficha_claro() = capture("47_editor_editar_ficha_claro.png", extraDelayMs = 800L) {
        AppShell(false) {
            TodayContent()
            TaskEditorSheet(
                existingTask = tasks.first(),
                defaultPriority = TaskPriority.HIGH,
                availableLists = lists,
                isSaving = false,
                onDismiss = {},
                onSave = { _, _, _, _, _, _, _, _, _ -> }
            )
        }
    }
    @Test fun shot48_editor_editar_ficha_oscuro() = capture("48_editor_editar_ficha_oscuro.png", extraDelayMs = 800L) {
        AppShell(true) {
            TodayContent()
            TaskEditorSheet(
                existingTask = tasks.first(),
                defaultPriority = TaskPriority.HIGH,
                availableLists = lists,
                isSaving = false,
                onDismiss = {},
                onSave = { _, _, _, _, _, _, _, _, _ -> }
            )
        }
    }
    @Test fun shot49_editor_selector_lista_claro() = capture(
        "49_editor_selector_lista_claro.png",
        extraDelayMs = 800L,
        expectDialog = true,
        interact = { clickTag("editor_list_row") }
    ) {
        AppShell(false) {
            TodayContent()
            TaskEditorSheet(
                existingTask = tasks.first(),
                defaultPriority = TaskPriority.HIGH,
                availableLists = lists,
                isSaving = false,
                onDismiss = {},
                onSave = { _, _, _, _, _, _, _, _, _ -> }
            )
        }
    }
    @Test fun shot50_editor_selector_lista_oscuro() = capture(
        "50_editor_selector_lista_oscuro.png",
        extraDelayMs = 800L,
        expectDialog = true,
        interact = { clickTag("editor_list_row") }
    ) {
        AppShell(true) {
            TodayContent()
            TaskEditorSheet(
                existingTask = tasks.first(),
                defaultPriority = TaskPriority.HIGH,
                availableLists = lists,
                isSaving = false,
                onDismiss = {},
                onSave = { _, _, _, _, _, _, _, _, _ -> }
            )
        }
    }
    @Test fun shot51_editor_selector_repetir_claro() = capture(
        "51_editor_selector_repetir_claro.png",
        extraDelayMs = 800L,
        expectDialog = true,
        interact = { clickTag("editor_repeat_row") }
    ) {
        AppShell(false) {
            TodayContent()
            TaskEditorSheet(
                existingTask = tasks.first(),
                defaultPriority = TaskPriority.HIGH,
                availableLists = lists,
                isSaving = false,
                onDismiss = {},
                onSave = { _, _, _, _, _, _, _, _, _ -> }
            )
        }
    }
    @Test fun shot52_editor_selector_repetir_oscuro() = capture(
        "52_editor_selector_repetir_oscuro.png",
        extraDelayMs = 800L,
        expectDialog = true,
        interact = { clickTag("editor_repeat_row") }
    ) {
        AppShell(true) {
            TodayContent()
            TaskEditorSheet(
                existingTask = tasks.first(),
                defaultPriority = TaskPriority.HIGH,
                availableLists = lists,
                isSaving = false,
                onDismiss = {},
                onSave = { _, _, _, _, _, _, _, _, _ -> }
            )
        }
    }
}
