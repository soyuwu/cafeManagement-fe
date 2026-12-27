package com.se114.cafe.network

import com.se114.cafe.network.dto.AuthResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

class SessionStore : CookieJar {
    private var cookie: Cookie? = null
    private var persist: (String?) -> Unit = {}
    private val mutableUser = MutableStateFlow<AuthResponse?>(null)
    val user = mutableUser.asStateFlow()
    @Volatile var generation: Long = 0
        private set

    @Synchronized fun initialize(url: HttpUrl, saved: String?, save: (String?) -> Unit) {
        persist = save
        if (cookie == null) cookie = saved?.let { Cookie.parse(url, it) }?.takeIf { it.matches(url) }
    }

    @Synchronized fun hasSession() = cookie != null
    @Synchronized fun authenticated(user: AuthResponse) {
        check(cookie != null) { "Máy chủ chưa cấp phiên đăng nhập." }
        mutableUser.value = user
    }

    @Synchronized fun clear(expectedGeneration: Long = generation) {
        if (expectedGeneration != generation) return
        cookie = null
        generation++
        persist(null)
        mutableUser.value = null
    }

    @Synchronized override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val session = cookies.lastOrNull { it.name == "JSESSIONID" && it.matches(url) } ?: return
        cookie = session.takeIf { it.expiresAt > System.currentTimeMillis() }
        generation++
        persist(cookie?.toString())
    }

    @Synchronized override fun loadForRequest(url: HttpUrl): List<Cookie> =
        listOfNotNull(cookie?.takeIf { it.expiresAt > System.currentTimeMillis() && it.matches(url) })
}
