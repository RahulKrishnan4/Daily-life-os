package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.Goal
import com.example.data.Habit
import com.example.data.Note
import com.example.data.Task
import com.example.data.Transaction
import com.example.data.JournalEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DailyLifeOSViewModel(private val repository: AppRepository) : ViewModel() {

    private val _activeTab = MutableStateFlow("tasks")
    val activeTab: StateFlow<String> = _activeTab.asStateFlow()

    val todayDate: String
    val todayDateFormatted: String

    // Enhanced Note inputs
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Daily Journal Draft state
    private val _journalDraft = MutableStateFlow("")
    val journalDraft: StateFlow<String> = _journalDraft.asStateFlow()

    private val _journalMood = MutableStateFlow("Okay")
    val journalMood: StateFlow<String> = _journalMood.asStateFlow()

    // Viewing a specific past journal entry details
    private val _selectedJournalEntry = MutableStateFlow<JournalEntry?>(null)
    val selectedJournalEntry: StateFlow<JournalEntry?> = _selectedJournalEntry.asStateFlow()

    init {
        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val sdfFormatted = SimpleDateFormat("EEEE · d MMMM yyyy", Locale.getDefault())
        val now = Date()
        todayDate = sdfDate.format(now)
        todayDateFormatted = sdfFormatted.format(now)

        viewModelScope.launch {
            repository.prepopulateDefaultHabits()
            loadTodayJournalEntry()
        }
    }

    val tasks = repository.getTasksForDate(todayDate).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val habits = repository.getAllHabits().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val notes = repository.getAllNotes().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val goals = repository.getAllGoals().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val transactions = repository.getAllTransactions().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val journalEntries = repository.getAllJournalEntries().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun setActiveTab(tab: String) {
        _activeTab.value = tab
    }

    // Tasks operations
    fun addTask(title: String, time: String, priority: String) {
        viewModelScope.launch {
            val task = Task(
                title = title.trim(),
                priority = priority.lowercase(),
                time = time,
                done = false,
                date = todayDate
            )
            repository.insertTask(task)
        }
    }

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task.copy(done = !task.done))
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch {
            repository.deleteTask(id)
        }
    }

    // Habits operations
    fun addHabit(name: String, emoji: String) {
        viewModelScope.launch {
            val habit = Habit(
                name = name.trim(),
                emoji = emoji.ifBlank { "✨" },
                streaksCsv = ""
            )
            repository.insertHabit(habit)
        }
    }

    fun toggleHabitToday(habit: Habit) {
        viewModelScope.launch {
            val datesList = habit.streaksCsv.split(",").filter { it.isNotBlank() }.toMutableList()
            if (datesList.contains(todayDate)) {
                datesList.remove(todayDate)
            } else {
                datesList.add(todayDate)
            }
            repository.updateHabit(habit.copy(streaksCsv = datesList.joinToString(",")))
        }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch {
            repository.deleteHabit(id)
        }
    }

    // Notes operations
    fun addNote(title: String, body: String, category: String, pinned: Boolean) {
        viewModelScope.launch {
            val note = Note(
                title = title.trim().ifEmpty { "Untitled" },
                body = body.trim(),
                category = category,
                pinned = pinned,
                date = todayDateFormatted
            )
            repository.insertNote(note)
        }
    }

    fun updateNote(note: Note) {
        viewModelScope.launch {
            repository.updateNote(note)
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            repository.deleteNote(id)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Goals operations
    fun addGoal(title: String, progress: Int) {
        viewModelScope.launch {
            val goal = Goal(
                title = title.trim(),
                progress = progress.coerceIn(0, 100)
            )
            repository.insertGoal(goal)
        }
    }

    fun updateGoalProgress(goal: Goal, progress: Int) {
        viewModelScope.launch {
            repository.updateGoal(goal.copy(progress = progress.coerceIn(0, 100)))
        }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch {
            repository.deleteGoal(id)
        }
    }

    // Transactions operations
    fun addTransaction(amount: Double, isIncome: Boolean, category: String, description: String, date: String) {
        viewModelScope.launch {
            val transaction = Transaction(
                amount = amount,
                isIncome = isIncome,
                category = category,
                description = description.trim(),
                date = date.ifBlank { todayDate }
            )
            repository.insertTransaction(transaction)
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    // Journal operations
    private suspend fun loadTodayJournalEntry() {
        val entry = repository.getJournalEntryByDate(todayDate)
        if (entry != null) {
            _journalDraft.value = entry.body
            _journalMood.value = entry.mood
        }
    }

    fun saveTodayJournalEntry(mood: String, body: String) {
        _journalMood.value = mood
        _journalDraft.value = body
        viewModelScope.launch {
            val todayEntry = repository.getJournalEntryByDate(todayDate)
            if (todayEntry == null) {
                repository.insertJournalEntry(
                    JournalEntry(
                        mood = mood,
                        body = body,
                        date = todayDate
                    )
                )
            } else {
                repository.updateJournalEntry(
                    todayEntry.copy(
                        mood = mood,
                        body = body
                    )
                )
            }
        }
    }

    fun selectJournalEntryForViewing(entry: JournalEntry?) {
        _selectedJournalEntry.value = entry
    }

    fun updatePastJournalEntry(id: Long, date: String, mood: String, body: String) {
        viewModelScope.launch {
            repository.updateJournalEntry(
                JournalEntry(
                    id = id,
                    mood = mood,
                    body = body,
                    date = date
                )
            )
            // If we are modifying today's entry specifically from another screen, sync the current draft state too
            if (date == todayDate) {
                _journalMood.value = mood
                _journalDraft.value = body
            }
        }
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteJournalEntry(id)
            // If deleting today's entry, reset state
            val deleted = journalEntries.value.find { it.id == id }
            if (deleted?.date == todayDate) {
                _journalDraft.value = ""
                _journalMood.value = "Okay"
            }
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = AppDatabase.getDatabase(context)
                val repo = AppRepository(db)
                return DailyLifeOSViewModel(repo) as T
            }
        }
    }
}
