package com.pim.wspolnemieszkanie.ui.main

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.ui.chores.ChoresScreen
import com.pim.wspolnemieszkanie.ui.chores.ChoresViewModel
import com.pim.wspolnemieszkanie.ui.expenses.ExpensesScreen
import com.pim.wspolnemieszkanie.ui.expenses.ExpensesViewModel
import com.pim.wspolnemieszkanie.ui.flat.FlatScreen
import com.pim.wspolnemieszkanie.ui.flat.FlatViewModel
import com.pim.wspolnemieszkanie.ui.shopping.ShoppingScreen
import com.pim.wspolnemieszkanie.ui.shopping.ShoppingViewModel

enum class Tab(@StringRes val label: Int, val icon: String) {
    EXPENSES(R.string.tab_expenses, "💰"),
    SHOPPING(R.string.tab_shopping, "🛒"),
    CHORES(R.string.tab_chores, "🧹"),
    FLAT(R.string.tab_flat, "🏠"),
}

@Composable
fun MainScreen(
    flatViewModel: FlatViewModel,
    expensesViewModel: ExpensesViewModel,
    shoppingViewModel: ShoppingViewModel,
    choresViewModel: ChoresViewModel,
    onLogout: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(Tab.EXPENSES) }
    val flat = flatViewModel.flat

    // Bez tego po wyjściu i powrocie do tego samego mieszkania zostałyby stare, martwe listenery.
    LaunchedEffect(flat == null) {
        if (flat == null) {
            expensesViewModel.unbind()
            shoppingViewModel.unbind()
            choresViewModel.unbind()
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == selectedTab,
                        onClick = { selectedTab = tab },
                        icon = { Text(tab.icon) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                Tab.EXPENSES -> ExpensesScreen(flat, expensesViewModel)
                Tab.SHOPPING -> ShoppingScreen(flat, shoppingViewModel)
                Tab.CHORES -> ChoresScreen(flat, choresViewModel)
                Tab.FLAT -> FlatScreen(flatViewModel, onLogout)
            }
        }
    }
}
