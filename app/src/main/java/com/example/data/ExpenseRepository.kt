package com.example.data

import kotlinx.coroutines.flow.Flow

class ExpenseRepository(private val expenseDao: ExpenseDao) {
    val allExpenses: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()
    val totalCount: Flow<Int> = expenseDao.observeTotalCount()

    fun observeExpensesInRange(startMs: Long, endMs: Long): Flow<List<ExpenseEntity>> =
        expenseDao.observeExpensesInRange(startMs, endMs)

    suspend fun getTotalInRange(startMs: Long, endMs: Long): Double =
        expenseDao.getTotalInRange(startMs, endMs)

    suspend fun getCountInRange(startMs: Long, endMs: Long): Int =
        expenseDao.getCountInRange(startMs, endMs)

    suspend fun insert(expense: ExpenseEntity): Long = expenseDao.insert(expense)

    suspend fun update(expense: ExpenseEntity) = expenseDao.update(expense)

    suspend fun delete(expense: ExpenseEntity) = expenseDao.delete(expense)

    suspend fun deleteById(id: Long) = expenseDao.deleteById(id)

    suspend fun deleteAll() = expenseDao.deleteAll()
}
