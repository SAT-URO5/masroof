@file:OptIn(ExperimentalMaterial3Api::class)

package com.masroof.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.masroof.app.data.TransactionEntity
import com.masroof.app.data.dayLabel
import com.masroof.app.data.formatMoney
import com.masroof.app.data.isIncome
import com.masroof.app.data.localDateOf
import java.time.LocalDate

/** سجل العمليات مجمّعة بالأيام. فيه تبديل بين الفترة الحالية وكل الفترات. */
@Composable
fun HistoryScreen(
    periodTx: List<TransactionEntity>,
    allTx: List<TransactionEntity>,
    currency: String,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEdit: (TransactionEntity) -> Unit,
    onDelete: (TransactionEntity) -> Unit
) {
    var showAll by remember { mutableStateOf(false) }
    val list = if (showAll) allTx else periodTx
    val groups = remember(list) { list.groupBy { localDateOf(it.timestamp) }.toList() }
    val today = remember { LocalDate.now() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("سجل العمليات") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                }
            )
        }
    ) { inner ->
        ContentWidth(modifier = Modifier.padding(inner)) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showAll,
                        onClick = { showAll = false },
                        label = { Text("الفترة الحالية") }
                    )
                    FilterChip(
                        selected = showAll,
                        onClick = { showAll = true },
                        label = { Text("كل الفترات") }
                    )
                }

                if (list.isEmpty()) {
                    EmptyState(
                        emoji = "🗒️",
                        title = "مفيش عمليات هنا",
                        subtitle = "العمليات اللي تسجلها هتظهر هنا مرتبة بالأيام."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        groups.forEach { (date, dayItems) ->
                            item(key = "day-$date") {
                                DayHeader(
                                    date = date,
                                    today = today,
                                    dayItems = dayItems,
                                    currency = currency
                                )
                            }
                            items(dayItems, key = { it.id }) { tx ->
                                SwipeableTransactionRow(
                                    tx = tx,
                                    currency = currency,
                                    onEdit = { onEdit(tx) },
                                    onDelete = { onDelete(tx) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(
    date: LocalDate,
    today: LocalDate,
    dayItems: List<TransactionEntity>,
    currency: String
) {
    val spent = dayItems.filter { !it.isIncome }.sumOf { it.amountMinor }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = dayLabel(date, today),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f)
        )
        if (spent > 0L) {
            Text(
                text = "صرفت " + formatMoney(spent) + " " + currency,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
