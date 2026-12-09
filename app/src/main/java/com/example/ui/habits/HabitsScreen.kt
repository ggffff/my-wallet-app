package com.example.ui.habits

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.Account
import com.example.data.model.HabitRoutine
import com.example.ui.dialogs.WalletCalendarDatePickerDialog
import com.example.ui.dialogs.WalletDateUtils
import com.example.ui.motion.bounceClick
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.PureWhite
import com.example.util.AppLanguage
import com.example.util.LocalAppCurrency
import com.example.util.LocalAppLanguage
import com.example.util.StringKeys
import com.example.util.appString
import com.example.util.formatCurrency
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val HabitDateFormatter = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
}

private val HabitIconLinearBrush = Brush.linearGradient(listOf(Color(0xFF0070F3), Color(0xFF38BDF8)))
private val HabitIconRadialBrush = Brush.radialGradient(listOf(Color(0xFF38BDF8), Color(0xFF0066FF)))
private val HabitMarkDoneBrush = Brush.horizontalGradient(listOf(Color(0xFF059669), Color(0xFF10B981)))
private val HabitSaveBrush = Brush.horizontalGradient(listOf(Color(0xFF0072FF), Color(0xFF0052FE)))

private data class HabitPresetOption(
    val titleEn: String,
    val titleBn: String,
    val category: String,
    val intervalDays: Int
)

private val HabitPresetOptions = listOf(
    HabitPresetOption("Routine", "রুটিন", "Routine", 30),
    HabitPresetOption("House Rent", "রুম ভাড়া", "Living", 30),
    HabitPresetOption("Vehicle Service", "সার্ভিসিং", "Vehicle", 60),
    HabitPresetOption("Fitness", "জিম", "Health", 30),
    HabitPresetOption("Utility Bills", "বিল", "Utilities", 30)
)

private data class HabitIntervalOption(
    val labelEn: String,
    val labelBn: String,
    val days: Int
)

private val HabitIntervalOptions = listOf(
    HabitIntervalOption("15 Days", "১৫ দিন", 15),
    HabitIntervalOption("1 Month", "১ মাস", 30),
    HabitIntervalOption("2 Months", "২ মাস", 60),
    HabitIntervalOption("3 Months", "৩ মাস", 90),
    HabitIntervalOption("6 Months", "৬ মাস", 180),
    HabitIntervalOption("1 Year", "১ বছর", 365)
)

