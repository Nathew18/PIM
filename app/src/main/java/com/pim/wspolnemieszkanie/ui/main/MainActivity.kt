package com.pim.wspolnemieszkanie.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.pim.wspolnemieszkanie.data.repository.FirebaseAuthRepository
import com.pim.wspolnemieszkanie.ui.chores.ChoresViewModel
import com.pim.wspolnemieszkanie.ui.expenses.ExpensesViewModel
import com.pim.wspolnemieszkanie.ui.flat.FlatViewModel
import com.pim.wspolnemieszkanie.ui.login.LoginActivity
import com.pim.wspolnemieszkanie.ui.shopping.ShoppingViewModel
import com.pim.wspolnemieszkanie.ui.theme.WspolneMieszkanieTheme

class MainActivity : ComponentActivity() {
    private val flatViewModel: FlatViewModel by viewModels()
    private val expensesViewModel: ExpensesViewModel by viewModels()
    private val shoppingViewModel: ShoppingViewModel by viewModels()
    private val choresViewModel: ChoresViewModel by viewModels()
    private val authRepository = FirebaseAuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (authRepository.currentUserId == null) {
            openLogin()
            return
        }
        enableEdgeToEdge()
        setContent {
            WspolneMieszkanieTheme {
                MainScreen(flatViewModel, expensesViewModel, shoppingViewModel, choresViewModel, onLogout = ::logout)
            }
        }
    }

    private fun logout() {
        authRepository.logout()
        openLogin()
    }

    // CLEAR_TASK czyści stos, żeby po wylogowaniu nie dało się wrócić "wstecz" do aplikacji.
    private fun openLogin() {
        val intent = Intent(this, LoginActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
        finish()
    }
}
