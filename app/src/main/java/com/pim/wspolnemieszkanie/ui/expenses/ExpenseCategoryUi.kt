package com.pim.wspolnemieszkanie.ui.expenses

import androidx.annotation.StringRes
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.model.ExpenseCategory

@get:StringRes
val ExpenseCategory.labelRes: Int
    get() = when (this) {
        ExpenseCategory.RENT -> R.string.category_rent
        ExpenseCategory.UTILITIES -> R.string.category_utilities
        ExpenseCategory.SHOPPING -> R.string.category_shopping
        ExpenseCategory.OTHER -> R.string.category_other
    }

val ExpenseCategory.icon: String
    get() = when (this) {
        ExpenseCategory.RENT -> "🏠"
        ExpenseCategory.UTILITIES -> "💡"
        ExpenseCategory.SHOPPING -> "🛒"
        ExpenseCategory.OTHER -> "📦"
    }