@Composable
fun HabitsScreen(
    habits: List<HabitRoutine>,
    accounts: List<Account>,
    canAddMore: Boolean = true,
    onLimitReached: () -> Unit = {},
    onAddHabit: (HabitRoutine) -> Unit,
    onMarkCompleted: (HabitRoutine, String?, String?) -> Unit,
    onDeleteHabit: (HabitRoutine) -> Unit
) {
    val isDark = LocalAppTheme.current.isDark
    val language = LocalAppLanguage.current
    val isBangla = language == AppLanguage.BANGLA

    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, THIS_MONTH, UPCOMING
    var showAddDialog by remember { mutableStateOf(false) }
    var habitToComplete by remember { mutableStateOf<HabitRoutine?>(null) }
    var habitToDelete by remember { mutableStateOf<HabitRoutine?>(null) }

    val filteredHabits = remember(habits, selectedFilter) {
        habits.filter { habit ->
            when (selectedFilter) {
                "UPCOMING" -> {
                    val days = (WalletDateUtils.daysFromToday(habit.nextDueDate) ?: 0L).toInt()
                    days in 0..7
                }
                "THIS_MONTH" -> {
                    val days = (WalletDateUtils.daysFromToday(habit.nextDueDate) ?: 0L).toInt()
                    days in 0..31
                }
                else -> true
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("habits_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "habits_header") {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = appString(StringKeys.HABITS),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) PureWhite else Color(0xFF080F20)
                )
            }

            // Summary Card (clean, minimal active routine count)
            item(key = "habits_highlight_card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isDark) Color(0xFF1E3A8A) else Color(0xFFBFDBFE),
                            RoundedCornerShape(24.dp)
                        ),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF0B1733) else Color(0xFFFFFFFF)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(HabitIconLinearBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EventRepeat,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = appString(StringKeys.HABITS_TITLE),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) PureWhite else Color(0xFF080F20)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) Color(0xFF1E293B) else Color(0xFFEFF6FF))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${habits.size} ${appString(StringKeys.ACTIVE_RECORDS)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0066FF)
                            )
                        }
                    }
                }
            }

            // Filter Chips
            item(key = "habits_filters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        "ALL" to if (isBangla) "সবগুলো (${habits.size})" else "All (${habits.size})",
                        "THIS_MONTH" to if (isBangla) "এই মাসে" else "This Month",
                        "UPCOMING" to if (isBangla) "শীঘ্রই (৭ দিন)" else "Soon (7d)"
                    )

                    filters.forEach { (key, label) ->
                        val isSelected = selectedFilter == key
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = key },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = if (isDark) Color(0xFF0F172A) else Color.White,
                                labelColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                                selectedContainerColor = if (isDark) Color(0xFF0070F3) else Color(0xFF0066FF),
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                                selectedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }

            // Habits List
            if (filteredHabits.isEmpty()) {
                item(key = "habits_empty") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF0B1733) else Color.White
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0066FF),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = appString(StringKeys.NO_HABITS),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) PureWhite else Color(0xFF080F20)
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredHabits,
                    key = { it.id },
                    contentType = { "habit_item" }
                ) { habit ->
                    HabitCardItem(
                        habit = habit,
                        isDark = isDark,
                        onMarkDone = { habitToComplete = habit },
                        onDelete = { habitToDelete = habit }
                    )
                }
            }

            item(key = "habits_bottom_spacer") {
                Spacer(modifier = Modifier.height(96.dp))
            }
        }

        // Floating Action Button
        FloatingActionButton(
            onClick = {
                if (canAddMore) {
                    showAddDialog = true
                } else {
                    onLimitReached()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .bounceClick()
                .testTag("add_habit_fab"),
            containerColor = if (isDark) Color(0xFF0070F3) else Color(0xFF0066FF),
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
            shape = CircleShape
        ) {
            Icon(Icons.Default.Add, contentDescription = appString(StringKeys.ADD_HABIT), modifier = Modifier.size(28.dp))
        }
    }

    // Add Habit Dialog
    if (showAddDialog) {
        AddHabitDialog(
            onDismiss = { showAddDialog = false },
            onSave = { newHabit ->
                onAddHabit(newHabit)
                showAddDialog = false
            }
        )
    }

    // Mark Done Confirmation Dialog
    if (habitToComplete != null) {
        MarkHabitDoneDialog(
            habit = habitToComplete!!,
            accounts = accounts,
            onDismiss = { habitToComplete = null },
            onConfirm = { completionDate, costAccId ->
                onMarkCompleted(habitToComplete!!, completionDate, costAccId)
                habitToComplete = null
            }
        )
    }

    // Delete Confirmation Dialog
    if (habitToDelete != null) {
        AlertDialog(
            onDismissRequest = { habitToDelete = null },
            title = { Text(if (isBangla) "রুটিন মুছে ফেলবেন?" else "Delete Routine?") },
            text = {
                Text(
                    if (isBangla) "\"${habitToDelete!!.title}\" রুটিনটি মুছে ফেলতে চান?"
                    else "Are you sure you want to delete \"${habitToDelete!!.title}\"?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteHabit(habitToDelete!!)
                        habitToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text(appString(StringKeys.DELETE))
                }
            },
            dismissButton = {
                TextButton(onClick = { habitToDelete = null }) {
                    Text(appString(StringKeys.CANCEL))
                }
            }
        )
    }
}

