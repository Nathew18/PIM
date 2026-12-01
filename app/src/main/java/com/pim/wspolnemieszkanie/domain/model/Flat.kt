package com.pim.wspolnemieszkanie.domain.model

data class Flat(
    val id: String,
    val name: String,
    val inviteCode: String,
    val ownerId: String,
    val memberIds: List<String>,
    val memberNames: Map<String, String>,
)
