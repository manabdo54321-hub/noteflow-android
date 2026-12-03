package com.noteflow.app.features.expenses.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.features.expenses.data.local.ExpenseEntity
import com.noteflow.app.features.expenses.domain.ExpenseMath
import com.noteflow.app.features.expenses.domain.ExpenseSummary

private val BgColor = Color(0xFF131313)
private val SurfaceColor = Color(0xFF1C1B1B)
private val PrimaryColor = Color(0xFFCABEFF)
private val OnSurfaceVariant = Color(0xFFC8C5CD)

private val MONTHS = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    onBack: () -> Unit,
    viewModel: ExpensesViewModel = hiltViewModel()
) {
    val month by viewModel.month.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val summary by viewModel.summary.collectAsState()
    var showAdd by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = BgColor,
            topBar = {
                TopAppBar(
                    title = { Text("المصاريف", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "رجوع", tint = Color.White)
                        }
                    },
                    actions = {
                        IconButton(onClick = { showAdd = true }, modifier = Modifier.testTag("expense_add")) {
                            Icon(Icons.Default.Add, contentDescription = "مصروف جديد", tint = PrimaryColor)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BgColor)
                )
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                MonthSwitcher(
                    label = "${MONTHS[month.monthValue - 1]} ${month.year}",
                    onPrevious = { viewModel.previousMonth() },
                    onNext = { viewModel.nextMonth() }
                )
                Spacer(modifier = Modifier.height(10.dp))
                ExpensesBody(summary, expenses, onDelete = { viewModel.delete(it) })
            }
        }

        if (showAdd) {
            AddExpenseDialog(
                onDismiss = { showAdd = false },
                onSave = { amount, category, note, onInvalid ->
                    viewModel.add(amount, category, note) { ok ->
                        if (ok) showAdd = false else onInvalid()
                    }
                }
            )
        }
    }
}

@Composable
private fun MonthSwitcher(label: String, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(onClick = onPrevious, modifier = Modifier.testTag("expense_prev_month")) {
            Text("الشهر اللي فات", color = PrimaryColor, fontSize = 12.sp)
        }
        Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        TextButton(onClick = onNext, modifier = Modifier.testTag("expense_next_month")) {
            Text("الشهر الجاي", color = PrimaryColor, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ExpensesBody(
    summary: ExpenseSummary,
    expenses: List<ExpenseEntity>,
    onDelete: (Long) -> Unit
) {
    if (expenses.isEmpty()) {
        Spacer(modifier = Modifier.height(50.dp))
        Text("مفيش مصاريف الشهر ده", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(6.dp))
        Text("اضغط + وسجّل أول مصروف.", color = OnSurfaceVariant, fontSize = 12.sp)
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("expense_list")) {
        item { SummaryCard(summary) }
        items(expenses, key = { it.id }) { expense ->
            ExpenseRow(expense, onDelete = { onDelete(expense.id) })
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun SummaryCard(summary: ExpenseSummary) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceColor)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("إجمالي الشهر", color = OnSurfaceVariant, fontSize = 12.sp)
        Text(
            ExpenseMath.format(summary.totalMinor),
            color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("expense_total")
        )
        summary.categories.forEach { share ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${share.category} (${share.percent}%)", color = OnSurfaceVariant, fontSize = 13.sp)
                Text(ExpenseMath.format(share.totalMinor), color = Color.White, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun ExpenseRow(expense: ExpenseEntity, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceColor)
            .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                if (expense.note.isBlank()) expense.category else "${expense.category} · ${expense.note}",
                color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium
            )
            Text(expense.dateKey, color = OnSurfaceVariant, fontSize = 11.sp)
        }
        Text(ExpenseMath.format(expense.amountMinor), color = PrimaryColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = OnSurfaceVariant)
        }
    }
}