@Composable
private fun HabitCardItem(
    habit: HabitRoutine,
    isDark: Boolean,
    onMarkDone: () -> Unit,
    onDelete: () -> Unit
) {
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current
    val isBangla = language == AppLanguage.BANGLA
    val daysRemaining = remember(habit.nextDueDate) {
        (WalletDateUtils.daysFromToday(habit.nextDueDate) ?: 0L).toInt()
    }

    val (badgeText, badgeColor) = when {
        daysRemaining < 0 -> {
            val label = if (isBangla) "মেয়াদ শেষ (${-daysRemaining} দিন)" else "Overdue (${-daysRemaining}d)"
            label to ExpenseRed
        }
        daysRemaining == 0 -> {
            val label = if (isBangla) "আজকেই সময়" else "Due Today"
            label to IncomeGreen
        }
        daysRemaining <= 7 -> {
            val label = if (isBangla) "$daysRemaining দিন বাকি" else "$daysRemaining days left"
            label to Color(0xFFF59E0B)
        }
        else -> {
            val label = if (isBangla) "$daysRemaining দিন বাকি" else "$daysRemaining days left"
            label to (if (isDark) Color(0xFF38BDF8) else Color(0xFF0066FF))
        }
    }

    val displayInterval = remember(habit.intervalDays, habit.intervalLabel, isBangla) {
        val matched = HabitIntervalOptions.firstOrNull { it.days == habit.intervalDays }
        when {
            matched != null -> if (isBangla) matched.labelBn else matched.labelEn
            habit.intervalLabel.isNotBlank() -> habit.intervalLabel
            else -> if (isBangla) "${habit.intervalDays} দিন" else "${habit.intervalDays} Days"
        }
    }

    val iconVector = getCategoryIcon(habit.category, habit.title)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isDark) Color(0xFF1E3A8A) else Color(0xFFBFDBFE),
                RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF0B1733) else Color.White
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Category Icon, Title, Days Remaining Badge, Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(HabitIconRadialBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) PureWhite else Color(0xFF080F20)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isBangla) "প্রতি $displayInterval" else "Every $displayInterval",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0066FF)
                            )
                            if (habit.estimatedCost > 0) {
                                val formattedCost = formatCurrency(habit.estimatedCost, currency)
                                Text(
                                    text = if (isBangla) " • আনুমানিক $formattedCost" else " • Est. $formattedCost",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }

                // Days remaining badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeColor.copy(alpha = if (isDark) 0.2f else 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = badgeColor
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = appString(StringKeys.DELETE),
                        tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Dates Box (Previous Done Date vs Next Due Date)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC))
                    .border(
                        1.dp,
                        if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Last Completed
                Column {
                    Text(
                        text = appString(StringKeys.LAST_DONE),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                    )
                    Text(
                        text = if (habit.lastDoneDate.isNotBlank()) habit.lastDoneDate else if (isBangla) "এখনো হয়নি" else "Not done yet",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDark) PureWhite else Color(0xFF080F20)
                    )
                }

                // Repeat Indicator
                Icon(
                    imageVector = Icons.Default.Repeat,
                    contentDescription = null,
                    tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0066FF),
                    modifier = Modifier.size(18.dp)
                )

                // Next Due
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = appString(StringKeys.NEXT_DUE),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                    )
                    Text(
                        text = habit.nextDueDate,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (daysRemaining <= 0) ExpenseRed else (if (isDark) PureWhite else Color(0xFF080F20))
                        )
                    )
                }
            }

            if (habit.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = habit.note,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action: Mark Done button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(HabitMarkDoneBrush)
                    .clickable { onMarkDone() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBangla) "সম্পন্ন করেছি" else appString(StringKeys.MARK_DONE),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
            }
        }
    }
}

/**
 * Standardized Add Routine / Habit Dialog matching AddTransactionDialog / AddGoalDialog / AddBillDialog.
 */
