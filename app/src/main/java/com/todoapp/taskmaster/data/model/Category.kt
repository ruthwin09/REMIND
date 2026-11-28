package com.todoapp.taskmaster.data.model

enum class Category(val displayName: String, val colorHex: Long) {
    WORK("Work", 0xFF3B82F6),          // Blue
    PERSONAL("Personal", 0xFF8B5CF6),  // Purple
    STUDY("Study", 0xFF06B6D4),        // Cyan
    HEALTH("Health", 0xFF10B981),      // Emerald
    SHOPPING("Shopping", 0xFFEC4899),  // Pink
    URGENT("Urgent", 0xFFEF4444),      // Red
    OTHER("Other", 0xFF64748B);        // Slate

    companion object {
        fun fromString(value: String?): Category {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) }
                ?: OTHER
        }
    }
}
