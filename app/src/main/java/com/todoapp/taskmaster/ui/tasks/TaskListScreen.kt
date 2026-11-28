package com.todoapp.taskmaster.ui.tasks

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseUser
import com.todoapp.taskmaster.data.model.Category
import com.todoapp.taskmaster.data.model.Priority
import com.todoapp.taskmaster.data.model.Task
import com.todoapp.taskmaster.notification.NotificationHelper
import com.todoapp.taskmaster.ui.components.NotificationPermissionCard
import com.todoapp.taskmaster.ui.theme.PrimaryIndigo
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    currentUser: FirebaseUser?,
    taskViewModel: TaskViewModel,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val filteredTasks by taskViewModel.filteredTasks.collectAsState()
    val stats by taskViewModel.taskStats.collectAsState()
    val isLoading by taskViewModel.isLoading.collectAsState()
    val errorMessage by taskViewModel.errorMessage.collectAsState()

    val searchQuery by taskViewModel.searchQuery.collectAsState()
    val selectedTab by taskViewModel.selectedTab.collectAsState()
    val selectedCategory by taskViewModel.selectedCategory.collectAsState()
    val sortOption by taskViewModel.sortOption.collectAsState()

    var showAddEditSheet by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<Task?>(null) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showClearCompletedDialog by remember { mutableStateOf(false) }
    var dismissPermissionCard by remember { mutableStateOf(false) }

    // Update user id in viewModel
    LaunchedEffect(currentUser) {
        taskViewModel.setUserId(currentUser?.uid ?: "")
    }

    // Display error snackbar if any
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            taskViewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PrimaryIndigo),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "TaskMaster",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val userLabel = when {
                                currentUser == null -> "Guest"
                                currentUser.isAnonymous -> "Guest User"
                                !currentUser.displayName.isNullOrBlank() -> currentUser.displayName!!
                                !currentUser.email.isNullOrBlank() -> currentUser.email!!
                                else -> "My Account"
                            }
                            Text(
                                text = userLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    // Test notification button
                    IconButton(
                        onClick = {
                            NotificationHelper.showTaskNotification(
                                context = context,
                                taskId = "sample_test_task",
                                title = "Test Notification Received! 🚀",
                                description = "Your TaskMaster notifications are working perfectly.",
                                priority = Priority.HIGH.name,
                                category = Category.URGENT.name,
                                userId = currentUser?.uid ?: ""
                            )
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Test notification sent! Check status bar.")
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = "Test Notification",
                            tint = PrimaryIndigo
                        )
                    }

                    // Clear completed tasks button
                    if (stats.completedCount > 0) {
                        IconButton(onClick = { showClearCompletedDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "Clear completed",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Sign out button
                    IconButton(onClick = { showSignOutDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = "Sign out",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    taskToEdit = null
                    showAddEditSheet = true
                },
                containerColor = PrimaryIndigo,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add New Task",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Notification Permission Banner if needed
                if (!hasNotificationPermission && !dismissPermissionCard) {
                    item {
                        NotificationPermissionCard(
                            onDismiss = { dismissPermissionCard = true },
                            onRequestPermission = onRequestNotificationPermission
                        )
                    }
                }

                // 2. Stats Dashboard Card
                item {
                    TaskStatsCard(stats = stats)
                }

                // 3. Search and Filters
                item {
                    TaskFilterSortBar(
                        searchQuery = searchQuery,
                        onSearchQueryChange = { taskViewModel.searchQuery.value = it },
                        selectedTab = selectedTab,
                        onTabSelected = { taskViewModel.selectedTab.value = it },
                        selectedCategory = selectedCategory,
                        onCategorySelected = { taskViewModel.selectedCategory.value = it },
                        sortOption = sortOption,
                        onSortOptionSelected = { taskViewModel.sortOption.value = it }
                    )
                }

                // 4. Loading state indicator
                if (isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = PrimaryIndigo)
                        }
                    }
                } else if (filteredTasks.isEmpty()) {
                    // Empty State
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryIndigo.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = PrimaryIndigo,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = if (searchQuery.isNotBlank() || selectedCategory != null)
                                        "No tasks match your filter"
                                    else if (selectedTab == TaskFilterTab.COMPLETED)
                                        "No completed tasks yet"
                                    else
                                        "No tasks yet! Tap + to create one",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Organize your workflow & boost productivity",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                } else {
                    // List of Tasks
                    items(
                        items = filteredTasks,
                        key = { it.id }
                    ) { task ->
                        TaskItem(
                            task = task,
                            onToggleCompletion = {
                                taskViewModel.toggleTaskCompletion(context, task)
                            },
                            onEdit = {
                                taskToEdit = task
                                showAddEditSheet = true
                            },
                            onDelete = {
                                taskViewModel.deleteTask(context, task.id)
                                coroutineScope.launch {
                                    val snackbarResult = snackbarHostState.showSnackbar(
                                        message = "Task deleted",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                                        taskViewModel.addTask(context, task)
                                    }
                                }
                            }
                        )
                    }
                }

                // Bottom padding spacer for FloatingActionButton
                item {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    // Add / Edit Task Modal Bottom Sheet
    if (showAddEditSheet) {
        AddEditTaskSheet(
            initialTask = taskToEdit,
            onDismiss = {
                showAddEditSheet = false
                taskToEdit = null
            },
            onSaveTask = { task ->
                if (taskToEdit != null) {
                    taskViewModel.updateTask(context, task)
                } else {
                    taskViewModel.addTask(context, task)
                }
                showAddEditSheet = false
                taskToEdit = null
            }
        )
    }

    // Sign Out Confirmation Dialog
    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign Out") },
            text = { Text("Are you sure you want to sign out of TaskMaster?") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Clear Completed Confirmation Dialog
    if (showClearCompletedDialog) {
        AlertDialog(
            onDismissRequest = { showClearCompletedDialog = false },
            title = { Text("Clear Completed Tasks") },
            text = { Text("Are you sure you want to permanently delete all completed tasks?") },
            confirmButton = {
                Button(
                    onClick = {
                        taskViewModel.clearCompletedTasks(context)
                        showClearCompletedDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCompletedDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
