package com.masroof.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/** قاعدة البيانات المحلية (Offline First): كل شيء محفوظ على الجهاز. */
@Database(
    entities = [TransactionEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "masroof.db"
                )
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            DefaultCategories.seed(db)
                        }
                    })
                    .build()
                    .also { instance = it }
            }
    }
}

/** التصنيفات الجاهزة اللي بتظهر أول ما تفتح التطبيق. */
object DefaultCategories {
    private val items = listOf(
        "أكل ومشروبات" to "🍔",
        "مواصلات" to "🚗",
        "خروج وترفيه" to "🎬",
        "مستلزمات" to "🛒",
        "أخرى" to "📦"
    )

    fun seed(db: SupportSQLiteDatabase) {
        items.forEachIndexed { index, (name, emoji) ->
            db.execSQL(
                "INSERT INTO categories (name, emoji, sortOrder) VALUES (?, ?, ?)",
                arrayOf<Any>(name, emoji, index)
            )
        }
    }
}
