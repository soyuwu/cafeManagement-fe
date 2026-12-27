package com.se114.cafe.feature.auth

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun LoginScreen(onLogin: (username: String, password: String) -> Unit, onSignUp: () -> Unit) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val submit = { onLogin(username, password) }

    AuthForm(
        title = "Đăng nhập",
        submitLabel = "Đăng nhập",
        prompt = "Chưa có tài khoản?",
        link = "Đăng ký ngay",
        onSwitch = onSignUp,
        onSubmit = submit
    ) {
        AuthTextField(username, { username = it }, "Email", "Nhập email", Icons.Outlined.Mail, androidx.compose.ui.text.input.KeyboardType.Email)
        PasswordTextField(password, { password = it }, submit)
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    LoginScreen(onLogin = { _, _ -> }, onSignUp = {})
}
