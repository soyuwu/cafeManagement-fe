package com.se114.cafe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.se114.cafe.feature.auth.LoginScreen
import com.se114.cafe.feature.auth.SignUpScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Box(Modifier.safeDrawingPadding()) {
                val nav = rememberNavController()
                NavHost(nav, startDestination = "login") {
                    composable("login") {
                        LoginScreen(
                            onLogin = { _, _ -> },
                            onSignUp = { nav.navigate("signup") { launchSingleTop = true } }
                        )
                    }
                    composable("signup") {
                        SignUpScreen(
                            onSignUp = { _, _, _, _ -> },
                            onBack = { nav.popBackStack("login", inclusive = false) }
                        )
                    }
                }
            }
        }
    }
}
