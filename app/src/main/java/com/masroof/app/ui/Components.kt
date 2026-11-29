@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.masroof.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.data.Status
import com.masroof.app.data.TransactionEntity
import com.masroof.app.data.formatMoney
import com.masroof.app.data.formatTime
import com.masroof.app.data.isIncome
import com.masroof.app.data.signedMoney

/** بيحدّ عرض المحتوى على الشاشات الكبيرة (التابلت) وبيوسّطه. */
@Composable
fun ContentWidth(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(modifier = Modifier.widthIn(max = 620.dp).fillMaxSize(), content = content)
    }
}

@Composable
fun EmojiBadge(emoji: String, tint: Color, size: Dp = 46.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Text(text = emoji, fontSize = 22.sp)
    }
}

/** مبلغ + عملة بحجمين مختلفين. الرقم والعملة في Text منفصلين عشان الاتجاه يتعرض صح. */
@Composable
fun MoneyLabel(
    minor: Long,
    currency: String,
    color: Color,
    numberSize: TextUnit,
    currencySize: TextUnit
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = formatMoney(minor),
            color = color,
            fontSize = numberSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = currency,
            color = color.copy(alpha = 0.75f),
            fontSize = currencySize,
            maxLines = 1,
            modifier = Modifier.padding(bottom = 3.dp)
        )
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.18f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
fun StatusChip(status: Status) {
    val colors = LocalStatusColors.current
    val (label, color) = when (status) {
        Status.SAFE -> "وضعك آمن" to colors.safe
        Status.WARN -> "انتبه، المتبقي قليل" to colors.warn
        Status.DANGER -> "اقتربت من النفاد" to colors.danger
        Status.EMPTY -> "نفد الرصيد" to colors.danger
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(text = label, color = color, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun EmptyState(emoji: String, title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = emoji, fontSize = 40.sp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** صف عملية واحدة: ضغطة = تعديل، ضغطة مطولة = قايمة (تعديل / حذف). */
@Composable
fun TransactionRow(
    tx: TransactionEntity,
    currency: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStatusColors.current
    val haptic = LocalHapticFeedback.current
    val amountColor = if (tx.isIncome) colors.income else MaterialTheme.colorScheme.onSurface
    val badgeTint = if (tx.isIncome) colors.income else MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmojiBadge(emoji = tx.categoryEmoji.ifBlank { "📦" }, tint = badgeTint)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.categoryName.ifBlank { "بدون تصنيف" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = if (tx.note.isBlank()) {
                formatTime(tx.timestamp)
            } else {
                tx.note + " • " + formatTime(tx.timestamp)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = signedMoney(tx.amountMinor, tx.isIncome),
                color = amountColor,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )
            Text(
                text = currency,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/** نفس الصف لكن بيتسحب لأي اتجاه عشان يتحذف (والـ Snackbar فيه زر "تراجع"). */
@Composable
fun SwipeableTransactionRow(
    tx: TransactionEntity,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val currentOnDelete by rememberUpdatedState(onDelete)
    var menuOpen by remember { mutableStateOf(false) }
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            if (target == SwipeToDismissBoxValue.Settled) {
                false
            } else {
                currentOnDelete()
                true
            }
        }
    )

    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            if (state.dismissDirection != SwipeToDismissBoxValue.Settled) {
                val align = if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(LocalStatusColors.current.danger)
                        .padding(horizontal = 22.dp),
                    contentAlignment = align
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "حذف",
                        tint = Color.White
                    )
                }
            }
        }
    ) {
        Box {
            TransactionRow(
                tx = tx,
                currency = currency,
                onClick = onEdit,
                onLongClick = { menuOpen = true }
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("تعديل") },
                    onClick = {
                        menuOpen = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = { Text("حذف") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}
