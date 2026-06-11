package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val priority: String, // "high", "medium", "low"
    val time: String, // e.g. "12:00" or empty
    val done: Boolean,
    val date: String // "yyyy-MM-dd"
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String,
    val streaksCsv: String = "" // comma separated list of "yyyy-MM-dd"
) {
    fun getDynamicStreak(todayDateStr: String): Int {
        if (streaksCsv.isBlank()) return 0
        val dates = streaksCsv.split(",").filter { it.isNotBlank() }.toSet()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        
        var streak = 0
        val cal = Calendar.getInstance()
        try {
            val parsed = sdf.parse(todayDateStr)
            if (parsed != null) {
                cal.time = parsed
            }
        } catch (e: Exception) {
            // fallback to current system time
        }
        var dateStr = sdf.format(cal.time)
        
        // If today is not marked, check if yesterday was marked to count the previous days
        if (!dates.contains(dateStr)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            dateStr = sdf.format(cal.time)
        }
        
        while (dates.contains(dateStr)) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
            dateStr = sdf.format(cal.time)
        }
        return streak
    }

    fun getStreak(): Int {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return getDynamicStreak(sdf.format(Calendar.getInstance().time))
    }

    fun isCompletedOn(dateStr: String): Boolean {
        return streaksCsv.split(",").contains(dateStr)
    }
}

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String, // "Personal", "Work", "Ideas", "Important"
    val pinned: Boolean = false,
    val date: String // "yyyy-MM-dd" or formatted
)

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val progress: Int // 0 to 100
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val isIncome: Boolean,
    val category: String, // "Food", "Transport", "Shopping", "Health", "Entertainment", "Salary", "Other"
    val description: String,
    val date: String // "yyyy-MM-dd"
)

@Entity(tableName = "journal_entries")
data class JournalEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mood: String, // "Great", "Good", "Okay", "Bad", "Stressed"
    val body: String,
    val date: String // "yyyy-MM-dd"
)