@Composable
private fun AddHabitDialog(
    onDismiss: () -> Unit,
    onSave: (HabitRoutine) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        val activeTheme = LocalAppTheme.current
        val isDark = activeTheme.isDark
        val language = LocalAppLanguage.current
        val currency = LocalAppCurrency.current
        val isBangla = language == AppLanguage.BANGLA
        val focusManager = LocalFocusManager.current
        val scrollState = rememberScrollState()

        val todayStr = remember {
            val fmt = HabitDateFormatter.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US)
            fmt.format(Date())
        }

        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Routine") }
        var lastDoneDate by remember { mutableStateOf(todayStr) }
        var intervalDays by remember { mutableStateOf(30) }
        var intervalLabel by remember { mutableStateOf("1 Month") }
        var estimatedCostText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var isSubmitting by remember { mutableStateOf(false) }

        var isTitleFocused by remember { mutableStateOf(false) }
        var isCostFocused by remember { mutableStateOf(false) }
        var isNoteFocused by remember { mutableStateOf(false) }
        var showLastDoneDatePicker by remember { mutableStateOf(false) }

        val nextCalculatedDate = remember(lastDoneDate, intervalDays) {
            calculateNextDateString(lastDoneDate, intervalDays)
        }

        val cardBg = if (isDark) Color(0xFF0B1736) else Color.White
        val cardBorder = if (isDark) Color(0xFF1E3A8A) else Color(0xFFE2E8F0)
        val textPrimary = if (isDark) Color.White else Color(0xFF080F20)
        val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
        val brandBlue = Color(0xFF0066FF)
        val cyanAccent = Color(0xFF38BDF8)
        val activeAccent = if (isDark) cyanAccent else brandBlue
        val badgeBg = if (isDark) Color(0xFF132854) else Color(0xFFEBF4FF)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .heightIn(max = 680.dp)
                .testTag("add_habit_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            shadowElevation = 0.dp,
            border = BorderStroke(1.2.dp, cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                // TOP HEADER (Fixed): Title + Icon Badge + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = appString(StringKeys.ADD_HABIT),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            letterSpacing = 0.2.sp
                        ),
                        color = textPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_habit_title")
                    )

                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .padding(end = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(HabitIconLinearBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EventRepeat,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 0.dp,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .size(18.dp)
                                .align(Alignment.BottomEnd)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = brandBlue,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = badgeBg,
                        modifier = Modifier
                            .size(34.dp)
                            .bounceClick()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // FORM BODY (Fits without scrolling; scrolls only if viewport/keyboard constrains height)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(scrollState)
                ) {
                    // CATEGORY PRESETS (Horizontal Scroll)
                    Text(
                        text = appString(StringKeys.CATEGORY),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = textSecondary,
                        modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(HabitPresetOptions, key = { it.titleEn }) { preset ->
                            val displayName = if (isBangla) preset.titleBn else preset.titleEn
                            val isSelected = category == preset.category &&
                                (title.equals(preset.titleEn, ignoreCase = true) || title.equals(preset.titleBn, ignoreCase = true))
                            Surface(
                                onClick = {
                                    title = displayName
                                    category = preset.category
                                    intervalDays = preset.intervalDays
                                    val matchedOpt = HabitIntervalOptions.firstOrNull { it.days == preset.intervalDays }
                                    intervalLabel = matchedOpt?.labelEn ?: "${preset.intervalDays} Days"
                                    errorMessage = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) (if (isDark) Color(0xFF0F265C) else Color(0xFFEBF4FF)) else cardBg,
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) activeAccent else cardBorder),
                                modifier = Modifier.bounceClick()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, null, tint = activeAccent, modifier = Modifier.size(12.dp))
                                    }
                                    Text(
                                        text = displayName,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) activeAccent else textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // INTERVAL SELECTION (Horizontal Scroll)
                    Text(
                        text = appString(StringKeys.INTERVAL),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = textSecondary,
                        modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(HabitIntervalOptions, key = { it.days }) { opt ->
                            val isSelected = intervalDays == opt.days
                            val optText = if (isBangla) opt.labelBn else opt.labelEn
                            Surface(
                                onClick = {
                                    intervalDays = opt.days
                                    intervalLabel = opt.labelEn
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) (if (isDark) Color(0xFF0F265C) else Color(0xFFEBF4FF)) else cardBg,
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) activeAccent else cardBorder),
                                modifier = Modifier.bounceClick()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, null, tint = activeAccent, modifier = Modifier.size(12.dp))
                                    }
                                    Text(
                                        text = optText,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) activeAccent else textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // INPUT FIELDS
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Field 1: Routine Name *
                        HabitCompactInputField(
                            isFocused = isTitleFocused,
                            icon = {
                                Icon(Icons.Default.Edit, null, tint = activeAccent, modifier = Modifier.size(20.dp))
                            },
                            content = {
                                BasicTextField(
                                    value = title,
                                    onValueChange = {
                                        title = it
                                        if (it.isNotBlank()) errorMessage = null
                                    },
                                    textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textPrimary),
                                    cursorBrush = SolidColor(activeAccent),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isTitleFocused = it.isFocused }
                                        .testTag("habit_title_input"),
                                    decorationBox = { innerTextField ->
                                        if (title.isEmpty()) {
                                            Text("${appString(StringKeys.ROUTINE_NAME)} *", style = TextStyle(fontSize = 14.sp, color = textSecondary))
                                        }
                                        innerTextField()
                                    }
                                )
                            },
                            trailing = {
                                if (title.isNotEmpty()) {
                                    IconButton(onClick = { title = "" }) {
                                        Icon(Icons.Default.Clear, "Clear", tint = textSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            activeAccent = activeAccent,
                            badgeBg = badgeBg
                        )

                        // Field 2: Last Completed Date (Calendar Picker Only)
                        HabitCompactInputField(
                            isFocused = showLastDoneDatePicker,
                            icon = {
                                Icon(Icons.Default.CalendarToday, null, tint = activeAccent, modifier = Modifier.size(18.dp))
                            },
                            content = {
                                Column {
                                    Text(
                                        text = appString(StringKeys.LAST_DONE),
                                        style = TextStyle(fontSize = 10.sp, color = textSecondary)
                                    )
                                    Text(
                                        text = lastDoneDate,
                                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                                    )
                                }
                            },
                            trailing = {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Open Calendar",
                                    tint = activeAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            activeAccent = activeAccent,
                            badgeBg = badgeBg,
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .testTag("habit_date_input")
                                .clickable {
                                    focusManager.clearFocus()
                                    showLastDoneDatePicker = true
                                }
                        )

                        // Next Due Date pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = IncomeGreen.copy(alpha = if (isDark) 0.14f else 0.10f),
                            border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.25f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = appString(StringKeys.NEXT_DUE),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = IncomeGreen
                                )
                                Text(
                                    text = nextCalculatedDate,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = IncomeGreen
                                )
                            }
                        }

                        // Field 3: Estimated Cost (Optional)
                        HabitCompactInputField(
                            isFocused = isCostFocused,
                            icon = {
                                Icon(painterResource(R.drawable.ic_coins_stack), null, tint = activeAccent, modifier = Modifier.size(22.dp))
                            },
                            content = {
                                BasicTextField(
                                    value = estimatedCostText,
                                    onValueChange = {
                                        estimatedCostText = it.filter { char -> char.isDigit() || char == '.' }
                                        errorMessage = null
                                    },
                                    textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textPrimary),
                                    cursorBrush = SolidColor(activeAccent),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isCostFocused = it.isFocused }
                                        .testTag("habit_cost_input"),
                                    decorationBox = { innerTextField ->
                                        if (estimatedCostText.isEmpty()) {
                                            val optionalLabel = if (isBangla) {
                                                "${appString(StringKeys.ESTIMATED_COST)} (${currency.symbol} ${currency.code} - ঐচ্ছিক)"
                                            } else {
                                                "${appString(StringKeys.ESTIMATED_COST)} (${currency.symbol} ${currency.code} - Optional)"
                                            }
                                            Text(optionalLabel, style = TextStyle(fontSize = 13.sp, color = textSecondary))
                                        }
                                        innerTextField()
                                    }
                                )
                            },
                            trailing = {
                                if (estimatedCostText.isNotEmpty()) {
                                    IconButton(onClick = { estimatedCostText = "" }) {
                                        Icon(Icons.Default.Clear, "Clear", tint = textSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            activeAccent = activeAccent,
                            badgeBg = badgeBg
                        )

                        // Field 4: Note (Optional)
                        HabitCompactInputField(
                            isFocused = isNoteFocused,
                            icon = {
                                Icon(Icons.Default.Description, null, tint = activeAccent, modifier = Modifier.size(20.dp))
                            },
                            content = {
                                BasicTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textPrimary),
                                    cursorBrush = SolidColor(activeAccent),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isNoteFocused = it.isFocused }
                                        .testTag("habit_note_input"),
                                    decorationBox = { innerTextField ->
                                        if (note.isEmpty()) {
                                            Text(appString(StringKeys.NOTE), style = TextStyle(fontSize = 13.sp, color = textSecondary))
                                        }
                                        innerTextField()
                                    }
                                )
                            },
                            trailing = {
                                if (note.isNotEmpty()) {
                                    IconButton(onClick = { note = "" }) {
                                        Icon(Icons.Default.Clear, "Clear", tint = textSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            activeAccent = activeAccent,
                            badgeBg = badgeBg
                        )
                    }
                }

                // FIXED FOOTER: Inline Error + Cancel / Save Buttons (Always visible without scrolling)
                AnimatedVisibility(
                    visible = errorMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        text = errorMessage ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(top = 8.dp, start = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // CANCEL
                    Surface(
                        onClick = { if (!isSubmitting) onDismiss() },
                        shape = RoundedCornerShape(24.dp),
                        color = cardBg,
                        border = BorderStroke(1.5.dp, brandBlue),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .bounceClick()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Cancel, null, tint = activeAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appString(StringKeys.CANCEL),
                                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = activeAccent)
                            )
                        }
                    }

                    // SAVE
                    Surface(
                        onClick = {
                            if (isSubmitting) return@Surface

                            if (title.trim().isBlank()) {
                                errorMessage = if (isBangla) "অনুগ্রহ করে রুটিনের নাম লিখুন।" else "Please enter a routine name."
                                return@Surface
                            }

                            val parsedCost = if (estimatedCostText.isBlank()) {
                                0.0
                            } else {
                                val v = estimatedCostText.toDoubleOrNull()
                                if (v == null || v <= 0.0) {
                                    errorMessage = if (isBangla) "অনুগ্রহ করে সঠিক খরচ লিখুন।" else "Please enter a valid cost."
                                    return@Surface
                                }
                                v
                            }

                            isSubmitting = true
                            val newHabit = HabitRoutine(
                                title = title.trim(),
                                category = category.trim(),
                                lastDoneDate = lastDoneDate.trim(),
                                nextDueDate = nextCalculatedDate,
                                intervalDays = intervalDays,
                                intervalLabel = intervalLabel,
                                estimatedCost = parsedCost,
                                note = note.trim(),
                                totalTimesCompleted = 1
                            )
                            onSave(newHabit)
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .bounceClick()
                            .testTag("save_habit_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(HabitSaveBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Save, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = appString(StringKeys.SAVE),
                                        style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showLastDoneDatePicker) {
            WalletCalendarDatePickerDialog(
                selectedDateStr = lastDoneDate,
                onDateSelected = { pickedDate -> lastDoneDate = pickedDate },
                onDismiss = { showLastDoneDatePicker = false },
                confirmLabel = appString(StringKeys.CONFIRM),
                cancelLabel = appString(StringKeys.CANCEL)
            )
        }
    }
}

@Composable
private fun MarkHabitDoneDialog(
    habit: HabitRoutine,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onConfirm: (String?, String?) -> Unit
) {
    val activeTheme = LocalAppTheme.current
    val isDark = activeTheme.isDark
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current
    val isBangla = language == AppLanguage.BANGLA

    val todayStr = remember {
        val fmt = HabitDateFormatter.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.format(Date())
    }
    var completionDate by remember { mutableStateOf(todayStr) }
    var showCompletionDatePicker by remember { mutableStateOf(false) }
    var deductFromAccount by remember { mutableStateOf(accounts.isNotEmpty() && habit.estimatedCost > 0) }
    var selectedAccountId by remember { mutableStateOf<String?>(accounts.firstOrNull()?.id) }

    val nextDate = remember(completionDate, habit.intervalDays) {
        calculateNextDateString(completionDate, habit.intervalDays)
    }

    val cardBg = if (isDark) Color(0xFF0B1736) else Color.White
    val cardBorder = if (isDark) Color(0xFF1E3A8A) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF080F20)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val brandBlue = Color(0xFF0066FF)
    val cyanAccent = Color(0xFF38BDF8)
    val activeAccent = if (isDark) cyanAccent else brandBlue
    val badgeBg = if (isDark) Color(0xFF132854) else Color(0xFFEBF4FF)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            shadowElevation = 0.dp,
            border = BorderStroke(1.2.dp, cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(StringKeys.MARK_DONE_CONFIRM),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            ),
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = activeAccent
                        )
                    }

                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = badgeBg,
                        modifier = Modifier
                            .size(36.dp)
                            .bounceClick()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Close, "Close", tint = textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Completion Date selector
                HabitCompactInputField(
                    isFocused = showCompletionDatePicker,
                    icon = {
                        Icon(Icons.Default.CalendarToday, null, tint = activeAccent, modifier = Modifier.size(20.dp))
                    },
                    content = {
                        Column {
                            Text(
                                text = if (isBangla) "সম্পন্নের তারিখ" else "Completion Date",
                                style = TextStyle(fontSize = 11.sp, color = textSecondary)
                            )
                            Text(
                                text = completionDate,
                                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                            )
                        }
                    },
                    trailing = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Open Calendar",
                            tint = activeAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    activeAccent = activeAccent,
                    badgeBg = badgeBg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showCompletionDatePicker = true }
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IncomeGreen.copy(alpha = if (isDark) 0.14f else 0.10f),
                    border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.25f)),
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = appString(StringKeys.NEXT_DUE),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = IncomeGreen
                        )
                        Text(
                            text = nextDate,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = IncomeGreen
                        )
                    }
                }

                if (habit.estimatedCost > 0 && accounts.isNotEmpty()) {
                    val costFormatted = formatCurrency(habit.estimatedCost, currency)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { deductFromAccount = !deductFromAccount }
                        ) {
                            Checkbox(
                                checked = deductFromAccount,
                                onCheckedChange = { deductFromAccount = it }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isBangla) {
                                    "ওয়ালেট থেকে $costFormatted কর্তন করুন"
                                } else {
                                    "Deduct $costFormatted from account"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = textPrimary
                            )
                        }

                        if (deductFromAccount) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(accounts.take(4), key = { it.id }) { acc ->
                                    val isSelected = selectedAccountId == acc.id
                                    Surface(
                                        onClick = { selectedAccountId = acc.id },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) (if (isDark) Color(0xFF0F265C) else Color(0xFFEBF4FF)) else cardBg,
                                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) activeAccent else cardBorder),
                                        modifier = Modifier.bounceClick()
                                    ) {
                                        Text(
                                            text = acc.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) activeAccent else textPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(24.dp),
                        color = cardBg,
                        border = BorderStroke(1.5.dp, brandBlue),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .bounceClick()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Cancel, null, tint = activeAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appString(StringKeys.CANCEL),
                                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = activeAccent)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            onConfirm(
                                completionDate.ifBlank { todayStr },
                                if (deductFromAccount) selectedAccountId else null
                            )
                        },
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .bounceClick()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(HabitMarkDoneBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = appString(StringKeys.CONFIRM),
                                    style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCompletionDatePicker) {
        WalletCalendarDatePickerDialog(
            selectedDateStr = completionDate,
            onDateSelected = { pickedDate -> completionDate = pickedDate },
            onDismiss = { showCompletionDatePicker = false },
            confirmLabel = appString(StringKeys.CONFIRM),
            cancelLabel = appString(StringKeys.CANCEL)
        )
    }
}

