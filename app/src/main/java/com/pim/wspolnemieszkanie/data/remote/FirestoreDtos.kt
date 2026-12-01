package com.pim.wspolnemieszkanie.data.remote

import com.google.firebase.Timestamp
import com.pim.wspolnemieszkanie.domain.model.Expense
import com.pim.wspolnemieszkanie.domain.model.ExpenseCategory
import com.pim.wspolnemieszkanie.domain.model.Flat
import com.pim.wspolnemieszkanie.domain.model.Settlement
import com.pim.wspolnemieszkanie.domain.model.ShoppingItem

// Firestore odtwarza obiekty przez pusty konstruktor i settery, dlatego pola var z wartościami domyślnymi.
// Modele domenowe zostają niezmienne i bez zależności od Firebase.

data class FlatDto(
    var name: String = "",
    var inviteCode: String = "",
    var ownerId: String = "",
    var memberIds: List<String> = emptyList(),
    var memberNames: Map<String, String> = emptyMap(),
) {
    fun toDomain(id: String) = Flat(
        id = id,
        name = name,
        inviteCode = inviteCode,
        ownerId = ownerId,
        memberIds = memberIds,
        memberNames = memberNames,
    )
}

data class ExpenseDto(
    var amount: Long = 0,
    var description: String = "",
    var category: String = ExpenseCategory.OTHER.name,
    var paidBy: String = "",
    var shares: Map<String, Long> = emptyMap(),
    var date: Timestamp? = null,
    var createdBy: String = "",
) {
    fun toDomain(id: String) = Expense(
        id = id,
        amount = amount,
        description = description,
        category = ExpenseCategory.fromName(category),
        paidBy = paidBy,
        shares = shares,
        date = date?.toInstant(),
        createdBy = createdBy,
    )
}

data class SettlementDto(
    var from: String = "",
    var to: String = "",
    var amount: Long = 0,
    var date: Timestamp? = null,
    var createdBy: String = "",
) {
    fun toDomain(id: String) = Settlement(
        id = id,
        from = from,
        to = to,
        amount = amount,
        date = date?.toInstant(),
        createdBy = createdBy,
    )
}

data class ShoppingItemDto(
    var name: String = "",
    var quantity: Int = 1,
    var bought: Boolean = false,
    var addedBy: String = "",
    var addedAt: Timestamp? = null,
) {
    fun toDomain(id: String) = ShoppingItem(
        id = id,
        name = name,
        quantity = quantity,
        bought = bought,
        addedBy = addedBy,
        addedAt = addedAt?.toInstant(),
    )
}
