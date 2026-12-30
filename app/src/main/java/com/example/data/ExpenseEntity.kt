package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amount: Double,
    val categoryKey: String,
    val note: String,
    val timestamp: Long = System.currentTimeMillis(),
    val inputSource: String = SOURCE_MANUAL
) {
    val category: ExpenseCategory
        get() = ExpenseCategory.fromKey(categoryKey)

    companion object {
        const val SOURCE_VOICE = "VOICE"
        const val SOURCE_MANUAL = "MANUAL"
    }
}
