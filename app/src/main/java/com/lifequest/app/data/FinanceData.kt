package com.lifequest.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Transaction
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "finance_transactions", indices = [Index("date")])
data class FinanceTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val category: String,
    val title: String,
    val amount: Long,
    val date: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "finance_budgets", indices = [Index(value = ["category", "month"], unique = true)])
data class FinanceBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val month: String,
    val limitAmount: Long
)

@Entity(tableName = "finance_debts")
data class FinanceDebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val creditor: String,
    val kind: String,
    val initialAmount: Long,
    val remainingAmount: Long,
    val interestRate: Double = 0.0,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_transactions ORDER BY date DESC, createdAt DESC, id DESC")
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_budgets WHERE month = :month ORDER BY category")
    fun observeBudgets(month: String): Flow<List<FinanceBudgetEntity>>

    @Query("SELECT * FROM finance_debts WHERE remainingAmount > 0 ORDER BY remainingAmount DESC")
    fun observeDebts(): Flow<List<FinanceDebtEntity>>

    @Query("SELECT COUNT(*) FROM finance_debts")
    suspend fun debtCount(): Int

    @Insert
    suspend fun insertTransaction(item: FinanceTransactionEntity): Long

    @Query("DELETE FROM finance_transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBudget(item: FinanceBudgetEntity): Long

    @Insert
    suspend fun insertDebt(item: FinanceDebtEntity): Long

    @Query("UPDATE finance_debts SET remainingAmount = :amount WHERE id = :id")
    suspend fun updateDebtBalance(id: Long, amount: Long): Int

    @Transaction
    suspend fun recordDebtPayment(id: Long, remaining: Long, transaction: FinanceTransactionEntity): Boolean {
        if (updateDebtBalance(id, remaining) != 1) return false
        insertTransaction(transaction)
        return true
    }

    @Query("DELETE FROM finance_debts WHERE id = :id")
    suspend fun deleteDebt(id: Long): Int
}
