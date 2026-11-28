package com.todoapp.taskmaster.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Task(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = Category.PERSONAL.name,
    val priority: String = Priority.MEDIUM.name,
    val dueDate: Long = 0L,
    val dueTime: String = "",
    val reminderTime: Long = 0L,
    val hasReminder: Boolean = false,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    @get:Exclude
    val priorityEnum: Priority
        get() = Priority.fromString(priority)

    @get:Exclude
    val categoryEnum: Category
        get() = Category.fromString(category)

    @get:Exclude
    val isOverdue: Boolean
        get() = !isCompleted && dueDate > 0L && dueDate < System.currentTimeMillis()
}
