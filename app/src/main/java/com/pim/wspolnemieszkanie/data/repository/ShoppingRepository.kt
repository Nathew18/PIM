package com.pim.wspolnemieszkanie.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.pim.wspolnemieszkanie.data.remote.ShoppingItemDto
import com.pim.wspolnemieszkanie.domain.model.ShoppingItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

interface ShoppingRepository {
    fun observeItems(flatId: String): Flow<List<ShoppingItem>>
    suspend fun addItem(flatId: String, name: String, quantity: Int, addedBy: String): OperationResult
    suspend fun setBought(flatId: String, itemId: String, bought: Boolean): OperationResult
    suspend fun deleteItem(flatId: String, itemId: String): OperationResult
}

class FirestoreShoppingRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : ShoppingRepository {

    private fun shoppingList(flatId: String) =
        db.collection("flats").document(flatId).collection("shopping")

    override fun observeItems(flatId: String): Flow<List<ShoppingItem>> =
        shoppingList(flatId)
            .orderBy("addedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ShoppingItemDto::class.java)?.toDomain(doc.id)
                }
            }

    override suspend fun addItem(flatId: String, name: String, quantity: Int, addedBy: String): OperationResult =
        runOperation {
            shoppingList(flatId).add(
                hashMapOf(
                    "name" to name,
                    "quantity" to quantity,
                    "bought" to false,
                    "addedBy" to addedBy,
                    "addedAt" to Timestamp.now(),
                ),
            ).await()
        }

    override suspend fun setBought(flatId: String, itemId: String, bought: Boolean): OperationResult =
        runOperation { shoppingList(flatId).document(itemId).update("bought", bought).await() }

    override suspend fun deleteItem(flatId: String, itemId: String): OperationResult =
        runOperation { shoppingList(flatId).document(itemId).delete().await() }
}
