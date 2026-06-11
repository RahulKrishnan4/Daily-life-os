package com.example.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DailyLifeOSApp(viewModel: DailyLifeOSViewModel) {
    val activeTab by viewModel.activeTab.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val journalEntries by viewModel.journalEntries.collectAsState()

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0F0F1A),
            Color(0xFF1A1A2E),
            Color(0xFF16213E)
        )
    )

    // Calculate daily highlights
    val totalTasksToday = tasks.size
    val doneTasksToday = tasks.count { it.done }
    val taskProgress = if (totalTasksToday > 0) (doneTasksToday * 100) / totalTasksToday else 0

    val totalHabitsCount = habits.size
    val doneHabitsToday = habits.count { h -> h.isCompletedOn(viewModel.todayDate) }
    val habitProgress = if (totalHabitsCount > 0) (doneHabitsToday * 100) / totalHabitsCount else 0

    val overallProgress = if (totalTasksToday == 0 && totalHabitsCount == 0) {
        0
    } else if (totalTasksToday == 0) {
        habitProgress
    } else if (totalHabitsCount == 0) {
        taskProgress
    } else {
        (taskProgress + habitProgress) / 2
    }

    val motivationalMessage = when {
        overallProgress >= 80 -> "Crushing it today! 🔥"
        overallProgress >= 50 -> "Great progress! 💪"
        else -> "Let's make today great! 🚀"
    }

    // Money summary calculations
    val incomeTotal = transactions.filter { it.isIncome }.sumOf { it.amount }
    val expenseTotal = transactions.filter { !it.isIncome }.sumOf { it.amount }
    val netBalance = incomeTotal - expenseTotal

    val balanceText = String.format(Locale.getDefault(), "$%.2f", netBalance)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header (Dashboard stats)
                HeaderSection(
                    dateFormatted = viewModel.todayDateFormatted,
                    message = motivationalMessage,
                    overallProgress = overallProgress,
                    tasksTxt = "$doneTasksToday/$totalTasksToday",
                    habitsTxt = "$doneHabitsToday/$totalHabitsCount",
                    notesCount = notes.size,
                    goalsCount = goals.size,
                    balanceFormatted = balanceText,
                    isPositiveBalance = netBalance >= 0
                )

                // Navigation Tabs
                TabsRow(
                    activeTab = activeTab,
                    onTabSelected = { viewModel.setActiveTab(it) }
                )

                // Active View Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when (activeTab) {
                        "tasks" -> TasksTabContent(
                            tasks = tasks,
                            taskProgress = taskProgress,
                            onAddTask = { t, tm, p -> viewModel.addTask(t, tm, p) },
                            onToggleTask = { viewModel.toggleTask(it) },
                            onDeleteTask = { viewModel.deleteTask(it) }
                        )
                        "habits" -> HabitsTabContent(
                            habits = habits,
                            doneHabitsCount = doneHabitsToday,
                            donePct = habitProgress,
                            todayDate = viewModel.todayDate,
                            onAddHabit = { name, emoji -> viewModel.addHabit(name, emoji) },
                            onToggleHabit = { viewModel.toggleHabitToday(it) },
                            onDeleteHabit = { viewModel.deleteHabit(it) }
                        )
                        "notes" -> NotesTabContent(
                            notes = notes,
                            searchQuery = viewModel.searchQuery.collectAsState().value,
                            onSearchChange = { viewModel.setSearchQuery(it) },
                            onAddNote = { t, b, c, p -> viewModel.addNote(t, b, c, p) },
                            onUpdateNote = { viewModel.updateNote(it) },
                            onDeleteNote = { viewModel.deleteNote(it) }
                        )
                        "goals" -> GoalsTabContent(
                            goals = goals,
                            onAddGoal = { t, p -> viewModel.addGoal(t, p) },
                            onUpdateProgress = { g, p -> viewModel.updateGoalProgress(g, p) },
                            onDeleteGoal = { viewModel.deleteGoal(it) }
                        )
                        "money" -> MoneyTabContent(
                            transactions = transactions,
                            incomeTotal = incomeTotal,
                            expenseTotal = expenseTotal,
                            netBalance = netBalance,
                            onAddTransaction = { amt, isInc, cat, desc, d -> 
                                viewModel.addTransaction(amt, isInc, cat, desc, d)
                            },
                            onDeleteTransaction = { viewModel.deleteTransaction(it) }
                        )
                        "journal" -> JournalTabContent(
                            journalEntries = journalEntries,
                            draftText = viewModel.journalDraft.collectAsState().value,
                            selectedMood = viewModel.journalMood.collectAsState().value,
                            todayDate = viewModel.todayDate,
                            selectedPastEntry = viewModel.selectedJournalEntry.collectAsState().value,
                            onSaveDraft = { mood, body -> viewModel.saveTodayJournalEntry(mood, body) },
                            onSelectPastEntry = { viewModel.selectJournalEntryForViewing(it) },
                            onUpdateEntry = { id, date, mood, body -> 
                                viewModel.updatePastJournalEntry(id, date, mood, body)
                            },
                            onDeleteJournal = { viewModel.deleteJournalEntry(it) }
                        )
                    }
                }
            }
        }
    }
}

