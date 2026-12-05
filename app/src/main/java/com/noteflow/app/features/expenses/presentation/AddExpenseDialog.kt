package com.noteflow.app.features.expenses.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noteflow.app.features.expenses.domain.ExpenseMath

private val SurfaceColor = Color(0xFF1C1B1B)
private val PrimaryColor = Color(0xFFCABEFF)
private val OnSurfaceVariant = Color(0xFFC8C5CD)

/** دايلوج إضافة مصروف: المبلغ + الفئة (اختيار) + ملاحظة اختيارية. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (amount: String, category: String, note: String, onInvalid: () -> Unit) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseMath.CATEGORIES.first()) }
    var note by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceColor,
        title = { Text("مصروف جديد", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; invalid = false },
                    singleLine = true,
                    isError = invalid,
                    label = { Text(if (invalid) "المبلغ مش صحيح" else "المبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("expense_amount")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpenseMath.CATEGORIES.forEach { name ->
                        FilterChip(
                            selected = category == name,
                            onClick = { category = name },
                            label = { Text(name, fontSize = 12.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    singleLine = true,
                    label = { Text("ملاحظة (اختياري)") }
                )
            }
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("expense_save"),
                onClick = { onSave(amount, category, note) { invalid = true } }
            ) { Text("احفظ", color = PrimaryColor) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = OnSurfaceVariant) }
        }
    )
}
