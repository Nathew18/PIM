package com.pim.wspolnemieszkanie.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.pim.wspolnemieszkanie.R

// Wydatki byłych współlokatorów zostają w historii, więc uid może już nie należeć do mieszkania.
@Composable
fun rememberDisplayName(
    currentUserId: String?,
    memberIds: List<String>,
    memberNames: Map<String, String>,
): (String) -> String {
    val you = stringResource(R.string.member_you)
    val defaultName = stringResource(R.string.member_default)
    val former = stringResource(R.string.member_former)
    return remember(currentUserId, memberIds, memberNames, you, defaultName, former) {
        { uid ->
            when {
                uid == currentUserId -> you
                uid in memberIds -> memberNames[uid]?.takeIf { it.isNotBlank() } ?: defaultName
                else -> former
            }
        }
    }
}

@Composable
fun memberName(name: String?, isCurrentUser: Boolean): String {
    val shown = name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.member_default)
    return if (isCurrentUser) stringResource(R.string.member_you_suffix, shown) else shown
}
