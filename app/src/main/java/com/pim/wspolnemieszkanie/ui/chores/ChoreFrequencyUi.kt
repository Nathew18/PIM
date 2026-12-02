package com.pim.wspolnemieszkanie.ui.chores

import androidx.annotation.StringRes
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.model.ChoreFrequency

@get:StringRes
val ChoreFrequency.labelRes: Int
    get() = when (this) {
        ChoreFrequency.DAILY -> R.string.chore_frequency_daily
        ChoreFrequency.WEEKLY -> R.string.chore_frequency_weekly
        ChoreFrequency.MONTHLY -> R.string.chore_frequency_monthly
    }
