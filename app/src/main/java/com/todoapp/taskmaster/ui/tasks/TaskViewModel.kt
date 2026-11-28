package com.todoapp.taskmaster.ui.tasks

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.todoapp.taskmaster.data.model.Category
import com.todoapp.taskmaster.data.model.Priority
import com.todoapp.taskmaster.data.model.Task
import com.todoapp.taskmaster.data.repository.TaskRepository
import com.todoapp.taskmaster.notification.NotificationHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

enum class TaskFilterTab(val title: String) {
    ALL("All"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    COMPLETED("Done")
}

enum class TaskSortOption(val title: String) {
    DUE_DATE("Due Date"),
    PRIORITY("Priority"),
    NEWEST("Newest"),
    TITLE("A-Z")
}

data class TaskStats(
    val totalCount: Int = 0,
    val completedCount: Int = 0,
    val pendingCount: Int = 0,
    val completionPercentage: Int = 0,
    val highPriorityPending: Int = 0
)

class TaskViewModel(
    private val taskRepository: TaskRepository = TaskRepository()
) : ViewModel() {

    private val _userId = MutableStateFlow("")
    val userId: StateFlow<String> = _userId.asStateFlow()

    private val _rawTasks = MutableStateFlow<List<Task>>(emptyList())

    val searchQuery = MutableStateFlow("")
    val selectedTab = MutableStateFlow(TaskFilterTab.ALL)
    val selectedCategory = MutableStateFlow<Category?>(null)
    val sortOption = MutableStateFlow(TaskSortOption.DUE_DATE)

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Filtered & Sorted Tasks Stream
    val filteredTasks: StateFlow<List<Task>> = combine(
        _rawTasks,
        searchQuery,
        selectedTab,
        selectedCategory,
        sortOption
    ) { tasks, query, tab, cat, sort ->
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfToday = calendar.timeInMillis

        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        val endOfToday = calendar.timeInMillis

        // 1. Filter by Search Query
        var result = if (query.isBlank()) {
            tasks
        } else {
            tasks.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.description.contains(query, ignoreCase = true)
            }
        }

        // 2. Filter by Category
        if (cat != null) {
            result = result.filter { it.categoryEnum == cat }
        }

        // 3. Filter by Tab
        result = when (tab) {
            TaskFilterTab.ALL -> result
            TaskFilterTab.TODAY -> result.filter {
                it.dueDate in startOfToday..endOfToday
            }
            TaskFilterTab.UPCOMING -> result.filter {
                !it.isCompleted && it.dueDate > endOfToday
            }
            TaskFilterTab.COMPLETED -> result.filter { it.isCompleted }
        }

        // 4. Sort
        when (sort) {
            TaskSortOption.DUE_DATE -> result.sortedWith(
                compareBy<Task> { it.isCompleted }
                    .thenBy { if (it.dueDate == 0L) Long.MAX_VALUE else it.dueDate }
            )
            TaskSortOption.PRIORITY -> result.sortedWith(
                compareBy<Task> { it.isCompleted }
                    .thenByDescending { it.priorityEnum.level }
            )
            TaskSortOption.NEWEST -> result.sortedByDescending { it.createdAt }
            TaskSortOption.TITLE -> result.sortedBy { it.title.lowercase() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Statistics Stream
    val taskStats: StateFlow<TaskStats> = _rawTasks.map { tasks ->
        val total = tasks.size
        val completed = tasks.count { it.isCompleted }
        val pending = total - completed
        val percent = if (total > 0) (completed * 100) / total else 0
        val highPriority = tasks.count { !it.isCompleted && it.priorityEnum == Priority.HIGH }

        TaskStats(
            totalCount = total,
            completedCount = completed,
            pendingCount = pending,
            completionPercentage = percent,
            highPriorityPending = highPriority
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TaskStats())

    fun setUserId(uid: String) {
        if (_userId.value == uid && _rawTasks.value.isNotEmpty()) return
        _userId.value = uid
        if (uid.isNotBlank()) {
            observeTasks(uid)
        } else {
            _rawTasks.value = emptyList()
        }
    }

    private fun observeTasks(uid: String) {
        _isLoading.value = true
        viewModelScope.launch {
            taskRepository.getTasksFlow(uid)
                .catch { error ->
                    _errorMessage.value = error.localizedMessage
                    _isLoading.value = false
                }
                .collect { list ->
                    _rawTasks.value = list
                    _isLoading.value = false
                }
        }
    }

    fun addTask(context: Context, task: Task) {
        val uid = _userId.value
        if (uid.isBlank()) return

        viewModelScope.launch {
            val result = taskRepository.addTask(uid, task)
            result.onSuccess { docId ->
                if (task.hasReminder) {
                    val fullTask = task.copy(id = docId, userId = uid)
                    NotificationHelper.scheduleTaskReminder(context, fullTask)
                }
            }.onFailure { error ->
                _errorMessage.value = error.localizedMessage ?: "Failed to add task"
            }
        }
    }

    fun updateTask(context: Context, task: Task) {
        val uid = _userId.value
        if (uid.isBlank()) return

        viewModelScope.launch {
            val result = taskRepository.updateTask(uid, task)
            result.onSuccess {
                if (task.hasReminder && !task.isCompleted) {
                    NotificationHelper.scheduleTaskReminder(context, task)
                } else {
                    NotificationHelper.cancelTaskReminder(context, task.id)
                }
            }.onFailure { error ->
                _errorMessage.value = error.localizedMessage ?: "Failed to update task"
            }
        }
    }

    fun deleteTask(context: Context, taskId: String) {
        val uid = _userId.value
        if (uid.isBlank()) return

        NotificationHelper.cancelTaskReminder(context, taskId)
        viewModelScope.launch {
            val result = taskRepository.deleteTask(uid, taskId)
            result.onFailure { error ->
                _errorMessage.value = error.localizedMessage ?: "Failed to delete task"
            }
        }
    }

    fun toggleTaskCompletion(context: Context, task: Task) {
        val uid = _userId.value
        if (uid.isBlank()) return

        val newStatus = !task.isCompleted
        if (newStatus) {
            // Cancel alarm when completed
            NotificationHelper.cancelTaskReminder(context, task.id)
        } else if (task.hasReminder && task.reminderTime > System.currentTimeMillis()) {
            NotificationHelper.scheduleTaskReminder(context, task)
        }

        viewModelScope.launch {
            taskRepository.toggleTaskStatus(uid, task.id, newStatus)
        }
    }

    fun clearCompletedTasks(context: Context) {
        val uid = _userId.value
        if (uid.isBlank()) return

        viewModelScope.launch {
            taskRepository.deleteCompletedTasks(uid)
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
