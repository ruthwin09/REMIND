package com.todoapp.taskmaster.notification

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.firebase.auth.FirebaseAuth
import com.todoapp.taskmaster.data.model.Task
import com.todoapp.taskmaster.data.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(NotificationHelper.EXTRA_TASK_ID) ?: return
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TASK_TITLE) ?: "Task Reminder"
        val desc = intent.getStringExtra(NotificationHelper.EXTRA_TASK_DESC) ?: ""
        val priority = intent.getStringExtra(NotificationHelper.EXTRA_TASK_PRIORITY) ?: "MEDIUM"
        val category = intent.getStringExtra(NotificationHelper.EXTRA_TASK_CATEGORY) ?: "PERSONAL"
        val userId = intent.getStringExtra(NotificationHelper.EXTRA_USER_ID)
            ?: FirebaseAuth.getInstance().currentUser?.uid ?: ""

        when (intent.action) {
            NotificationHelper.ACTION_COMPLETE_TASK -> {
                // Cancel notification
                val notificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(taskId.hashCode())

                // Update Firestore asynchronously
                if (userId.isNotBlank()) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val repo = TaskRepository()
                            repo.toggleTaskStatus(userId, taskId, true)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            NotificationHelper.ACTION_SNOOZE_TASK -> {
                // Dismiss current notification
                val notificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(taskId.hashCode())

                // Schedule snooze alarm for 10 minutes from now
                val snoozedTime = System.currentTimeMillis() + (10 * 60 * 1000)
                val snoozedTask = Task(
                    id = taskId,
                    userId = userId,
                    title = title,
                    description = desc,
                    priority = priority,
                    category = category,
                    reminderTime = snoozedTime,
                    hasReminder = true,
                    isCompleted = false
                )
                NotificationHelper.scheduleTaskReminder(context, snoozedTask)
            }

            else -> {
                // Trigger the reminder notification
                NotificationHelper.showTaskNotification(
                    context = context,
                    taskId = taskId,
                    title = title,
                    description = desc,
                    priority = priority,
                    category = category,
                    userId = userId
                )
            }
        }
    }
}
