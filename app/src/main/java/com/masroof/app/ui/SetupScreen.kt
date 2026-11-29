@file:OptIn(ExperimentalMaterial3Api::class)

package com.masroof.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.data.BudgetMode
import com.masroof.app.data.minorToInput
import com.masroof.app.data.parseAmountToMinor

/**
 * أول شاشة بتظهر (first = true) لاختيار نظام التتبع والمبلغ،
 * وبتتفتح تاني من الإعدادات لتعديل الميزانية.
 */
@Composable
fun SetupScreen(
    first: Boolean,
    initialMode: BudgetMode,
    initialBudgetMinor: Long,
    currency: String,
    onSave: (BudgetMode, Long) -> Unit,
    onBack: (() -> Unit)?
) {
    var mode by remember { mutableStateOf(initialMode) }
    var amountText by remember {
        mutableStateOf(if (initialBudgetMinor > 0L) minorToInput(initialBudgetMinor) else "")
    }
    val focus = LocalFocusManager.current
    val minor = parseAmountToMinor(amountText)
    val valid = minor != null && minor > 0L

    val amountLabel = when (mode) {
        BudgetMode.BALANCE -> "رصيدك الحالي"
        BudgetMode.WEEKLY -> "ميزانية الأسبوع"
        BudgetMode.MONTHLY -> "ميزانية الشهر"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
    ) {
        ContentWidth {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                }
                Text(
                    text = if (first) "أهلاً بيك 👋" else "تعديل الميزانية",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = if (first) {
                        "اختار طريقة التتبع وحط المبلغ. تقدر تغيّرهم في أي وقت من الإعدادات."
                    } else {
                        "غيّر نظام التتبع أو المبلغ. العمليات المسجلة بتفضل زي ما هي."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ModeCard(
                    mode = BudgetMode.BALANCE,
                    title = "رصيد كلي",
                    subtitle = "عندي مبلغ معين وبصرف منه لحد ما يخلص",
                    selected = mode,
                    onSelect = { mode = it }
                )
                ModeCard(
                    mode = BudgetMode.WEEKLY,
                    title = "ميزانية أسبوعية",
                    subtitle = "مبلغ ثابت لكل أسبوع",
                    selected = mode,
                    onSelect = { mode = it }
                )
                ModeCard(
                    mode = BudgetMode.MONTHLY,
                    title = "ميزانية شهرية",
                    subtitle = "مبلغ ثابت لكل شهر",
                    selected = mode,
                    onSelect = { mode = it }
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { v ->
                        amountText = v.filter { it.isDigit() || it == '.' || it == '\u066B' }.take(12)
                    },
                    label = { Text(amountLabel) },
                    singleLine = true,
                    suffix = { Text(currency) },
                    textStyle = LocalTextStyle.current.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        if (minor != null && minor > 0L) onSave(mode, minor)
                    },
                    enabled = valid,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                ) {
                    Text(
                        text = if (first) "ابدأ" else "حفظ",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    mode: BudgetMode,
    title: String,
    subtitle: String,
    selected: BudgetMode,
    onSelect: (BudgetMode) -> Unit
) {
    val isSelected = mode == selected
    val scheme = MaterialTheme.colorScheme
    Card(
        onClick = { onSelect(mode) },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHigh
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) scheme.primary else scheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = isSelected, onClick = null)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}
