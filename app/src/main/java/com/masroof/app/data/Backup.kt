package com.masroof.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** محتوى نسخة احتياطية بعد قراءتها. */
class BackupData(
    val mode: BudgetMode,
    val budgetMinor: Long,
    val carryMinor: Long,
    val periodStart: Long,
    val currency: String,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>
)

/** النسخ الاحتياطي (JSON) للاسترجاع، وتصدير CSV لفتحه في Excel. */
object Backup {

    fun toJson(
        settings: AppSettings,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "masroof")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val s = JSONObject()
        s.put("mode", settings.mode.name)
        s.put("budgetMinor", settings.budgetMinor)
        s.put("carryMinor", settings.carryMinor)
        s.put("periodStart", settings.periodStart)
        s.put("currency", settings.currency)
        root.put("settings", s)

        val cats = JSONArray()
        for (c in categories) {
            val o = JSONObject()
            o.put("name", c.name)
            o.put("emoji", c.emoji)
            cats.put(o)
        }
        root.put("categories", cats)

        val txs = JSONArray()
        for (t in transactions) {
            val o = JSONObject()
            o.put("type", t.type)
            o.put("amountMinor", t.amountMinor)
            o.put("category", t.categoryName)
            o.put("emoji", t.categoryEmoji)
            o.put("note", t.note)
            o.put("timestamp", t.timestamp)
            txs.put(o)
        }
        root.put("transactions", txs)

        return root.toString(2)
    }

    /** بيرمي Exception لو الملف مش نسخة صالحة من التطبيق. */
    fun fromJson(text: String): BackupData {
        val root = JSONObject(text)
        require(root.optString("app") == "masroof") { "not a Masroof backup" }

        val s = root.getJSONObject("settings")
        val modeName = s.optString("mode")
        val mode = BudgetMode.entries.firstOrNull { it.name == modeName } ?: BudgetMode.MONTHLY

        val categories = mutableListOf<CategoryEntity>()
        val ca = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until ca.length()) {
            val o = ca.getJSONObject(i)
            categories.add(
                CategoryEntity(
                    name = o.getString("name"),
                    emoji = o.optString("emoji", "📦"),
                    sortOrder = i
                )
            )
        }

        val transactions = mutableListOf<TransactionEntity>()
        val ta = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until ta.length()) {
            val o = ta.getJSONObject(i)
            transactions.add(
                TransactionEntity(
                    type = o.getInt("type"),
                    amountMinor = o.getLong("amountMinor"),
                    categoryName = o.optString("category"),
                    categoryEmoji = o.optString("emoji"),
                    note = o.optString("note"),
                    timestamp = o.getLong("timestamp")
                )
            )
        }

        return BackupData(
            mode = mode,
            budgetMinor = s.optLong("budgetMinor", 0L),
            carryMinor = s.optLong("carryMinor", 0L),
            periodStart = s.optLong("periodStart", 0L),
            currency = s.optString("currency", "ج.م"),
            categories = categories,
            transactions = transactions
        )
    }

    /** CSV بـ BOM عشان Excel يقرا العربي صح. */
    fun toCsv(transactions: List<TransactionEntity>, currency: String): String {
        val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        val zone = ZoneId.systemDefault()
        val sb = StringBuilder("\uFEFF")
        sb.append("التاريخ,الوقت,النوع,التصنيف,المبلغ,العملة,ملاحظة\n")
        for (t in transactions) {
            val dt = Instant.ofEpochMilli(t.timestamp).atZone(zone)
            sb.append(dt.format(dateFmt)).append(',')
            sb.append(dt.format(timeFmt)).append(',')
            sb.append(if (t.type == TYPE_INCOME) "دخل" else "مصروف").append(',')
            sb.append(csvCell(t.categoryName)).append(',')
            sb.append(BigDecimal.valueOf(t.amountMinor, 2).toPlainString()).append(',')
            sb.append(csvCell(currency)).append(',')
            sb.append(csvCell(t.note)).append('\n')
        }
        return sb.toString()
    }

    private fun csvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
}
