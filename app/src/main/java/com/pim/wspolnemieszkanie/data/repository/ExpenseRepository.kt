package com.pim.wspolnemieszkanie.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.pim.wspolnemieszkanie.data.remote.ExpenseDto
import com.pim.wspolnemieszkanie.data.remote.SettlementDto
import com.pim.wspolnemieszkanie.domain.model.Expense
import com.pim.wspolnemieszkanie.domain.model.ExpenseCategory
import com.pim.wspolnemieszkanie.domain.model.Settlement

class ExpenseRepository {

    private val db = FirebaseFirestore.getInstance()

    private fun expenses(flatId: String) =
        db.collection("flats").document(flatId).collection("expenses")

    private fun settlements(flatId: String) =
        db.collection("flats").document(flatId).collection("settlements")

    fun observeExpenses(
        flatId: String,
        onChange: (List<Expense>) -> Unit,
        onError: () -> Unit,
    ): ListenerRegistration =
        expenses(flatId)
            .orderBy("date", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    onError()
                    return@addSnapshotListener
                }
                onChange(snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ExpenseDto::class.java)?.toDomain(doc.id)
                })
            }

    fun observeSettlements(
        flatId: String,
        onChange: (List<Settlement>) -> Unit,
        onError: () -> Unit,
    ): ListenerRegistration =
        settlements(flatId)
            .orderBy("date", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    onError()
                    return@addSnapshotListener
                }
                onChange(snapshot.documents.mapNotNull { doc ->
                    doc.toObject(SettlementDto::class.java)?.toDomain(doc.id)
                })
            }

    // Firestore od razu pokazuje wydatek w listenerze (także offline), onError tylko przy odrzuceniu.
    fun addExpense(
        flatId: String,
        amount: Long,
        description: String,
        category: ExpenseCategory,
        paidBy: String,
        shares: Map<String, Long>,
        createdBy: String,
        onError: () -> Unit = {},
    ) {
        expenses(flatId).add(
            hashMapOf(
                "amount" to amount,
                "description" to description,
                "category" to category.name,
                "paidBy" to paidBy,
                "shares" to shares,
                "date" to Timestamp.now(),
                "createdBy" to createdBy,
            ),
        ).addOnFailureListener { onError() }
    }

    fun deleteExpense(flatId: String, expenseId: String, onError: () -> Unit) {
        expenses(flatId).document(expenseId).delete().addOnFailureListener { onError() }
    }

    fun addSettlement(
        flatId: String,
        from: String,
        to: String,
        amount: Long,
        createdBy: String,
        onError: () -> Unit,
    ) {
        settlements(flatId).add(
            hashMapOf(
                "from" to from,
                "to" to to,
                "amount" to amount,
                "date" to Timestamp.now(),
                "createdBy" to createdBy,
            ),
        ).addOnFailureListener { onError() }
    }
}
