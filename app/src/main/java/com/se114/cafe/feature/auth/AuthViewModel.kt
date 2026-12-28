package com.se114.cafe.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.se114.cafe.network.api.RegisterRequest
import com.se114.cafe.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class AuthUiState(val restoring: Boolean = true, val busy: Boolean = false, val error: String? = null, val registered: Boolean = false, val restoreFailed: Boolean = false)

class AuthViewModel(private val repository: AuthRepository = AuthRepository()) : ViewModel() {
    private val mutable = MutableStateFlow(AuthUiState())
    val state = mutable.asStateFlow()
    val user = repository.session.user

    init { restore() }

    fun restore() = submit(restoring = true) { repository.restore() }

    fun dismiss() { mutable.value = mutable.value.copy(error = null, registered = false) }
    fun login(email: String, password: String) = submit {
        require(email.isNotBlank() && password.isNotBlank()) { "Vui lòng nhập email và mật khẩu." }
        repository.login(email, password)
    }
    fun register(name: String, phone: String, email: String, password: String) = submit {
        require(listOf(name, phone, email, password).all { it.isNotBlank() }) { "Vui lòng điền đầy đủ thông tin." }
        repository.register(RegisterRequest(name.trim(), phone.trim(), email.trim(), password))
        mutable.value = mutable.value.copy(registered = true)
    }
    fun logout() = submit { repository.logout() }

    private fun submit(restoring: Boolean = false, action: suspend () -> Unit) {
        if (state.value.busy) return
        mutable.value = state.value.copy(busy = true, restoring = restoring, restoreFailed = false, error = null, registered = false)
        viewModelScope.launch {
            try { action() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                if (restoring) {
                    mutable.value = state.value.copy(restoreFailed = true)
                    return@launch
                }
                val message = when (error) {
                    is HttpException -> when (error.code()) {
                        401 -> "Email hoặc mật khẩu không đúng, hoặc phiên đã hết hạn."
                        400 -> "Thông tin không hợp lệ. Vui lòng kiểm tra email và các trường đã nhập."
                        409 -> "Email hoặc số điện thoại đã được sử dụng."
                        else -> "Không thể xác thực (HTTP ${error.code()})."
                    }
                    is IOException -> "Không kết nối được máy chủ. Vui lòng thử lại."
                    is IllegalArgumentException, is IllegalStateException -> error.message ?: "Không thể đăng nhập."
                    else -> "Không đọc được phản hồi đăng nhập."
                }
                mutable.value = state.value.copy(error = message)
            } finally { mutable.value = state.value.copy(busy = false, restoring = false) }
        }
    }
}
