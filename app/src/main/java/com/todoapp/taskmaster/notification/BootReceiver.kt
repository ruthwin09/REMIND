package com.todoapp.taskmaster.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.todoapp.taskmaster.data.model.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val user = FirebaseAuth.getInstance().currentUser ?: return
            val pendingResult = goAsync()

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val firestore = FirebaseFirestore.getInstance()
                    val snapshot = firestore.collection("users")
                        .document(user.uid)
                        .collection("tasks")
                        .whereEqualTo("isCompleted", false)
                        .whereEqualTo("hasReminder", true)
                        .get()
                        .await()

                    val now = System.currentTimeMillis()
                    for (doc in snapshot.documents) {
                        val task = doc.toObject(Task::class.java)?.copy(id = doc.id)
                        if (task != null && task.reminderTime > now) {
                            NotificationHelper.scheduleTaskReminder(context, task)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
