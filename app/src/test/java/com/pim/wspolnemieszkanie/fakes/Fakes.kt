package com.pim.wspolnemieszkanie.fakes

import com.pim.wspolnemieszkanie.data.repository.AuthRepository
import com.pim.wspolnemieszkanie.data.repository.FlatRepository
import com.pim.wspolnemieszkanie.data.repository.JoinFlatResult
import com.pim.wspolnemieszkanie.data.repository.OperationResult
import com.pim.wspolnemieszkanie.data.repository.ShoppingRepository
import com.pim.wspolnemieszkanie.data.repository.SignInResult
import com.pim.wspolnemieszkanie.domain.model.Flat
import com.pim.wspolnemieszkanie.domain.model.ShoppingItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

class FakeAuthRepository(userId: String? = "me") : AuthRepository {
    private val userIdFlow = MutableStateFlow(userId)

    override val currentUserId: String? get() = userIdFlow.value
    override val currentUserName: String? = "Ala"

    override fun observeUserId(): Flow<String?> = userIdFlow
    override suspend fun login(email: String, password: String) = SignInResult.Success
    override suspend fun register(name: String, email: String, password: String) = SignInResult.Success
    override fun logout() {
        userIdFlow.value = null
    }
}

class FakeFlatRepository : FlatRepository {
    val flat = MutableStateFlow<Flat?>(null)
    var failObserving = false
    var joinResult: JoinFlatResult = JoinFlatResult.Success
    val joinedCodes = mutableListOf<String>()

    override fun observeUserFlat(userId: String): Flow<Flat?> =
        if (failObserving) flow { throw RuntimeException("offline") } else flat

    override suspend fun createFlat(name: String, userId: String, userName: String) = OperationResult.Success

    override suspend fun joinFlat(code: String, userId: String, userName: String): JoinFlatResult {
        joinedCodes += code
        return joinResult
    }

    override suspend fun leaveFlat(flat: Flat, userId: String) = OperationResult.Success
}

class FakeShoppingRepository : ShoppingRepository {
    val items = MutableStateFlow<List<ShoppingItem>>(emptyList())
    var failObserving = false
    var writeResult: OperationResult = OperationResult.Success
    val added = mutableListOf<Pair<String, Int>>()

    override fun observeItems(flatId: String): Flow<List<ShoppingItem>> =
        if (failObserving) flow { throw RuntimeException("offline") } else items

    override suspend fun addItem(flatId: String, name: String, quantity: Int, addedBy: String): OperationResult {
        added += name to quantity
        return writeResult
    }

    override suspend fun setBought(flatId: String, itemId: String, bought: Boolean) = writeResult
    override suspend fun deleteItem(flatId: String, itemId: String) = writeResult
}

fun testFlat(id: String = "flat1") = Flat(
    id = id,
    name = "Mieszkanie",
    inviteCode = "ABCDEF",
    ownerId = "me",
    memberIds = listOf("me"),
    memberNames = mapOf("me" to "Ala"),
)

fun testItem(id: String, bought: Boolean) = ShoppingItem(
    id = id,
    name = "Mleko",
    quantity = 1,
    bought = bought,
    addedBy = "me",
    addedAt = null,
)
