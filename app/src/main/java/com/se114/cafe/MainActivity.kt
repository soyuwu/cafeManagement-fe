package com.se114.cafe

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.se114.cafe.feature.auth.LoginScreen
import com.se114.cafe.feature.auth.SignUpScreen
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.se114.cafe.feature.auth.AuthViewModel
import com.se114.cafe.navigation.AppNavGraph
import com.se114.cafe.navigation.AppNavGraphCustomer
import com.se114.cafe.navigation.menuNetworkReady
import com.se114.cafe.network.RetrofitClient
import com.se114.cafe.ui.components.CafeLoadFeedback
import com.se114.cafe.ui.components.CafeLoadingIndicator
import com.se114.cafe.ui.components.LoadStatus
import com.se114.cafe.ui.theme.CafeRole
import com.se114.cafe.ui.theme.CafeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RetrofitClient.initialize(applicationContext)
        // Lock system bar style to light so system Dark Mode never flips icons on light screens.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            CafeTheme(CafeRole.Customer) {
                if (menuNetworkReady { finish() }) AuthNavGraph()
            }
        }
    }
}

@Composable
private fun AuthNavGraph(model: AuthViewModel = viewModel()) {
    val state by model.state.collectAsState()
    val user by model.user.collectAsState()
    if (state.restoring) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Box(Modifier.safeDrawingPadding()) {
        val nav = rememberNavController()
        LaunchedEffect(user?.id) {
            val current = nav.currentBackStackEntry?.destination?.route
            // Keep restored navigation and its ViewModels across configuration changes.
            if ((user == null && current == "home") || (user != null && current != "home")) {
                nav.navigate(if (user == null) "login" else "home") {
                    popUpTo(nav.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
        LaunchedEffect(state.registered) {
            if (state.registered) nav.popBackStack("login", inclusive = false)
        }
        NavHost(nav, startDestination = "login") {
            composable("login") {
                LoginScreen(
                    onLogin = model::login,
                    onSignUp = { nav.navigate("signup") { launchSingleTop = true } }
                )
            }
            composable("signup") {
                SignUpScreen(
                    onSignUp = model::register,
                    onBack = { nav.popBackStack("login", inclusive = false) }
                )
            }
            composable("home") {
                val account = user
                if (account != null) {
                    val role = when (account.role) {
                        "ADMIN" -> CafeRole.Admin
                        "STAFF" -> CafeRole.Staff
                        else -> CafeRole.Customer
                    }
                    CafeTheme(role) {
                        Column(Modifier.fillMaxSize()) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(account.fullName, Modifier.weight(1f))
                                TextButton(onClick = model::logout, enabled = !state.busy) { Text("Đăng xuất") }
                            }
                            Box(Modifier.weight(1f)) {
                                when (account.role) {
                                    "CUSTOMER" -> AppNavGraphCustomer()
                                    "STAFF" -> AppNavGraph()
                                    "ADMIN" -> AppNavGraph(startDestination = "admin", isAdmin = true)
                                    else -> Text("Vai trò tài khoản không được hỗ trợ.")
                                }
                            }
                        }
                    }
                }
            }
        }
        if (state.restoreFailed) {
            Box(Modifier.align(Alignment.BottomCenter)) { CafeLoadFeedback(LoadStatus.Failed, model::restore) }
        }
        if (state.busy || state.error != null || state.registered) AlertDialog(
            onDismissRequest = { if (!state.busy) model.dismiss() },
            text = {
                if (state.busy) CafeLoadingIndicator()
                else Text(if (state.registered) "Đăng ký thành công. Vui lòng đăng nhập." else state.error.orEmpty())
            },
            confirmButton = { if (!state.busy) TextButton(onClick = model::dismiss) { Text("Đóng") } }
        )
    }
}
