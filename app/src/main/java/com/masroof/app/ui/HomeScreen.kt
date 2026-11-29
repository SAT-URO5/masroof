@file:OptIn(ExperimentalMaterial3Api::class)

package com.masroof.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.data.AppSettings
import com.masroof.app.data.BudgetMode
import com.masroof.app.data.Status
import com.masroof.app.data.Summary
import com.masroof.app.data.TransactionEntity
import com.masroof.app.data.formatMoney

@Composable
fun HomeScreen(
    settings: AppSettings,
    summary: Summary,
    transactions: List<TransactionEntity>,
    snackbarHostState: SnackbarHostState,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onEdit: (TransactionEntity) -> Unit,
    onDelete: (TransactionEntity) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleDark: () -> Unit,
    onStartNewPeriod: (Boolean) -> Unit
) {
    var showNewPeriod by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(text = "مصروفي", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                actions = {
                    IconButton(onClick = onToggleDark) {
                        Text(text = if (settings.darkMode) "☀️" else "🌙", fontSize = 20.sp)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "الإعدادات")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExtendedFloatingActionButton(
                    onClick = onAddIncome,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(text = "دخل / إضافة رصيد")
                }
                ExtendedFloatingActionButton(
                    onClick = onAddExpense,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(text = "مصروف جديد", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { inner ->
        ContentWidth(modifier = Modifier.padding(inner)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 190.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "hero") {
                    HeroCard(
                        settings = settings,
                        sum = summary,
                        onNewPeriod = { showNewPeriod = true }
                    )
                }
                item(key = "recent-title") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "آخر العمليات",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (transactions.isNotEmpty()) {
                            TextButton(onClick = onOpenHistory) { Text("عرض الكل") }
                        }
                    }
                }
                if (transactions.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            emoji = "📒",
                            title = "لسه مفيش عمليات",
                            subtitle = "اضغط «مصروف جديد» وسجّل أول مصروف في ثواني."
                        )
                    }
                } else {
                    items(transactions.take(10), key = { it.id }) { tx ->
                        SwipeableTransactionRow(
                            tx = tx,
                            currency = settings.currency,
                            onEdit = { onEdit(tx) },
                            onDelete = { onDelete(tx) }
                        )
                    }
                }
            }
        }
    }

    if (showNewPeriod) {
        NewPeriodDialog(
            settings = settings,
            summary = summary,
            onConfirm = { carry ->
                onStartNewPeriod(carry)
                showNewPeriod = false
            },
            onDismiss = { showNewPeriod = false }
        )
    }
}

/** الكارت الأساسي: "المتبقي الآن" بخط كبير + مؤشر الحالة + ملخص سريع. */
@Composable
private fun HeroCard(settings: AppSettings, sum: Summary, onNewPeriod: () -> Unit) {
    val status = LocalStatusColors.current
    val accent = when (sum.status) {
        Status.SAFE -> status.safe
        Status.WARN -> status.warn
        Status.DANGER -> status.danger
        Status.EMPTY -> status.danger
    }
    val fraction by animateFloatAsState(targetValue = sum.remainingFraction, label = "remaining")
    val currency = settings.currency
    val totalLabel = when (settings.mode) {
        BudgetMode.BALANCE -> "الرصيد الكلي"
        BudgetMode.WEEKLY -> "ميزانية الأسبوع"
        BudgetMode.MONTHLY -> "ميزانية الشهر"
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "المتبقي الآن",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(status = sum.status)
            }

            MoneyLabel(
                minor = sum.remainingMinor,
                currency = currency,
                color = accent,
                numberSize = 48.sp,
                currencySize = 18.sp
            )

            ProgressBar(fraction = fraction, color = accent)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniStat(
                    label = totalLabel,
                    minor = sum.totalMinor,
                    currency = currency,
                    modifier = Modifier.weight(1f)
                )
                MiniStat(
                    label = "إجمالي المصروف",
                    minor = sum.spentMinor,
                    currency = currency,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            InfoRow(
                label = "صرفت النهاردة",
                value = formatMoney(sum.todaySpentMinor) + " " + currency
            )

            val perDay = sum.perDayMinor
            val daysLeft = sum.daysLeft
            if (perDay != null && daysLeft != null) {
                InfoRow(
                    label = "تقدر تصرف يومياً (باقي $daysLeft يوم)",
                    value = "≈ " + formatMoney(perDay) + " " + currency
                )
            }

            if (sum.periodEnded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(status.warn.copy(alpha = 0.14f))
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "انتهت فترة الميزانية. ابدأ فترة جديدة؟",
                        style = MaterialTheme.typography.bodyMedium,
                        color = status.warn,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onNewPeriod) { Text("ابدأ") }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, minor: Long, currency: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.height(4.dp))
        MoneyLabel(
            minor = minor,
            currency = currency,
            color = MaterialTheme.colorScheme.onSurface,
            numberSize = 20.sp,
            currencySize = 12.sp
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium)
    }
}
