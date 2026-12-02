package com.pim.wspolnemieszkanie.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.pim.wspolnemieszkanie.data.remote.ChoreDto
import com.pim.wspolnemieszkanie.data.remote.toDueTimestamp
import com.pim.wspolnemieszkanie.domain.model.Chore
import com.pim.wspolnemieszkanie.domain.model.NewChore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

interface ChoreRepository {
    fun observeChores(flatId: String): Flow<List<Chore>>
    suspend fun addChore(flatId: String, chore: NewChore): OperationResult
    suspend fun deleteChore(flatId: String, choreId: String): OperationResult
}

class FirestoreChoreRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : ChoreRepository {

    private fun chores(flatId: String) =
        db.collection("flats").document(flatId).collection("chores")

    override fun observeChores(flatId: String): Flow<List<Chore>> =
        chores(flatId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ChoreDto::class.java)?.toDomain(doc.id)
                }
            }

    override suspend fun addChore(flatId: String, chore: NewChore): OperationResult =
        runOperation {
            chores(flatId).add(
                hashMapOf(
                    "name" to chore.name,
                    "frequency" to chore.frequency.name,
                    "assignedTo" to chore.assignedTo,
                    "nextDue" to chore.nextDue.toDueTimestamp(),
                    "addedBy" to chore.addedBy,
                ),
            ).await()
        }

    override suspend fun deleteChore(flatId: String, choreId: String): OperationResult =
        runOperation { chores(flatId).document(choreId).delete().await() }
}
