package com.se114.cafe.feature.auth

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.input.KeyboardType

@Composable
fun SignUpScreen(
    onSignUp: (fullName: String, phone: String, email: String, password: String) -> Unit,
    onBack: () -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val submit = { onSignUp(fullName, phone, email, password) }

    AuthForm(
        title = "Tạo tài khoản",
        submitLabel = "Đăng ký",
        prompt = "Đã có tài khoản?",
        link = "Đăng nhập",
        onSwitch = onBack,
        onSubmit = submit,
        showBack = true
    ) {
        AuthTextField(fullName, { fullName = it }, "Họ và tên", "Nhập họ và tên", Icons.Outlined.Person)
        AuthTextField(
            phone, { phone = it }, "Số điện thoại", "Nhập số điện thoại",
            Icons.Outlined.Phone, KeyboardType.Phone
        )
        AuthTextField(
            email, { email = it }, "Email", "Nhập email",
            Icons.Outlined.Mail, KeyboardType.Email
        )
        PasswordTextField(password, { password = it }, submit)
    }
}

@Preview(showBackground = true)
@Composable
private fun SignUpScreenPreview() {
    SignUpScreen(onSignUp = { _, _, _, _ -> }, onBack = {})
}
