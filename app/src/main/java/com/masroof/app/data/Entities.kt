package com.masroof.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** نوع العملية: مصروف أو دخل. */
const val TYPE_EXPENSE = 0
const val TYPE_INCOME = 1

/**
 * عملية مالية واحدة.
 * المبلغ مخزّن بالوحدة الصغرى (القرش = 1/100) كـ Long عشان نتجنب أخطاء الكسور العشرية.
 * اسم التصنيف والإيموجي بيتخزنوا مع العملية نفسها، فحذف تصنيف مبيأثرش على السجل القديم.
 */
@Entity(tableName = "transactions", indices = [Index(value = ["timestamp"])])
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: Int,
    val amountMinor: Long,
    val categoryName: String,
    val categoryEmoji: String,
    val note: String,
    val timestamp: Long
)

val TransactionEntity.isIncome: Boolean
    get() = type == TYPE_INCOME

/** تصنيف سريع بيظهر في شاشة الإضافة. */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val emoji: String,
    val sortOrder: Int = 0
)
