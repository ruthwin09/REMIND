package com.todoapp.taskmaster.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.todoapp.taskmaster.data.model.Task
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class TaskRepository(private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    private fun userTasksCollection(userId: String) =
        firestore.collection("users").document(userId).collection("tasks")

    fun getTasksFlow(userId: String): Flow<List<Task>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = userTasksCollection(userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val tasks = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Task::class.java)?.copy(id = doc.id)
                    }
                    trySend(tasks)
                }
            }

        awaitClose { listener.remove() }
    }

    suspend fun addTask(userId: String, task: Task): Result<String> {
        return try {
            val docRef = userTasksCollection(userId).document()
            val newTask = task.copy(
                id = docRef.id,
                userId = userId,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            docRef.set(newTask).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTask(userId: String, task: Task): Result<Unit> {
        return try {
            val updatedTask = task.copy(
                userId = userId,
                updatedAt = System.currentTimeMillis()
            )
            userTasksCollection(userId).document(task.id).set(updatedTask).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        return try {
            userTasksCollection(userId).document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleTaskStatus(userId: String, taskId: String, isCompleted: Boolean): Result<Unit> {
        return try {
            userTasksCollection(userId).document(taskId).update(
                mapOf(
                    "isCompleted" to isCompleted,
                    "updatedAt" to System.currentTimeMillis()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getTaskById(userId: String, taskId: String): Task? {
        return try {
            val doc = userTasksCollection(userId).document(taskId).get().await()
            doc.toObject(Task::class.java)?.copy(id = doc.id)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteCompletedTasks(userId: String): Result<Int> {
        return try {
            val snapshot = userTasksCollection(userId)
                .whereEqualTo("isCompleted", true)
                .get()
                .await()

            val batch = firestore.batch()
            for (doc in snapshot.documents) {
                batch.delete(doc.reference)
            }
            batch.commit().await()
            Result.success(snapshot.size())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
