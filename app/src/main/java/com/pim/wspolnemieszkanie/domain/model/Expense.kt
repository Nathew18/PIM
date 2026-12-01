package com.pim.wspolnemieszkanie.domain.model

import java.time.Instant

enum class ExpenseCategory {
    RENT,
    UTILITIES,
    SHOPPING,
    OTHER;

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.firstOrNull { it.name == name } ?: OTHER
    }
}

// Kwoty w groszach. shares: uid -> grosze, suma zawsze równa amount.
data class Expense(
    val id: String = "",
    val amount: Long,
    val description: String = "",
    val category: ExpenseCategory = ExpenseCategory.OTHER,
    val paidBy: String,
    val shares: Map<String, Long>,
    val date: Instant? = null,
    val createdBy: String = "",
)

data class NewExpense(
    val amount: Long,
    val description: String,
    val category: ExpenseCategory,
    val paidBy: String,
    val shares: Map<String, Long>,
    val createdBy: String,
)

// Spłata długu: from oddał to kwotę amount.
data class Settlement(
    val id: String = "",
    val from: String,
    val to: String,
    val amount: Long,
    val date: Instant? = null,
    val createdBy: String = "",
)
