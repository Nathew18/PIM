package com.pim.wspolnemieszkanie.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.pim.wspolnemieszkanie.data.remote.ExpenseDto
import com.pim.wspolnemieszkanie.data.remote.SettlementDto
import com.pim.wspolnemieszkanie.domain.model.Debt
import com.pim.wspolnemieszkanie.domain.model.Expense
import com.pim.wspolnemieszkanie.domain.model.NewExpense
import com.pim.wspolnemieszkanie.domain.model.Settlement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

// Zapisy kończą się dopiero po potwierdzeniu z serwera, ale Firestore od razu (także offline)
// pokazuje zmianę w obserwowanych listach, więc nie trzeba na nie czekać, żeby odświeżyć UI.
interface ExpenseRepository {
    fun observeExpenses(flatId: String): Flow<List<Expense>>
    fun observeSettlements(flatId: String): Flow<List<Settlement>>
    suspend fun addExpense(flatId: String, expense: NewExpense): OperationResult
    suspend fun deleteExpense(flatId: String, expenseId: String): OperationResult
    suspend fun addSettlements(flatId: String, debts: List<Debt>, createdBy: String): OperationResult
}

class FirestoreExpenseRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : ExpenseRepository {

    private fun expenses(flatId: String) =
        db.collection("flats").document(flatId).collection("expenses")

    private fun settlements(flatId: String) =
        db.collection("flats").document(flatId).collection("settlements")

    override fun observeExpenses(flatId: String): Flow<List<Expense>> =
        expenses(flatId)
            .orderBy("date", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ExpenseDto::class.java)?.toDomain(doc.id)
                }
            }

    override fun observeSettlements(flatId: String): Flow<List<Settlement>> =
        settlements(flatId)
            .orderBy("date", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(SettlementDto::class.java)?.toDomain(doc.id)
                }
            }

    override suspend fun addExpense(flatId: String, expense: NewExpense): OperationResult =
        runOperation {
            expenses(flatId).add(
                hashMapOf(
                    "amount" to expense.amount,
                    "description" to expense.description,
                    "category" to expense.category.name,
                    "paidBy" to expense.paidBy,
                    "shares" to expense.shares,
                    "date" to Timestamp.now(),
                    "createdBy" to expense.createdBy,
                ),
            ).await()
        }

    override suspend fun deleteExpense(flatId: String, expenseId: String): OperationResult =
        runOperation { expenses(flatId).document(expenseId).delete().await() }

    // Batch, żeby wpłata podzielona między kilka osób nie zapisała się tylko częściowo.
    override suspend fun addSettlements(flatId: String, debts: List<Debt>, createdBy: String): OperationResult =
        runOperation {
            val batch = db.batch()
            debts.forEach { debt ->
                batch.set(
                    settlements(flatId).document(),
                    hashMapOf(
                        "from" to debt.from,
                        "to" to debt.to,
                        "amount" to debt.amount,
                        "date" to Timestamp.now(),
                        "createdBy" to createdBy,
                    ),
                )
            }
            batch.commit().await()
        }
}
