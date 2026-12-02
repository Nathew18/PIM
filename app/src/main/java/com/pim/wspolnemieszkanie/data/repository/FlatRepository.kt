package com.pim.wspolnemieszkanie.data.repository

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.pim.wspolnemieszkanie.data.remote.FlatDto
import com.pim.wspolnemieszkanie.domain.generateInviteCode
import com.pim.wspolnemieszkanie.domain.model.Flat
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

sealed interface JoinFlatResult {
    data object Success : JoinFlatResult
    data object CodeNotFound : JoinFlatResult
    data class Error(val exception: Throwable) : JoinFlatResult
}

interface FlatRepository {
    // Rzuca wyjątek, gdy nie da się wczytać danych.
    fun observeUserFlat(userId: String): Flow<Flat?>
    suspend fun createFlat(name: String, userId: String, userName: String): OperationResult
    suspend fun joinFlat(code: String, userId: String, userName: String): JoinFlatResult
    suspend fun leaveFlat(flat: Flat, userId: String): OperationResult
}

class FirestoreFlatRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : FlatRepository {

    override fun observeUserFlat(userId: String): Flow<Flat?> =
        db.collection("flats")
            .whereArrayContains("memberIds", userId)
            .limit(1)
            .snapshots()
            .map { snapshot ->
                val document = snapshot.documents.firstOrNull()
                document?.toObject(FlatDto::class.java)?.toDomain(document.id)
            }

    override suspend fun createFlat(name: String, userId: String, userName: String): OperationResult =
        runOperation {
            repeat(CODE_ATTEMPTS) {
                if (tryCreateFlat(name, userId, userName)) return@runOperation
            }
            error("Nie udało się wylosować wolnego kodu zaproszenia")
        }

    // Transakcja gwarantuje, że dwa mieszkania nie dostaną tego samego kodu.
    // Osobna kolekcja kodów pozwala znaleźć mieszkanie osobie, która jeszcze do niego nie należy.
    private suspend fun tryCreateFlat(name: String, userId: String, userName: String): Boolean {
        val code = generateInviteCode()
        val codeRef = db.collection("inviteCodes").document(code)
        val flatRef = db.collection("flats").document()

        return db.runTransaction { transaction ->
            if (transaction.get(codeRef).exists()) {
                return@runTransaction false
            }
            transaction.set(
                flatRef,
                hashMapOf(
                    "name" to name,
                    "inviteCode" to code,
                    "ownerId" to userId,
                    "memberIds" to listOf(userId),
                    "memberNames" to mapOf(userId to userName),
                ),
            )
            transaction.set(codeRef, hashMapOf("flatId" to flatRef.id))
            true
        }.await()
    }

    override suspend fun joinFlat(code: String, userId: String, userName: String): JoinFlatResult =
        try {
            val flatId = db.collection("inviteCodes").document(code).get().await().getString("flatId")
            if (flatId == null) {
                JoinFlatResult.CodeNotFound
            } else {
                db.collection("flats").document(flatId)
                    .update(
                        mapOf(
                            "memberIds" to FieldValue.arrayUnion(userId),
                            "memberNames.$userId" to userName,
                        ),
                    )
                    .await()
                JoinFlatResult.Success
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            JoinFlatResult.Error(e)
        }

    override suspend fun leaveFlat(flat: Flat, userId: String): OperationResult {
        val flatRef = db.collection("flats").document(flat.id)
        val codeRef = db.collection("inviteCodes").document(flat.inviteCode)

        // W transakcji czytamy aktualną listę, bo ktoś mógł w tym czasie dołączyć albo wyjść.
        var flatDeleted = false
        val result = runOperation {
            flatDeleted = db.runTransaction { transaction ->
                val current = transaction.get(flatRef).toObject(FlatDto::class.java)
                    ?: return@runTransaction false
                val remaining = current.memberIds - userId

                if (remaining.isEmpty()) {
                    transaction.delete(flatRef)
                    transaction.delete(codeRef)
                    true
                } else {
                    val newOwnerId =
                        if (current.ownerId == userId) remaining.first() else current.ownerId
                    transaction.update(
                        flatRef,
                        mapOf(
                            "memberIds" to remaining,
                            "memberNames.$userId" to FieldValue.delete(),
                            "ownerId" to newOwnerId,
                        ),
                    )
                    false
                }
            }.await()
        }
        // Wyjście już się udało, więc błąd sprzątania nie powinien go cofać w oczach użytkownika.
        if (flatDeleted) runOperation { deleteFlatData(flat.id) }
        return result
    }

    // Firestore nie usuwa podkolekcji razem z dokumentem, więc bez tego wydatki, zakupy i obowiązki zostałyby na zawsze.
    private suspend fun deleteFlatData(flatId: String) {
        val flatRef = db.collection("flats").document(flatId)
        listOf("expenses", "settlements", "shopping", "chores").forEach { name ->
            deleteCollection(flatRef.collection(name))
        }
    }

    // Batch mieści do 500 operacji, więc większe kolekcje usuwamy partiami.
    private suspend fun deleteCollection(collection: CollectionReference) {
        while (true) {
            val snapshot = collection.limit(DELETE_BATCH_SIZE).get().await()
            if (snapshot.isEmpty) return
            val batch = db.batch()
            snapshot.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            if (snapshot.size() < DELETE_BATCH_SIZE) return
        }
    }

    private companion object {
        const val CODE_ATTEMPTS = 5
        const val DELETE_BATCH_SIZE = 400L
    }
}
