package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class AppRepository(private val db: AppDatabase) {
    private val taskDao = db.taskDao()
    private val habitDao = db.habitDao()
    private val noteDao = db.noteDao()
    private val goalDao = db.goalDao()
    private val transactionDao = db.transactionDao()
    private val journalEntryDao = db.journalEntryDao()

    // Tasks API
    fun getTasksForDate(date: String): Flow<List<Task>> = taskDao.getTasksForDate(date)
    suspend fun insertTask(task: Task) = taskDao.insertTask(task)
    suspend fun updateTask(task: Task) = taskDao.updateTask(task)
    suspend fun deleteTask(id: Long) = taskDao.deleteTaskById(id)

    // Habits API
    fun getAllHabits(): Flow<List<Habit>> = habitDao.getAllHabits()
    suspend fun insertHabit(habit: Habit) = habitDao.insertHabit(habit)
    suspend fun updateHabit(habit: Habit) = habitDao.updateHabit(habit)
    suspend fun deleteHabit(id: Long) = habitDao.deleteHabitById(id)

    suspend fun prepopulateDefaultHabits() {
        val currentHabits = habitDao.getAllHabits().first()
        if (currentHabits.isEmpty()) {
            habitDao.insertHabit(Habit(name = "Morning Exercise", emoji = "🏃"))
            habitDao.insertHabit(Habit(name = "Read 30 mins", emoji = "📚"))
            habitDao.insertHabit(Habit(name = "Drink Water", emoji = "💧"))
        }
    }

    // Notes API
    fun getAllNotes(): Flow<List<Note>> = noteDao.getAllNotes()
    suspend fun insertNote(note: Note) = noteDao.insertNote(note)
    suspend fun updateNote(note: Note) = noteDao.updateNote(note)
    suspend fun deleteNote(id: Long) = noteDao.deleteNoteById(id)

    // Goals API
    fun getAllGoals(): Flow<List<Goal>> = goalDao.getAllGoals()
    suspend fun insertGoal(goal: Goal) = goalDao.insertGoal(goal)
    suspend fun updateGoal(goal: Goal) = goalDao.updateGoal(goal)
    suspend fun deleteGoal(id: Long) = goalDao.deleteGoalById(id)

    // Transactions API
    fun getAllTransactions(): Flow<List<Transaction>> = transactionDao.getAllTransactions()
    suspend fun insertTransaction(transaction: Transaction) = transactionDao.insertTransaction(transaction)
    suspend fun deleteTransaction(id: Long) = transactionDao.deleteTransactionById(id)

    // Journal Entry API
    fun getAllJournalEntries(): Flow<List<JournalEntry>> = journalEntryDao.getAllJournalEntries()
    suspend fun getJournalEntryByDate(date: String): JournalEntry? = journalEntryDao.getJournalEntryByDate(date)
    suspend fun insertJournalEntry(entry: JournalEntry) = journalEntryDao.insertJournalEntry(entry)
    suspend fun updateJournalEntry(entry: JournalEntry) = journalEntryDao.updateJournalEntry(entry)
    suspend fun deleteJournalEntry(id: Long) = journalEntryDao.deleteJournalEntryById(id)
}
