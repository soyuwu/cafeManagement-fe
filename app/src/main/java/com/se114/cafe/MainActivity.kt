package com.se114.cafe

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.se114.cafe.feature.auth.LoginScreen
import com.se114.cafe.feature.auth.SignUpScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Lock system bar style to light so system Dark Mode never flips icons on light screens.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            AuthNavGraph()
        }
    }
}

@Composable
private fun AuthNavGraph() {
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
