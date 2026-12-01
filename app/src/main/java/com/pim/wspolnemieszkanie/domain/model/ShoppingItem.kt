package com.pim.wspolnemieszkanie.domain.model

import java.time.Instant

data class ShoppingItem(
    val id: String,
    val name: String,
    val quantity: Int,
    val bought: Boolean,
    val addedBy: String,
    val addedAt: Instant?,
)
