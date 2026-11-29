package com.masroof.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.masroof.app.data.AppDatabase
import com.masroof.app.data.AppSettings
import com.masroof.app.data.Backup
import com.masroof.app.data.BudgetMode
import com.masroof.app.data.CategoryEntity
import com.masroof.app.data.DAY_KEEP
import com.masroof.app.data.SettingsStore
import com.masroof.app.data.Summary
import com.masroof.app.data.TYPE_EXPENSE
import com.masroof.app.data.TYPE_INCOME
import com.masroof.app.data.TransactionEntity
import com.masroof.app.data.computeSummary
import com.masroof.app.data.formatMoney
import com.masroof.app.data.startOfDay
import com.masroof.app.data.timestampFor
import com.masroof.app.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** إجراء "تراجع" مرتبط برسالة الـ Snackbar. */
sealed interface UndoAction {
    /** تراجع عن إضافة: احذف العملية اللي اتضافت. */
    data class RemoveAdded(val id: Long) : UndoAction

    /** تراجع عن حذف: رجّع العملية المحذوفة بنفس الـ id. */
    data class RestoreDeleted(val tx: TransactionEntity) : UndoAction

    /** تراجع عن تعديل: رجّع القيم القديمة. */
    data class RevertEdit(val old: TransactionEntity) : UndoAction
}

