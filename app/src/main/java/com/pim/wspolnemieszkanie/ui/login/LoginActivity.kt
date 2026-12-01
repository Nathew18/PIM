package com.pim.wspolnemieszkanie.ui.login

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import com.pim.wspolnemieszkanie.ui.main.MainActivity
import com.pim.wspolnemieszkanie.ui.theme.WspolneMieszkanieTheme

class LoginActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (authViewModel.isLoggedIn) {
            openMain()
            return
        }
        enableEdgeToEdge()
        setContent {
            WspolneMieszkanieTheme {
                LaunchedEffect(authViewModel.isLoggedIn) {
                    if (authViewModel.isLoggedIn) openMain()
                }
                LoginScreen(authViewModel)
            }
        }
    }

    // finish(), żeby przycisk "wstecz" w MainActivity nie wracał do logowania.
    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
