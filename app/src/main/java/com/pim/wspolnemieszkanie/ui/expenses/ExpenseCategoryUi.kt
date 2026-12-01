package com.pim.wspolnemieszkanie.ui.expenses

import com.pim.wspolnemieszkanie.domain.model.ExpenseCategory

val ExpenseCategory.label: String
    get() = when (this) {
        ExpenseCategory.RENT -> "Czynsz"
        ExpenseCategory.UTILITIES -> "Media"
        ExpenseCategory.SHOPPING -> "Zakupy"
        ExpenseCategory.OTHER -> "Inne"
    }

val ExpenseCategory.icon: String
    get() = when (this) {
        ExpenseCategory.RENT -> "🏠"
        ExpenseCategory.UTILITIES -> "💡"
        ExpenseCategory.SHOPPING -> "🛒"
        ExpenseCategory.OTHER -> "📦"
    }