@Composable
private fun HabitCompactInputField(
    isFocused: Boolean,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit,
    trailing: @Composable () -> Unit = {},
    cardBg: Color,
    cardBorder: Color,
    activeAccent: Color,
    badgeBg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, if (isFocused) activeAccent else cardBorder),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(modifier = Modifier.weight(1f)) {
                content()
            }

            trailing()
        }
    }
}

private fun getCategoryIcon(category: String, title: String): ImageVector {
    val lower = "$category $title".lowercase()
    return when {
        lower.contains("chul") || lower.contains("hair") || lower.contains("cut") -> Icons.Default.ContentCut
        lower.contains("bike") || lower.contains("motor") || lower.contains("car") || lower.contains("vehicle") -> Icons.Default.PedalBike
        lower.contains("room") || lower.contains("rent") || lower.contains("house") -> Icons.Default.Home
        lower.contains("gym") || lower.contains("fit") || lower.contains("workout") -> Icons.Default.FitnessCenter
        lower.contains("medicine") || lower.contains("med") || lower.contains("health") -> Icons.Default.Medication
        lower.contains("wifi") || lower.contains("internet") || lower.contains("bill") -> Icons.Default.Wifi
        else -> Icons.Default.EventRepeat
    }
}

private fun calculateNextDateString(fromDateStr: String, intervalDays: Int): String {
    return try {
        val sdf = HabitDateFormatter.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        if (fromDateStr.isNotBlank()) {
            val parsed = sdf.parse(fromDateStr)
            if (parsed != null) cal.time = parsed
        }
        cal.add(Calendar.DAY_OF_YEAR, intervalDays.coerceAtLeast(1))
        sdf.format(cal.time)
    } catch (_: Exception) {
        fromDateStr
    }
}
