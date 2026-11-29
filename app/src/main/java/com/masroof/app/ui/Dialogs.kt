@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.masroof.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.data.AppSettings
import com.masroof.app.data.BudgetMode
import com.masroof.app.data.Summary
import com.masroof.app.data.formatMoney

private val EMOJI_CHOICES = listOf(
    "🍔", "☕", "🚗", "🎬", "🛒", "🏠", "💊", "📱",
    "🎁", "👕", "📚", "⚽", "✈️", "💡", "🐱", "📦"
)

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun CurrencyDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("العملة") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 8) text = it },
                singleLine = true,
                label = { Text("رمز العملة (مثال: ج.م أو SAR)") }
            )
        },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { onSave(text.trim()) }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun AddCategoryDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(EMOJI_CHOICES.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تصنيف جديد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    singleLine = true,
                    label = { Text("اسم التصنيف") },
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EMOJI_CHOICES.forEach { e ->
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (e == emoji) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable { emoji = e },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = e, fontSize = 22.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onAdd(name.trim(), emoji) }) {
                Text("إضافة")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

/** بدء فترة جديدة: بتصفّر المصروف والدخل، والعمليات القديمة بتفضل في السجل. */
@Composable
fun NewPeriodDialog(
    settings: AppSettings,
    summary: Summary,
    onConfirm: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val currency = settings.currency
    val isBalance = settings.mode == BudgetMode.BALANCE
    var carry by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بدء فترة جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("هيتم تصفير المصروف والدخل، والعمليات القديمة هتفضل محفوظة في السجل.")
                if (isBalance) {
                    Text("هتبدأ برصيد ${formatMoney(summary.remainingMinor)} $currency (المتبقي حالياً).")
                } else {
                    FilterChip(
                        selected = !carry,
                        onClick = { carry = false },
                        label = { Text("ميزانية جديدة: ${formatMoney(settings.budgetMinor)} $currency") }
                    )
                    FilterChip(
                        selected = carry,
                        onClick = { carry = true },
                        label = { Text("الميزانية + المتبقي (${formatMoney(summary.remainingMinor)}) $currency") }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(carry) }) { Text("ابدأ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
