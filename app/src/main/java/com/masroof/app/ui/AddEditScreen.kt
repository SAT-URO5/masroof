@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.masroof.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.R
import com.masroof.app.data.CategoryEntity
import com.masroof.app.data.DAY_KEEP
import com.masroof.app.data.TransactionEntity
import com.masroof.app.data.amountDisplay
import com.masroof.app.data.dayLabel
import com.masroof.app.data.isIncome
import com.masroof.app.data.localDateOf
import com.masroof.app.data.minorToInput
import com.masroof.app.data.parseAmountToMinor
import java.time.LocalDate

/**
 * شاشة إضافة / تعديل عملية.
 * الخطوات: اكتب المبلغ بلوحة الأرقام -> (اختياري) اختار التصنيف أو اكتب ملاحظة -> حفظ.
 */
@Composable
fun AddEditScreen(
    editing: TransactionEntity?,
    startAsIncome: Boolean,
    categories: List<CategoryEntity>,
    currency: String,
    lastCategory: String,
    periodStart: Long,
    onSave: (Boolean, Long, String, String, String, Int) -> Unit,
    onDelete: (() -> Unit)?,
    onAddCategory: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalStatusColors.current
    val focus = LocalFocusManager.current
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    var isIncome by remember { mutableStateOf(editing?.isIncome ?: startAsIncome) }
    var amountText by remember {
        mutableStateOf(if (editing != null) minorToInput(editing.amountMinor) else "")
    }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var selectedName by remember {
        mutableStateOf(
            (if (editing != null && !editing.isIncome) editing.categoryName else null)
                ?: categories.firstOrNull { it.name == lastCategory }?.name
                ?: categories.firstOrNull()?.name
                ?: "أخرى"
        )
    }
    var showAddCategory by remember { mutableStateOf(false) }

    val today = remember { LocalDate.now() }
    val originalDate = remember(editing) { editing?.let { localDateOf(it.timestamp) } }
    // 0 = النهاردة، 1 = أمس، DAY_KEEP = سيب التاريخ الأصلي (عند تعديل عملية قديمة)
    var dayChoice by remember {
        mutableIntStateOf(
            when {
                originalDate == null || originalDate == today -> 0
                originalDate == today.minusDays(1) -> 1
                else -> DAY_KEEP
            }
        )
    }
    // "أمس" متاح بس لو داخل الفترة الحالية
    val canPickYesterday = !localDateOf(periodStart).isAfter(today.minusDays(1))

    val amountMinor = parseAmountToMinor(amountText)
    val canSave = amountMinor != null && amountMinor > 0L

    fun pressDigit(d: Char) {
        val dot = amountText.indexOf('.')
        if (dot >= 0) {
            if (amountText.length - dot - 1 >= 2) return
        } else if (amountText.length >= 9) {
            return
        }
        amountText = if (amountText == "0") d.toString() else amountText + d
    }

    fun pressDot() {
        if (!amountText.contains('.')) {
            amountText = if (amountText.isEmpty()) "0." else "$amountText."
        }
    }

    fun pressBackspace() {
        if (amountText.isNotEmpty()) amountText = amountText.dropLast(1)
    }

    fun save() {
        val minor = parseAmountToMinor(amountText)
        if (minor == null || minor <= 0L) return
        val category = categories.firstOrNull { it.name == selectedName }
        val emoji = category?.emoji
            ?: (if (editing != null && editing.categoryName == selectedName) editing.categoryEmoji else null)
            ?: "📦"
        onSave(isIncome, minor, selectedName, emoji, note, dayChoice)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding()
    ) {
        ContentWidth {
            Column(modifier = Modifier.fillMaxSize()) {
                // شريط العنوان
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                    Text(
                        text = if (editing == null) "عملية جديدة" else "تعديل العملية",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف")
                        }
                    }
                }

                // الجزء القابل للتمرير: النوع + المبلغ + التصنيف + الملاحظة + اليوم
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isIncome,
                            onClick = { isIncome = false },
                            label = { Text("مصروف") }
                        )
                        FilterChip(
                            selected = isIncome,
                            onClick = { isIncome = true },
                            label = { Text("دخل / إضافة رصيد") }
                        )
                    }

                    // المبلغ بأرقام كبيرة
                    val numberColor = if (isIncome) colors.income else MaterialTheme.colorScheme.onBackground
                    val display = amountDisplay(amountText)
                    val numberSize = when {
                        display.length <= 9 -> 56.sp
                        display.length <= 12 -> 44.sp
                        else -> 34.sp
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = display,
                            color = if (amountText.isEmpty()) numberColor.copy(alpha = 0.35f) else numberColor,
                            fontSize = numberSize,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = currency,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    if (!isIncome) {
                        Text(
                            text = "التصنيف",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { c ->
                                FilterChip(
                                    selected = c.name == selectedName,
                                    onClick = { selectedName = c.name },
                                    label = { Text(c.emoji + " " + c.name) }
                                )
                            }
                            if (categories.none { it.name == selectedName }) {
                                FilterChip(
                                    selected = true,
                                    onClick = { },
                                    label = { Text(selectedName) }
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = { showAddCategory = true },
                                label = { Text("＋ تصنيف") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 60) note = it },
                        singleLine = true,
                        label = { Text("ملاحظة (اختياري)") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = dayChoice == 0,
                            onClick = { dayChoice = 0 },
                            label = { Text("اليوم") }
                        )
                        if (canPickYesterday || dayChoice == 1) {
                            FilterChip(
                                selected = dayChoice == 1,
                                onClick = { dayChoice = 1 },
                                label = { Text("أمس") }
                            )
                        }
                        if (dayChoice == DAY_KEEP && originalDate != null) {
                            FilterChip(
                                selected = true,
                                onClick = { },
                                label = { Text(dayLabel(originalDate, today)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // الجزء الثابت تحت: لوحة الأرقام + زر الحفظ (لوحة الأرقام بتختفي لما كيبورد الملاحظة يظهر)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!imeVisible) {
                        Keypad(
                            onDigit = { pressDigit(it) },
                            onDot = { pressDot() },
                            onBackspace = { pressBackspace() },
                            onClear = { amountText = "" }
                        )
                    }
                    Button(
                        onClick = { save() },
                        enabled = canSave,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        Text(
                            text = if (editing == null) "حفظ" else "حفظ التعديل",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showAddCategory) {
        AddCategoryDialog(
            onDismiss = { showAddCategory = false },
            onAdd = { name, emoji ->
                onAddCategory(name, emoji)
                selectedName = name
                showAddCategory = false
            }
        )
    }
}

/** لوحة أرقام كبيرة. دايماً من الشمال لليمين (1 2 3) زي التليفون، حتى في الواجهة العربية. */
@Composable
private fun Keypad(
    onDigit: (Char) -> Unit,
    onDot: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("123", "456", "789").forEach { digits ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    digits.forEach { d ->
                        KeyButton(modifier = Modifier.weight(1f), onClick = { onDigit(d) }) {
                            Text(text = d.toString(), fontSize = 26.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyButton(modifier = Modifier.weight(1f), onClick = onDot) {
                    Text(text = ".", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                KeyButton(modifier = Modifier.weight(1f), onClick = { onDigit('0') }) {
                    Text(text = "0", fontSize = 26.sp, fontWeight = FontWeight.Medium)
                }
                // ضغطة = مسح رقم، ضغطة مطولة = مسح الكل
                KeyButton(
                    modifier = Modifier.weight(1f),
                    onClick = onBackspace,
                    onLongClick = onClear
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_backspace),
                        contentDescription = "مسح",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyButton(
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}
