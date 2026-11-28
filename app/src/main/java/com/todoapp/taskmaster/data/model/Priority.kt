package com.todoapp.taskmaster.data.model

import androidx.compose.ui.graphics.Color

enum class Priority(val title: String, val level: Int, val color: Long) {
    LOW("Low", 1, 0xFF10B981),       // Green
    MEDIUM("Medium", 2, 0xFFF59E0B), // Amber / Orange
    HIGH("High", 3, 0xFFEF4444);     // Red

    companion object {
        fun fromString(value: String?): Priority {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.title.equals(value, ignoreCase = true) }
                ?: MEDIUM
        }
    }
}