/** رسالة قصيرة بتظهر تحت الشاشة، وممكن يكون معاها زر "تراجع". */
data class UiEvent(val message: String, val undo: UndoAction? = null)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Application = application
    private val db = AppDatabase.get(application)
    private val txDao = db.transactionDao()
    private val catDao = db.categoryDao()
    private val store = SettingsStore(application)

    /** بيتحدث عند فتح التطبيق عشان "النهاردة" يتحسب صح بعد منتصف الليل. */
    private val clock = MutableStateFlow(System.currentTimeMillis())

    /** null = لسه بيتحمّل من الذاكرة. */
    val settings: StateFlow<AppSettings?> =
        store.flow.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val periodTxFlow: Flow<List<TransactionEntity>> =
        store.flow
            .map { it.periodStart }
            .distinctUntilChanged()
            .flatMapLatest { since -> txDao.observeSince(since) }

    val periodTransactions: StateFlow<List<TransactionEntity>> =
        periodTxFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allTransactions: StateFlow<List<TransactionEntity>> =
        txDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> =
        catDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val summary: StateFlow<Summary?> =
        combine(store.flow, periodTxFlow, clock) { s, txs, now -> computeSummary(s, txs, now) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val eventChannel = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = eventChannel.receiveAsFlow()

    init {
        // نعيد جدولة التذكير مع كل فتح للتطبيق (تحسباً لأي تحديث أو إعادة تشغيل).
        viewModelScope.launch {
            val s = store.flow.first()
            ReminderScheduler.schedule(context, s.setupDone && s.reminderEnabled, s.reminderMinutes)
        }
    }

    fun refreshClock() {
        clock.value = System.currentTimeMillis()
    }

    // ───────────── العمليات ─────────────

    fun saveTransaction(
        editing: TransactionEntity?,
        isIncome: Boolean,
        amountMinor: Long,
        categoryName: String,
        categoryEmoji: String,
        note: String,
        dayOffset: Int
    ) {
        viewModelScope.launch {
            val currency = store.flow.first().currency
            val now = System.currentTimeMillis()
            val timestamp = if (editing != null && dayOffset == DAY_KEEP) {
                editing.timestamp
            } else {
                timestampFor(dayOffset, editing?.timestamp ?: now)
            }
            val entity = TransactionEntity(
                id = editing?.id ?: 0L,
                type = if (isIncome) TYPE_INCOME else TYPE_EXPENSE,
                amountMinor = amountMinor,
                categoryName = if (isIncome) "إضافة رصيد" else categoryName,
                categoryEmoji = if (isIncome) "💰" else categoryEmoji,
                note = note.trim(),
                timestamp = timestamp
            )
            if (!isIncome) store.setLastCategory(categoryName)

            if (editing == null) {
                val id = txDao.insert(entity)
                val message = if (isIncome) {
                    "تمت إضافة ${formatMoney(amountMinor)} $currency للرصيد"
                } else {
                    "تم تسجيل مصروف ${formatMoney(amountMinor)} $currency"
                }
                eventChannel.send(UiEvent(message, UndoAction.RemoveAdded(id)))
            } else {
                txDao.update(entity)
                eventChannel.send(UiEvent("تم حفظ التعديل", UndoAction.RevertEdit(editing)))
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            txDao.deleteById(tx.id)
            eventChannel.send(UiEvent("تم حذف العملية", UndoAction.RestoreDeleted(tx)))
        }
    }

    fun undo(action: UndoAction) {
        viewModelScope.launch {
            when (action) {
                is UndoAction.RemoveAdded -> txDao.deleteById(action.id)
                is UndoAction.RestoreDeleted -> txDao.insert(action.tx)
                is UndoAction.RevertEdit -> txDao.update(action.old)
            }
        }
    }

    fun eraseAllTransactions() {
        viewModelScope.launch {
            txDao.clear()
            eventChannel.send(UiEvent("تم مسح كل العمليات"))
        }
    }

    fun toast(message: String) {
        viewModelScope.launch { eventChannel.send(UiEvent(message)) }
    }

    // ───────────── الميزانية والفترات ─────────────

    fun completeSetup(mode: BudgetMode, budgetMinor: Long) {
        viewModelScope.launch {
            store.completeSetup(mode, budgetMinor, startOfDay(System.currentTimeMillis()))
        }
    }

    fun updateBudget(mode: BudgetMode, budgetMinor: Long) {
        viewModelScope.launch { store.updateBudget(mode, budgetMinor) }
    }

    /**
     * بدء فترة جديدة (تصفير المصروف والدخل). العمليات القديمة بتفضل محفوظة في السجل.
     * - رصيد كلي: الرصيد الجديد = المتبقي الحالي.
     * - ميزانية أسبوعية/شهرية: نفس الميزانية، ولو [carryOver] بنضيف عليها المتبقي (أو بنخصم العجز).
     */
    fun startNewPeriod(carryOver: Boolean) {
        viewModelScope.launch {
            val s = store.flow.first()
            val now = System.currentTimeMillis()
            val current = computeSummary(s, txDao.getSince(s.periodStart), now)
            val start = startOfDay(now)
            if (s.mode == BudgetMode.BALANCE) {
                store.startNewPeriod(current.remainingMinor, 0L, start)
            } else {
                val carry = if (carryOver) current.remainingMinor else 0L
                store.startNewPeriod(s.budgetMinor, carry, start)
            }
            eventChannel.send(UiEvent("بدأت فترة جديدة ✅"))
        }
    }

    // ───────────── الإعدادات ─────────────

    fun setDarkMode(value: Boolean) {
        viewModelScope.launch { store.setDarkMode(value) }
    }

    fun setCurrency(value: String) {
        viewModelScope.launch { store.setCurrency(value.trim()) }
    }

    fun setReminder(enabled: Boolean, minutes: Int) {
        viewModelScope.launch {
            store.setReminder(enabled, minutes)
            ReminderScheduler.schedule(context, enabled, minutes)
        }
    }

    // ───────────── التصنيفات ─────────────

    fun addCategory(name: String, emoji: String) {
        viewModelScope.launch {
            val clean = name.trim()
            val existing = catDao.getAll()
            if (clean.isEmpty() || existing.any { it.name == clean }) return@launch
            catDao.insert(CategoryEntity(name = clean, emoji = emoji, sortOrder = existing.size))
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch { catDao.deleteById(category.id) }
    }

    // ───────────── نسخ احتياطي / تصدير ─────────────

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            val ok = writeToUri(uri) {
                Backup.toJson(store.flow.first(), catDao.getAll(), txDao.getAll())
            }
            eventChannel.send(UiEvent(if (ok) "تم حفظ النسخة الاحتياطية ✅" else "تعذر حفظ الملف"))
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val ok = writeToUri(uri) {
                Backup.toCsv(txDao.getAll(), store.flow.first().currency)
            }
            eventChannel.send(UiEvent(if (ok) "تم تصدير الملف ✅" else "تعذر حفظ الملف"))
        }
    }

    fun restoreFrom(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val text = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: return@withContext false
                    val data = Backup.fromJson(text)
                    db.withTransaction {
                        txDao.clear()
                        catDao.clear()
                        catDao.insertAll(data.categories)
                        txDao.insertAll(data.transactions)
                    }
                    store.restore(
                        data.mode,
                        data.budgetMinor,
                        data.carryMinor,
                        data.periodStart,
                        data.currency
                    )
                    true
                } catch (e: Exception) {
                    false
                }
            }
            eventChannel.send(
                UiEvent(if (ok) "تم استرجاع النسخة الاحتياطية ✅" else "الملف ده مش نسخة صالحة من التطبيق")
            )
        }
    }

    private suspend fun writeToUri(uri: Uri, produce: suspend () -> String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val text = produce()
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                if (stream == null) {
                    false
                } else {
                    stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                    true
                }
            } catch (e: Exception) {
                false
            }
        }
}