// Transparent frosted glass container item
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderBrush: Brush = Brush.linearGradient(listOf(Color(0x1AFFFFFF), Color(0x0AFFFFFF))),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    var baseModifier = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(Color(0x0FFFFFFF)) // Frosted translucent background
        .border(1.dp, borderBrush, RoundedCornerShape(16.dp))
    
    if (onClick != null) {
        baseModifier = baseModifier.clickable(onClick = onClick)
    }

    Column(
        modifier = baseModifier.padding(14.dp),
        horizontalAlignment = Alignment.Start
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeaderSection(
    dateFormatted: String,
    message: String,
    overallProgress: Int,
    tasksTxt: String,
    habitsTxt: String,
    notesCount: Int,
    goalsCount: Int,
    balanceFormatted: String,
    isPositiveBalance: Boolean
) {
    val headerBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF5A52A3),
            Color(0xFF33206C),
            Color(0xFF140D40)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(headerBrush)
            .shadow(12.dp, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).align(Alignment.Center)
        ) {
            Text(
                text = dateFormatted.uppercase(),
                color = Color.LightGray.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = message,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Stats Center
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x2B000000))
                    .padding(12.dp, 12.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's OS Progress",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$overallProgress%",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    val animatedProgress by animateFloatAsState(
                        targetValue = overallProgress / 100f,
                        animationSpec = spring(stiffness = Spring.StiffnessLow)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFF667EEA), Color(0xFFF5576C))))
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatChip(label = "✅ Tasks $tasksTxt", color = Color(0xFFA78BFA))
                        StatChip(label = "🔥 Habits $habitsTxt", color = Color(0xFFF9A8D4))
                        StatChip(label = "📝 $notesCount Notes", color = Color(0xFF7DD3FC))
                        StatChip(label = "🎯 $goalsCount Goals", color = Color(0xFF86EFAC))
                        StatChip(
                            label = "💰 Bal: $balanceFormatted", 
                            color = if (isPositiveBalance) Color(0xFFFBBF24) else Color(0xFFF87171)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatChip(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(0.15f))
            .border(1.dp, color.copy(0.3f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TabsRow(
    activeTab: String,
    onTabSelected: (String) -> Unit
) {
    val tabs = listOf("tasks", "habits", "notes", "goals", "money", "journal")
    val tabLabels = listOf("Tasks", "Habits", "Notes", "Goals", "Money", "Journal")
    
    val tabGradients = mapOf(
        "tasks" to listOf(Color(0xFF667EEA), Color(0xFF764BA2)),
        "habits" to listOf(Color(0xFFF093FB), Color(0xFFF5576C)),
        "notes" to listOf(Color(0xFF4FACFE), Color(0xFF00F2FE)),
        "goals" to listOf(Color(0xFF43E97B), Color(0xFF38F9D7)),
        "money" to listOf(Color(0xFFF7971E), Color(0xFFFFD200)),
        "journal" to listOf(Color(0xFFF953C6), Color(0xFFB91D73))
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEachIndexed { index, route ->
            val isActive = activeTab == route
            val colorsList = tabGradients[route] ?: listOf(Color.DarkGray, Color.Gray)
            
            val tabBackground = if (isActive) {
                Brush.linearGradient(colorsList)
            } else {
                Brush.linearGradient(listOf(Color(0x10FFFFFF), Color(0x10FFFFFF)))
            }

            val textColors = if (isActive) Color.White else Color.White.copy(alpha = 0.5f)

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(tabBackground)
                    .then(
                        if (isActive) Modifier.shadow(
                            6.dp,
                            RoundedCornerShape(12.dp)
                        ) else Modifier
                    )
                    .clickable { onTabSelected(route) }
                    .padding(vertical = 8.dp, horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tabLabels[index],
                    color = textColors,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

// 1. TASKS VIEW
@Composable
fun TasksTabContent(
    tasks: List<Task>,
    taskProgress: Int,
    onAddTask: (String, String, String) -> Unit,
    onToggleTask: (Task) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    var taskTitle by remember { mutableStateOf("") }
    var taskTime by remember { mutableStateOf("") }
    var taskPriority by remember { mutableStateOf("medium") } // high, medium, low
    var showTimePicker by remember { mutableStateOf(false) }

    val context = LocalContext.current

    if (showTimePicker) {
        val calendar = Calendar.getInstance()
        TimePickerDialog(
            context,
            { _, hour, minute ->
                taskTime = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
                showTimePicker = false
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).apply {
            setOnDismissListener { showTimePicker = false }
            show()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard(
                borderBrush = Brush.linearGradient(listOf(Color(0xFF667EEA).copy(0.3f), Color(0xFF764BA2).copy(0.1f)))
            ) {
                Text(
                    text = "+ Create Task",
                    color = Color(0xFFC4B5FD),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    placeholder = { Text("What needs to be done today?", color = Color.White.copy(0.3f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0x14FFFFFF),
                        unfocusedContainerColor = Color(0x14FFFFFF),
                        focusedBorderColor = Color(0x4DFFFFFF),
                        unfocusedBorderColor = Color(0x1AFFFFFF),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x14FFFFFF))
                            .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(10.dp))
                            .clickable { showTimePicker = true }
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = "Clock",
                                tint = Color.LightGray,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = taskTime.ifBlank { "Set Time" },
                                color = if (taskTime.isBlank()) Color.White.copy(0.3f) else Color.White,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val priorityLabel = when (taskPriority) {
                        "high" -> "🔴 High"
                        "low" -> "🟢 Low"
                        else -> "🟡 Medium"
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x14FFFFFF))
                            .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(10.dp))
                            .clickable {
                                taskPriority = when (taskPriority) {
                                    "high" -> "medium"
                                    "medium" -> "low"
                                    else -> "high"
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = priorityLabel,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            if (taskTitle.isNotBlank()) {
                                onAddTask(taskTitle, taskTime, taskPriority)
                                taskTitle = ""
                                taskTime = ""
                                taskPriority = "medium"
                            }
                        },
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("add_task_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent
                        ),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF667EEA), Color(0xFF764BA2)))
                                )
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Add", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (tasks.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x0DFFFFFF))
                        .padding(10.dp, 10.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Pending Tasks", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("$taskProgress%", color = Color(0xFFA78BFA), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val animatedP by animateFloatAsState(taskProgress / 100f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(Color(0x1FFFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedP)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF667EEA), Color(0xFF764BA2))))
                            )
                        }
                    }
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                EmptyState(icon = "✅", text = "All clear! Add a task to start your day.")
            }
        } else {
            val sortedTasks = tasks.sortedWith(compareBy<Task> { it.done }.thenBy {
                it.time.ifBlank { "23:59" }
            }.thenBy {
                when (it.priority) {
                    "high" -> 0
                    "medium" -> 1
                    else -> 2
                }
            })

            items(sortedTasks, key = { it.id }) { task ->
                val pColor = when (task.priority) {
                    "high" -> Color(0xFFFF6B6B)
                    "low" -> Color(0xFF6BCB77)
                    else -> Color(0xFFFFD93D)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (task.done) Color(0x05FFFFFF) else Color(0x0FFFFFFF))
                        .border(
                            width = 1.dp,
                            color = if (task.done) Color(0x0DFFFFFF) else Color(0x14FFFFFF),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .drawBehind {
                            val strokeWidth = 3.dp.toPx()
                            drawLine(
                                color = if (task.done) Color.DarkGray else pColor,
                                start = Offset(strokeWidth / 2, 0f),
                                end = Offset(strokeWidth / 2, size.height),
                                strokeWidth = strokeWidth
                            )
                        }
                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = task.done,
                        onCheckedChange = { onToggleTask(task) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = pColor,
                            uncheckedColor = Color.White.copy(0.4f),
                            checkmarkColor = Color.Black
                        ),
                        modifier = Modifier.testTag("task_checkbox_${task.id}")
                    )
                    
                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title,
                            color = if (task.done) Color.White.copy(0.4f) else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (task.time.isNotBlank()) {
                                Text(
                                    text = "⏰ ${task.time}",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pColor.copy(0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = task.priority.uppercase(), 
                                    color = pColor, 
                                    fontSize = 8.sp, 
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onDeleteTask(task.id) },
                        modifier = Modifier.size(24.dp).testTag("delete_task_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Delete",
                            tint = Color(0xFFFF6B6B),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// 2. HABITS VIEW
@Composable
fun HabitsTabContent(
    habits: List<Habit>,
    doneHabitsCount: Int,
    donePct: Int,
    todayDate: String,
    onAddHabit: (String, String) -> Unit,
    onToggleHabit: (Habit) -> Unit,
    onDeleteHabit: (Long) -> Unit
) {
    var habitName by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("🏃") }

    val emojis = listOf("🏃", "📚", "💧", "🧘", "🍎", "💻", "✍️", "💤")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard(
                borderBrush = Brush.linearGradient(listOf(Color(0xFFF093FB).copy(0.3f), Color(0xFFF5576C).copy(0.1f)))
            ) {
                Text(
                    text = "+ Add Custom Habit",
                    color = Color(0xFFF9A8D4),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = habitName,
                        onValueChange = { habitName = it },
                        placeholder = { Text("e.g. Code for 1 hour", color = Color.White.copy(0.3f)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("habit_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0x14FFFFFF),
                            unfocusedContainerColor = Color(0x14FFFFFF),
                            focusedBorderColor = Color(0x4DFFFFFF),
                            unfocusedBorderColor = Color(0x1AFFFFFF),
                        ),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            if (habitName.isNotBlank()) {
                                onAddHabit(habitName, selectedEmoji)
                                habitName = ""
                                selectedEmoji = "🏃"
                            }
                        },
                        modifier = Modifier.testTag("add_habit_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent
                        ),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFFF093FB), Color(0xFFF5576C)))
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Add", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Select Emoji Tag",
                    color = Color.White.copy(0.4f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    emojis.forEach { emoji ->
                        val isPicked = selectedEmoji == emoji
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isPicked) Color(0xFFF5576C).copy(0.25f) else Color(0x0AFFFFFF))
                                .border(
                                    width = 1.dp,
                                    color = if (isPicked) Color(0xFFF093FB) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedEmoji = emoji },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 16.sp)
                        }
                    }
                }
            }
        }

        if (habits.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x0DFFFFFF))
                        .padding(10.dp, 10.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Done Today", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("$doneHabitsCount/${habits.size}", color = Color(0xFFF9A8D4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val animatedP by animateFloatAsState(donePct / 100f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(Color(0x1FFFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedP)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFFF093FB), Color(0xFFF5576C))))
                            )
                        }
                    }
                }
            }
        }

        if (habits.isEmpty()) {
            item {
                EmptyState(icon = "🔥", text = "No habits currently added.")
            }
        } else {
            items(habits, key = { it.id }) { habit ->
                val isCompleted = habit.isCompletedOn(todayDate)
                val streak = habit.getDynamicStreak(todayDate)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isCompleted) Color(0xFFF093FB).copy(0.08f) else Color(0x0FFFFFFF)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isCompleted) Color(0xFFF093FB).copy(0.25f) else Color(0x14FFFFFF),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isCompleted) Brush.linearGradient(
                                    listOf(Color(0xFFF093FB), Color(0xFFF5576C))
                                ) else Brush.linearGradient(listOf(Color(0x14FFFFFF), Color(0x14FFFFFF)))
                            )
                            .clickable { onToggleHabit(habit) }
                            .testTag("habit_toggle_${habit.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Done",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(habit.emoji, fontSize = 18.sp)
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.name,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        
                        val streakSuffix = when {
                            streak >= 7 -> " 🏆 Master"
                            streak >= 3 -> " ⚡ Active"
                            else -> ""
                        }
                        Text(
                            text = "Streak: $streak days$streakSuffix",
                            color = Color(0xFFFBF24).copy(0.9f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IconButton(
                        onClick = { onDeleteHabit(habit.id) },
                        modifier = Modifier.size(24.dp).testTag("delete_habit_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Delete",
                            tint = Color(0xFFFF6B6B),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// 3. ENHANCED NOTES VIEW (WITH PINNING AND CATEGORIES)
@Composable
fun NotesTabContent(
    notes: List<Note>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddNote: (String, String, String, Boolean) -> Unit,
    onUpdateNote: (Note) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var noteCategory by remember { mutableStateOf("Personal") } // Personal, Work, Ideas, Important
    var notePinned by remember { mutableStateOf(false) }

    var editingNote by remember { mutableStateOf<Note?>(null) }

    val categories = listOf("Personal", "Work", "Ideas", "Important")
    val categoryColors = mapOf(
        "Personal" to Color(0xFF22D3EE),
        "Work" to Color(0xFF3B82F6),
        "Ideas" to Color(0xFFFBBF24),
        "Important" to Color(0xFFF87171)
    )

    // Edit note modal dialog
    if (editingNote != null) {
        var editTitle by remember { mutableStateOf(editingNote!!.title) }
        var editBody by remember { mutableStateOf(editingNote!!.body) }
        var editCategory by remember { mutableStateOf(editingNote!!.category) }
        var editPinned by remember { mutableStateOf(editingNote!!.pinned) }

        Dialog(onDismissRequest = { editingNote = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E1E2F))
                    .border(1.dp, Color(0xFF4FACFE).copy(0.3f), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text(
                        text = "Edit Note",
                        color = Color(0xFF7DD3FC),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Title", color = Color.White.copy(0.4f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF4FACFE),
                            unfocusedBorderColor = Color(0x33FFFFFF)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = editBody,
                        onValueChange = { editBody = it },
                        label = { Text("Note body", color = Color.White.copy(0.4f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF4FACFE),
                            unfocusedBorderColor = Color(0x33FFFFFF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        maxLines = 5
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Mode Category Tags inside dialog
                    Text("Category:", color = Color.White.copy(0.5f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSel = editCategory == cat
                            val cColor = categoryColors[cat] ?: Color.LightGray
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSel) cColor.copy(0.2f) else Color(0x0DFFFFFF))
                                    .border(1.dp, if (isSel) cColor else Color.Transparent, RoundedCornerShape(6.dp))
                                    .clickable { editCategory = cat }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cat, color = if (isSel) Color.White else Color.White.copy(0.4f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    // Pinned state inside dialog
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = editPinned,
                            onCheckedChange = { editPinned = it },
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF4FACFE))
                        )
                        Text("Pin this note to the top", color = Color.White, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { editingNote = null },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Text("Cancel", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                editingNote?.let { original ->
                                    onUpdateNote(
                                        original.copy(
                                            title = editTitle.trim(),
                                            body = editBody.trim(),
                                            category = editCategory,
                                            pinned = editPinned
                                        )
                                    )
                                }
                                editingNote = null
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4FACFE))
                        ) {
                            Text("Save", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search category or keyword...", color = Color.White.copy(0.3f)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_notes"),
                leadingIcon = { Icon(Icons.Default.Search, "Search", tint = Color.LightGray) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0x14FFFFFF),
                    unfocusedContainerColor = Color(0x14FFFFFF),
                    focusedBorderColor = Color(0xFF4FACFE),
                    unfocusedBorderColor = Color(0x1AFFFFFF),
                ),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
        }

        // Add note form card
        item {
            GlassCard(
                borderBrush = Brush.linearGradient(listOf(Color(0xFF4FACFE).copy(0.3f), Color(0xFF00F2FE).copy(0.1f)))
            ) {
                Text(
                    text = "+ New Note Log",
                    color = Color(0xFF7DD3FC),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    placeholder = { Text("Title", color = Color.White.copy(0.3f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0x0FFFFFFF),
                        unfocusedContainerColor = Color(0x0FFFFFFF),
                        focusedBorderColor = Color(0x4DFFFFFF),
                        unfocusedBorderColor = Color(0x16FFFFFF),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    placeholder = { Text("Type body text here...", color = Color.White.copy(0.3f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .testTag("note_body_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0x0FFFFFFF),
                        unfocusedContainerColor = Color(0x0FFFFFFF),
                        focusedBorderColor = Color(0x4DFFFFFF),
                        unfocusedBorderColor = Color(0x16FFFFFF),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Note Category select
                Text("Tag Category:", color = Color.White.copy(0.4f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = noteCategory == cat
                        val cColor = categoryColors[cat] ?: Color.LightGray
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) cColor.copy(0.2f) else Color(0x0FFFFFFF))
                                .border(1.dp, if (isSelected) cColor else Color.Transparent, RoundedCornerShape(6.dp))
                                .clickable { noteCategory = cat }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat, 
                                color = if (isSelected) Color.White else Color.White.copy(0.4f), 
                                fontSize = 10.sp, 
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Note options and add button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { notePinned = !notePinned }
                    ) {
                        Checkbox(
                            checked = notePinned,
                            onCheckedChange = { notePinned = it },
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF4FACFE)),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pin to top", color = Color.White.copy(0.6f), fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            if (noteTitle.isNotBlank() || noteBody.isNotBlank()) {
                                onAddNote(noteTitle, noteBody, noteCategory, notePinned)
                                noteTitle = ""
                                noteBody = ""
                                noteCategory = "Personal"
                                notePinned = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.width(100.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(Color(0xFF4FACFE), Color(0xFF00F2FE))))
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Save Note", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Filtering logs logic client side
        val filteredNotes = notes.filter {
            it.title.contains(searchQuery, ignoreCase = true) || 
            it.body.contains(searchQuery, ignoreCase = true) ||
            it.category.contains(searchQuery, ignoreCase = true)
        }

        if (filteredNotes.isEmpty()) {
            item {
                EmptyState(icon = "📝", text = "No matching notes found.")
            }
        } else {
            items(filteredNotes, key = { it.id }) { note ->
                val cColor = categoryColors[note.category] ?: Color.LightGray
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (note.pinned) Color(0xFF4FACFE).copy(0.08f) else Color(0x0DFFFFFF)
                        )
                        .border(
                            width = 1.dp,
                            color = if (note.pinned) Color(0xFF4FACFE).copy(0.3f) else Color(0x14FFFFFF),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { /* click triggers dialog */ }
                        .padding(12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (note.pinned) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = "Pinned",
                                            tint = Color(0xFF4FACFE),
                                            modifier = Modifier.size(12.dp).padding(end = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = note.title,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (note.body.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = note.body,
                                        color = Color.White.copy(0.8f),
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingNote = note },
                                    modifier = Modifier.size(24.dp).testTag("edit_note_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Note",
                                        tint = Color(0xFF4FACFE),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { onDeleteNote(note.id) },
                                    modifier = Modifier.size(24.dp).testTag("delete_note_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Delete Note",
                                        tint = Color(0xFFFF6B6B).copy(0.8f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(cColor.copy(0.15f))
                                    .border(1.dp, cColor.copy(0.3f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(note.category.uppercase(), color = cColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }

                            Text(
                                text = "📅 ${note.date}",
                                color = Color.White.copy(0.4f),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// 4. GOALS VIEW
@Composable
fun GoalsTabContent(
    goals: List<Goal>,
    onAddGoal: (String, Int) -> Unit,
    onUpdateProgress: (Goal, Int) -> Unit,
    onDeleteGoal: (Long) -> Unit
) {
    var goalTitle by remember { mutableStateOf("") }
    var goalProgressValue by remember { mutableStateOf(0f) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard(
                borderBrush = Brush.linearGradient(listOf(Color(0xFF43E97B).copy(0.3f), Color(0xFF38F9D7).copy(0.1f)))
            ) {
                Text(
                    text = "+ Launch New Goal",
                    color = Color(0xFF86EFAC),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                OutlinedTextField(
                    value = goalTitle,
                    onValueChange = { goalTitle = it },
                    placeholder = { Text("e.g. Master Jetpack Compose development", color = Color.White.copy(0.3f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0x14FFFFFF),
                        unfocusedContainerColor = Color(0x14FFFFFF),
                        focusedBorderColor = Color(0x4DFFFFFF),
                        unfocusedBorderColor = Color(0x1AFFFFFF),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Initial Progress Status", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    Text("${goalProgressValue.toInt()}%", color = Color(0xFF43E97B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Slider(
                    value = goalProgressValue,
                    onValueChange = { goalProgressValue = it },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF43E97B),
                        activeTrackColor = Color(0xFF38F9D7),
                        inactiveTrackColor = Color(0x26FFFFFF)
                    ),
                    modifier = Modifier.testTag("goal_slider")
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        if (goalTitle.isNotBlank()) {
                            onAddGoal(goalTitle, goalProgressValue.toInt())
                            goalTitle = ""
                            goalProgressValue = 0f
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_goal_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent
                    ),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF43E97B), Color(0xFF38F9D7)))
                            )
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Add Goal", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                EmptyState(icon = "🎯", text = "No goals launched yet! Add one above.")
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                val isAchieved = goal.progress >= 100

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isAchieved) Color(0x1338F9D7) else Color(0x0FFFFFFF))
                        .border(
                            1.dp, 
                            if (isAchieved) Color(0xFF43E97B).copy(0.35f) else Color(0x14FFFFFF), 
                            RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = goal.title,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isAchieved) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "🎉 Goal Achieved! Excellent job!",
                                        color = Color(0xFF43E97B),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteGoal(goal.id) },
                                modifier = Modifier.size(24.dp).testTag("delete_goal_${goal.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Delete",
                                    tint = Color(0xFFFF6B6B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(11.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Progress State: ${goal.progress}%",
                                color = Color.White.copy(0.5f),
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        val animatedPct by animateFloatAsState(goal.progress / 100f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Color(0x26FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedPct)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF43E97B), Color(0xFF38F9D7))))
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Interactive drag-to-adjust sliders per goal card
                        Slider(
                            value = goal.progress.toFloat(),
                            onValueChange = { onUpdateProgress(goal, it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF43E97B),
                                activeTrackColor = Color(0xFF38F9D7),
                                inactiveTrackColor = Color(0x1AFFFFFF)
                            ),
                            modifier = Modifier.height(28.dp).fillMaxWidth().testTag("interactive_slider_${goal.id}")
                        )
                    }
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// 5. MONEY SUMMARY CHART (COMPOSE CANVAS LOG)
@Composable
fun MonthlySummaryChart(income: Double, expense: Double) {
    val totalSum = (income + expense).toFloat()
    val maxVal = maxOf(income, expense, 10.0).toFloat()
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x0FFFFFFF))
            .border(1.dp, Color(0xFFF7971E).copy(0.2f), RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Inflow vs Outflow Canvas Visualizer", 
                color = Color.White.copy(0.6f), 
                fontSize = 11.sp, 
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                val width = size.width
                val height = size.height
                
                val barWidth = width * 0.25f
                
                // Ratio calculation safely
                val incomeRatio = (income / maxVal).toFloat().coerceIn(0.01f, 1f)
                val expenseRatio = (expense / maxVal).toFloat().coerceIn(0.01f, 1f)
                
                val incomeBarHeight = height * 0.8f * incomeRatio
                val expenseBarHeight = height * 0.8f * expenseRatio
                
                // Draw income background & bar
                val xInc = width * 0.18f
                drawRoundRect(
                    color = Color.DarkGray.copy(0.25f),
                    topLeft = Offset(xInc, 0f),
                    size = Size(barWidth, height * 0.85f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF10B981), // Green
                    topLeft = Offset(xInc, (height * 0.85f) - incomeBarHeight),
                    size = Size(barWidth, incomeBarHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                )
                
                // Draw expense background & bar
                val xExp = width * 0.57f
                drawRoundRect(
                    color = Color.DarkGray.copy(0.25f),
                    topLeft = Offset(xExp, 0f),
                    size = Size(barWidth, height * 0.85f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFFEF4444), // Red
                    topLeft = Offset(xExp, (height * 0.85f) - expenseBarHeight),
                    size = Size(barWidth, expenseBarHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("Income ✅", color = Color(0xFF10B981), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.getDefault(), "$%.2f", income), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.width(30.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("Expense ❌", color = Color(0xFFEF4444), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.getDefault(), "$%.2f", expense), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// MONEY TRACKER VIEW
@Composable
fun MoneyTabContent(
    transactions: List<Transaction>,
    incomeTotal: Double,
    expenseTotal: Double,
    netBalance: Double,
    onAddTransaction: (Double, Boolean, String, String, String) -> Unit,
    onDeleteTransaction: (Long) -> Unit
) {
    var amountStr by remember { mutableStateOf("") }
    var transactionTypeIncome by remember { mutableStateOf(false) } // false = Expense, true = Income
    var selectedCategory by remember { mutableStateOf("Food") }
    var descriptionStr by remember { mutableStateOf("") }
    var transDateStr by remember { mutableStateOf("") }

    var filterType by remember { mutableStateOf("All") } // All, Income, Expenses

    val context = LocalContext.current
    val categories = listOf("Food", "Transport", "Shopping", "Health", "Entertainment", "Salary", "Other")
    val catEmojis = mapOf(
        "Food" to "🍔", "Transport" to "🚌", "Shopping" to "🛍️",
        "Health" to "💊", "Entertainment" to "🎮", "Salary" to "💼", "Other" to "⚙️"
    )

    if (transDateStr.isEmpty()) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        transDateStr = sdf.format(Date())
    }

    var showDatePickerDialog by remember { mutableStateOf(false) }

    if (showDatePickerDialog) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                transDateStr = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                showDatePickerDialog = false
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).apply {
            setOnDismissListener { showDatePickerDialog = false }
            show()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Balances block display
        item {
            GlassCard(
                borderBrush = Brush.linearGradient(listOf(Color(0xFFF7971E).copy(0.3f), Color(0xFFFFD200).copy(0.1f)))
            ) {
                Text(
                    text = "Personal Register Ledger",
                    color = Color(0xFFF9A8D4),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Net Account Balance", color = Color.White.copy(0.5f), fontSize = 11.sp)
                        Text(
                            text = String.format(Locale.getDefault(), "$%.2f", netBalance),
                            color = if (netBalance >= 0) Color(0xFF43E97B) else Color(0xFFFF6B6B),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        // Canvas bar chart log
        item {
            MonthlySummaryChart(income = incomeTotal, expense = expenseTotal)
        }

        // Add transaction entry ledger card
        item {
            GlassCard(
                borderBrush = Brush.linearGradient(listOf(Color(0xFFF7971E).copy(0.3f), Color(0xFFFFD200).copy(0.1f)))
            ) {
                Text(
                    text = "+ Add Transaction Entry",
                    color = Color(0xFFFBBF24),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Amount and details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        placeholder = { Text("Amount ($)", color = Color.White.copy(0.3f)) },
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("money_amount_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0x14FFFFFF),
                            unfocusedContainerColor = Color(0x14FFFFFF),
                            focusedBorderColor = Color(0x4DFFFFFF),
                            unfocusedBorderColor = Color(0x1AFFFFFF),
                        ),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    // Pick transaction type
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (transactionTypeIncome) Color(0x2610B981) else Color(0x26EF4444))
                            .border(
                                width = 1.dp,
                                color = if (transactionTypeIncome) Color(0xFF10B981) else Color(0xFFEF4444),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { transactionTypeIncome = !transactionTypeIncome }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (transactionTypeIncome) "✅ Income" else "❌ Expense",
                            color = if (transactionTypeIncome) Color(0xFF10B981) else Color(0xFFEF4444),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = descriptionStr,
                    onValueChange = { descriptionStr = it },
                    placeholder = { Text("Short description (optional)...", color = Color.White.copy(0.3f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("money_description_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0x14FFFFFF),
                        unfocusedContainerColor = Color(0x14FFFFFF),
                        focusedBorderColor = Color(0x4DFFFFFF),
                        unfocusedBorderColor = Color(0x1AFFFFFF),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Date Picker selection
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x14FFFFFF))
                            .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(10.dp))
                            .clickable { showDatePickerDialog = true }
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Date: $transDateStr",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            val amt = amountStr.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) {
                                onAddTransaction(amt, transactionTypeIncome, selectedCategory, descriptionStr, transDateStr)
                                amountStr = ""
                                descriptionStr = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("add_transaction_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(Color(0xFFF7971E), Color(0xFFFFD200))))
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Save", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Category scroll options
                Text("Select Category:", color = Color.White.copy(0.4f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val isSel = selectedCategory == cat
                        val emoji = catEmojis[cat] ?: ""
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) Color(0xFFFFD200).copy(0.2f) else Color(0x0FFFFFFF))
                                .border(1.dp, if (isSel) Color(0xFFF7971E) else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$emoji $cat", color = if (isSel) Color.White else Color.White.copy(0.5f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Ledger list and Filters tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ledger Logs", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "In", "Out").forEach { fType ->
                        val active = filterType == fType
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) Color(0xFFFBBF24).copy(0.2f) else Color(0x0DFFFFFF))
                                .border(1.dp, if (active) Color(0xFFF7971E) else Color.Transparent, RoundedCornerShape(6.dp))
                                .clickable { filterType = fType }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(fType, color = if (active) Color.White else Color.White.copy(0.4f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        val filteredTrans = transactions.filter {
            when (filterType) {
                "In" -> it.isIncome
                "Out" -> !it.isIncome
                else -> true
            }
        }

        if (filteredTrans.isEmpty()) {
            item {
                EmptyState(icon = "💸", text = "No matching transactions logged.")
            }
        } else {
            items(filteredTrans, key = { it.id }) { trans ->
                val emoji = catEmojis[trans.category] ?: "⚙️"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x0AFFFFFF))
                        .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x14FFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (trans.description.isNotBlank()) trans.description else trans.category,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${trans.date} · ${trans.category}",
                            color = Color.LightGray.copy(0.5f),
                            fontSize = 11.sp
                        )
                    }

                    val prefix = if (trans.isIncome) "+" else "-"
                    val color = if (trans.isIncome) Color(0xFF10B981) else Color(0xFFEF4444)

                    Text(
                        text = "$prefix$${String.format(Locale.getDefault(), "%.2f", trans.amount)}",
                        color = color,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = { onDeleteTransaction(trans.id) },
                        modifier = Modifier.size(24.dp).testTag("delete_trans_${trans.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Delete",
                            tint = Color(0xFFFF6B6B).copy(0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// 6. ENHANCED JOURNAL VIEW (WITH PASt MOOD CARD HISTORY AND EDIT/DELETE DIALOGS)
@Composable
fun JournalTabContent(
    journalEntries: List<JournalEntry>,
    draftText: String,
    selectedMood: String,
    todayDate: String,
    selectedPastEntry: JournalEntry?,
    onSaveDraft: (String, String) -> Unit,
    onSelectPastEntry: (JournalEntry?) -> Unit,
    onUpdateEntry: (Long, String, String, String) -> Unit,
    onDeleteJournal: (Long) -> Unit
) {
    var todayDraft by remember { mutableStateOf(draftText) }
    var todayMood by remember { mutableStateOf(selectedMood) }

    val moods = listOf("😄", "🙂", "😐", "😞", "😡")
    val moodLabels = listOf("Great", "Good", "Okay", "Bad", "Stressed")

    val moodMap = mapOf(
        "Great" to "😄", "Good" to "🙂", "Okay" to "😐", "Bad" to "😞", "Stressed" to "😡"
    )

    // Sync state locally once on startup/refresh
    LaunchedEffect(draftText, selectedMood) {
        todayDraft = draftText
        todayMood = selectedMood
    }

    // Historical dialog viewing & editing of a past entry
    if (selectedPastEntry != null) {
        var editDraftText by remember { mutableStateOf(selectedPastEntry.body) }
        var editMoodLabel by remember { mutableStateOf(selectedPastEntry.mood) }

        Dialog(onDismissRequest = { onSelectPastEntry(null) }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1E1E2F))
                    .border(1.dp, Color(0xFFF953C6).copy(0.3f), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text(
                        text = "Journal Entry Details: ${selectedPastEntry.date}",
                        color = Color(0xFFF953C6),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Mood pick
                    Text("Mood For This Day:", color = Color.White.copy(0.5f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        moodLabels.forEach { mLab ->
                            val active = editMoodLabel == mLab
                            val emo = moodMap[mLab] ?: ""
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) Color(0xFFF953C6).copy(0.2f) else Color(0x0AFFFFFF))
                                    .border(1.dp, if (active) Color(0xFFF953C6) else Color.Transparent, RoundedCornerShape(8.dp))
                                    .clickable { editMoodLabel = mLab },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emo, fontSize = 18.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = editDraftText,
                        onValueChange = { editDraftText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFF953C6),
                            unfocusedBorderColor = Color(0x1AFFFFFF)
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        IconButton(
                            onClick = { 
                                onDeleteJournal(selectedPastEntry.id)
                                onSelectPastEntry(null)
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x1AEF4444))
                                .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(10.dp))
                        ) {
                            Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                        }

                        Button(
                            onClick = { onSelectPastEntry(null) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            border = BorderStroke(1.dp, Color.White.copy(0.3f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Discard", color = Color.White, fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                onUpdateEntry(selectedPastEntry.id, selectedPastEntry.date, editMoodLabel, editDraftText)
                                onSelectPastEntry(null)
                            },
                            modifier = Modifier.weight(1.1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF953C6)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Update Log", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Today journaling layout block
        item {
            GlassCard(
                borderBrush = Brush.linearGradient(listOf(Color(0xFFF953C6).copy(0.3f), Color(0xFFB91D73).copy(0.1f)))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Write In Your Daily Log",
                        color = Color(0xFFF953C6),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Auto-saving...",
                        color = Color.LightGray.copy(0.4f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mood picker selector row
                Text("Select Today's Mood Vibe:", color = Color.White.copy(0.4f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    moodLabels.forEachIndexed { i, mText ->
                        val emoji = moods[i]
                        val isSel = todayMood == mText
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) Color(0xFFF953C6).copy(0.2f) else Color(0x0FFFFFFF))
                                .border(
                                    width = 1.dp,
                                    color = if (isSel) Color(0xFFF953C6) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    todayMood = mText
                                    onSaveDraft(todayMood, todayDraft)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(emoji, fontSize = 20.sp)
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(mText, color = if (isSel) Color.White else Color.White.copy(0.4f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = todayDraft,
                    onValueChange = {
                        todayDraft = it
                        onSaveDraft(todayMood, todayDraft) // Real time autosave trigger
                    },
                    placeholder = { Text("Jot down thoughts, moments, ideas of today...", color = Color.White.copy(0.3f)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .testTag("journal_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0x14FFFFFF),
                        unfocusedContainerColor = Color(0x14FFFFFF),
                        focusedBorderColor = Color(0x4DFFFFFF),
                        unfocusedBorderColor = Color(0x16FFFFFF),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 8
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { onSaveDraft(todayMood, todayDraft) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_journal_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent
                    ),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(listOf(Color(0xFFF953C6), Color(0xFFB91D73)))
                            )
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Lock Today's Journal Entry", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // History list entries
        item {
            Text("Previous Log History", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        val pastEntries = journalEntries.filter { it.date != todayDate }

        if (pastEntries.isEmpty()) {
            item {
                EmptyState(icon = "📓", text = "No past journal logs yet.")
            }
        } else {
            items(pastEntries, key = { it.id }) { past ->
                val emoji = when (past.mood) {
                    "Great" -> "😄"
                    "Good" -> "🙂"
                    "Bad" -> "😞"
                    "Stressed" -> "😡"
                    else -> "😐"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF953C6).copy(0.05f))
                        .border(1.dp, Color(0xFFF953C6).copy(0.15f), RoundedCornerShape(12.dp))
                        .clickable { onSelectPastEntry(past) }
                        .padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(emoji, fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Log Day: ${past.date}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (past.body.isNotBlank()) past.body else "No description",
                            color = Color.White.copy(0.7f),
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Read edit",
                        tint = Color(0xFFF953C6),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// EMPTY STATE TEMPLATE COMPONENT
@Composable
fun EmptyState(icon: String, text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, fontSize = 34.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = text,
                color = Color.White.copy(0.4f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
