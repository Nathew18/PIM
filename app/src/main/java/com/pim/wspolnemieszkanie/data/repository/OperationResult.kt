package com.pim.wspolnemieszkanie.data.repository

import kotlin.coroutines.cancellation.CancellationException

sealed interface OperationResult {
    data object Success : OperationResult
    data class Error(val exception: Throwable) : OperationResult
}

// CancellationException musi polecieć dalej, inaczej anulowanie korutyny wyglądałoby jak błąd sieci.
internal suspend fun runOperation(block: suspend () -> Unit): OperationResult = try {
    block()
    OperationResult.Success
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    OperationResult.Error(e)
}
