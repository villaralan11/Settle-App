package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.UUID

class FichasRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para sincronizar tus fichas.")
    }

    private fun tasksCollection(uid: String) =
        db.collection("users").document(uid).collection("tasks")

    private fun listsCollection(uid: String) =
        db.collection("users").document(uid).collection("lists")

    private fun prefsDocument(uid: String) =
        db.collection("users").document(uid).collection("preferences").document("settings")

    fun observeTasks(userId: String): Flow<List<TaskItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/tasks"
        emitAll(
            tasksCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> doc.toTaskItem() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLists(userId: String): Flow<List<TaskList>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/lists"
        emitAll(
            listsCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TaskList::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePreferences(userId: String): Flow<UserPreferences> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/preferences/settings"
        emitAll(
            prefsDocument(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        UserPreferences(userId = userId)
                    } else {
                        snapshot.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserPreferences(userId = userId)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    private fun DocumentSnapshot.toTaskItem(): TaskItem? {
        val data = data ?: return null
        val rawSubtasks = data["subtasks"] as? List<*>
        val parsedSubtasks = rawSubtasks.orEmpty().mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val title = (map["title"] as? String).orEmpty().trim()
            if (title.isEmpty()) return@mapNotNull null
            val id = (map["id"] as? String).orEmpty().ifBlank {
                UUID.randomUUID().toString().replace("-", "").take(12)
            }
            val done = (map["done"] as? Boolean) ?: false
            SubtaskItem(id = id, title = title, done = done)
        }
        return TaskItem(
            id = id,
            userId = (data["userId"] as? String).orEmpty(),
            title = (data["title"] as? String).orEmpty(),
            notes = (data["notes"] as? String).orEmpty(),
            priority = TaskPriority.fromRaw(data["priority"] as? String).name,
            completed = (data["completed"] as? Boolean) ?: false,
            listId = (data["listId"] as? String).orEmpty().ifBlank { TaskItem.DEFAULT_LIST_ID },
            listName = (data["listName"] as? String).orEmpty().ifBlank { TaskItem.DEFAULT_LIST_NAME },
            dueDate = (data["dueDate"] as? String).orEmpty(),
            dueTime = (data["dueTime"] as? String).orEmpty(),
            subtasks = parsedSubtasks,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun sanitizeDate(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) trimmed else ""
    }

    private fun sanitizeTime(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.matches(Regex("^\\d{2}:\\d{2}$"))) trimmed else ""
    }

    fun createTask(
        title: String,
        notes: String,
        priority: TaskPriority,
        listId: String,
        listName: String,
        dueDate: String,
        dueTime: String,
        subtasks: List<SubtaskItem>,
        onServerError: (Exception) -> Unit = {}
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(TaskItem.MAX_TITLE_LENGTH)
            require(cleanTitle.isNotEmpty()) { "El título no puede estar vacío." }
            val cleanNotes = notes.trim().take(TaskItem.MAX_NOTES_LENGTH)
            val cleanListId = listId.trim().ifBlank { TaskItem.DEFAULT_LIST_ID }.take(128)
            val cleanListName = listName.trim().ifBlank { TaskItem.DEFAULT_LIST_NAME }
                .take(TaskItem.MAX_LIST_NAME_LENGTH)
            val cleanSubtasks = subtasks
                .filter { it.title.isNotBlank() }
                .take(TaskItem.MAX_SUBTASKS)
                .map { it.toMap() }

            val docRef = tasksCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "notes" to cleanNotes,
                "priority" to priority.name,
                "completed" to false,
                "listId" to cleanListId,
                "listName" to cleanListName,
                "dueDate" to sanitizeDate(dueDate),
                "dueTime" to sanitizeTime(dueTime),
                "subtasks" to cleanSubtasks,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.CREATE, docPath)
                onServerError(e)
            }
            Result.success(docRef.id)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun updateTask(
        taskId: String,
        title: String,
        notes: String,
        priority: TaskPriority,
        completed: Boolean,
        listId: String,
        listName: String,
        dueDate: String,
        dueTime: String,
        subtasks: List<SubtaskItem>,
        onServerError: (Exception) -> Unit = {}
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            val cleanTitle = title.trim().take(TaskItem.MAX_TITLE_LENGTH)
            require(cleanTitle.isNotEmpty()) { "El título no puede estar vacío." }
            val cleanNotes = notes.trim().take(TaskItem.MAX_NOTES_LENGTH)
            val cleanListId = listId.trim().ifBlank { TaskItem.DEFAULT_LIST_ID }.take(128)
            val cleanListName = listName.trim().ifBlank { TaskItem.DEFAULT_LIST_NAME }
                .take(TaskItem.MAX_LIST_NAME_LENGTH)
            val cleanSubtasks = subtasks
                .filter { it.title.isNotBlank() }
                .take(TaskItem.MAX_SUBTASKS)
                .map { it.toMap() }

            val docRef = tasksCollection(uid).document(taskId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "notes" to cleanNotes,
                    "priority" to priority.name,
                    "completed" to completed,
                    "listId" to cleanListId,
                    "listName" to cleanListName,
                    "dueDate" to sanitizeDate(dueDate),
                    "dueTime" to sanitizeTime(dueTime),
                    "subtasks" to cleanSubtasks,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, docPath)
                onServerError(e)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun toggleTaskCompleted(
        taskId: String,
        completed: Boolean,
        onServerError: (Exception) -> Unit = {}
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            val docRef = tasksCollection(uid).document(taskId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, docPath)
                onServerError(e)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun updateSubtasks(
        taskId: String,
        subtasks: List<SubtaskItem>,
        onServerError: (Exception) -> Unit = {}
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            val cleanSubtasks = subtasks
                .filter { it.title.isNotBlank() }
                .take(TaskItem.MAX_SUBTASKS)
                .map { it.toMap() }
            val docRef = tasksCollection(uid).document(taskId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "subtasks" to cleanSubtasks,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, docPath)
                onServerError(e)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun deleteTask(
        taskId: String,
        onServerError: (Exception) -> Unit = {}
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            val docRef = tasksCollection(uid).document(taskId)
            docPath = docRef.path
            docRef.delete().addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.DELETE, docPath)
                onServerError(e)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun restoreTask(
        task: TaskItem,
        onServerError: (Exception) -> Unit = {}
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/${task.id}"
        return try {
            val uid = requireUserId()
            require(task.id.isNotBlank()) { "Task ID must not be blank" }
            val cleanTitle = task.title.trim().take(TaskItem.MAX_TITLE_LENGTH)
            require(cleanTitle.isNotEmpty()) { "El título no puede estar vacío." }
            val cleanNotes = task.notes.trim().take(TaskItem.MAX_NOTES_LENGTH)
            val cleanListId = task.listId.trim().ifBlank { TaskItem.DEFAULT_LIST_ID }.take(128)
            val cleanListName = task.listName.trim().ifBlank { TaskItem.DEFAULT_LIST_NAME }
                .take(TaskItem.MAX_LIST_NAME_LENGTH)
            val cleanSubtasks = task.subtasks
                .filter { it.title.isNotBlank() }
                .take(TaskItem.MAX_SUBTASKS)
                .map { it.toMap() }

            val docRef = tasksCollection(uid).document(task.id)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "notes" to cleanNotes,
                "priority" to task.priorityEnum.name,
                "completed" to task.completed,
                "listId" to cleanListId,
                "listName" to cleanListName,
                "dueDate" to sanitizeDate(task.dueDate),
                "dueTime" to sanitizeTime(task.dueTime),
                "subtasks" to cleanSubtasks,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.CREATE, docPath)
                onServerError(e)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun createList(
        name: String,
        sortOrder: Long,
        onServerError: (Exception) -> Unit = {}
    ): Result<TaskList> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lists"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(TaskItem.MAX_LIST_NAME_LENGTH)
            require(cleanName.isNotEmpty()) { "El nombre de la lista no puede estar vacío." }
            val slugBase = cleanName.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "lista" }
                .take(24)
            val safeId = "${slugBase}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
            val docRef = listsCollection(uid).document(safeId)
            docPath = docRef.path
            val safeOrder = sortOrder.coerceIn(0L, 10000L)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "sortOrder" to safeOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.CREATE, docPath)
                onServerError(e)
            }
            Result.success(TaskList(id = safeId, userId = uid, name = cleanName, sortOrder = safeOrder))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun deleteListAndReassignTasks(
        listId: String,
        tasksInList: List<TaskItem>,
        onServerError: (Exception) -> Unit = {}
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lists/$listId"
        return try {
            val uid = requireUserId()
            require(listId.isNotBlank() && listId != TaskItem.DEFAULT_LIST_ID) {
                "No se puede eliminar la lista principal."
            }
            val batch = db.batch()
            tasksInList.forEach { task ->
                if (task.id.isNotBlank()) {
                    batch.update(
                        tasksCollection(uid).document(task.id),
                        mapOf(
                            "listId" to TaskItem.DEFAULT_LIST_ID,
                            "listName" to TaskItem.DEFAULT_LIST_NAME,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            val listRef = listsCollection(uid).document(listId)
            docPath = listRef.path
            batch.delete(listRef)
            batch.commit().addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.DELETE, docPath)
                onServerError(e)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(showCompleted: Boolean, defaultPriority: TaskPriority): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/preferences/settings"
        return try {
            val uid = requireUserId()
            val docRef = prefsDocument(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "showCompleted" to showCompleted,
                        "defaultPriority" to defaultPriority.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "showCompleted" to showCompleted,
                        "defaultPriority" to defaultPriority.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
