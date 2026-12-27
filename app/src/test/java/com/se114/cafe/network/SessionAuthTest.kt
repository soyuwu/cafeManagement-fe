package com.se114.cafe.network

import com.se114.cafe.network.api.AuthApi
import com.se114.cafe.network.api.RegisterRequest
import com.se114.cafe.network.dto.AuthRequest
import com.se114.cafe.network.dto.AuthResponse
import com.se114.cafe.repository.AuthRepository
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException

class SessionAuthTest {
    private val url = "https://cafe.example/api/auth/login".toHttpUrl()
    private val user = AuthResponse(42, "Customer", "CUSTOMER")
    private val store = SessionStore()
    private fun issue(id: String = "session-one") {
        store.saveFromResponse(url, listOf(Cookie.parse(url, "JSESSIONID=$id; Path=/; HttpOnly; Secure")!!))
    }
    private val api = object : AuthApi {
        var failMe = false
        var failLogout = false
        var request: AuthRequest? = null
        override suspend fun login(request: AuthRequest): AuthResponse {
            this.request = request
            issue()
            return user
        }
        override suspend fun me(): AuthResponse {
            if (failMe) throw HttpException(retrofit2.Response.error<Any>(401, "".toResponseBody()))
            return user
        }
        override suspend fun logout() {
            if (failLogout) throw java.io.IOException("offline")
        }
        override suspend fun register(request: RegisterRequest) = user
    }

    @Test fun loginUsesServerIdentityAndLogoutClearsCookieAndUser() = runBlocking {
        val repository = AuthRepository(api, store)
        repository.login("  customer@demo.test  ", "password")
        assertEquals("customer@demo.test", api.request!!.email)
        assertEquals(user, store.user.value)
        assertEquals("session-one", store.loadForRequest("https://cafe.example/api/orders".toHttpUrl()).single().value)
        repository.logout()
        assertNull(store.user.value)
        assertTrue(store.loadForRequest(url).isEmpty())
    }

    @Test fun cookieIsScopedToHostAndHttpsAndCanBeRestored() = runBlocking {
        var persisted: String? = null
        store.initialize(url, null) { persisted = it }
        issue()
        assertTrue(store.loadForRequest("https://other.example/".toHttpUrl()).isEmpty())
        assertTrue(store.loadForRequest("http://cafe.example/".toHttpUrl()).isEmpty())
        val restored = SessionStore()
        restored.initialize(url, persisted) {}
        assertNull(restored.user.value)
        AuthRepository(api, restored).restore()
        assertEquals(user, restored.user.value)
        store.clear()
        assertNull(persisted)
    }

    @Test fun expiredServerSessionReturnsToLoggedOutState() = runBlocking {
        issue()
        store.authenticated(user)
        api.failMe = true
        AuthRepository(api, store).restore()
        assertFalse(store.hasSession())
        assertNull(store.user.value)
    }

    @Test fun failedLogoutRetainsSessionSoUserCanRetryRevocation() = runBlocking {
        issue()
        store.authenticated(user)
        api.failLogout = true
        try { AuthRepository(api, store).logout(); fail("Expected network error") }
        catch (_: java.io.IOException) { }
        assertEquals(user, store.user.value)
        assertTrue(store.hasSession())
    }

    @Test fun unauthorizedResponseClearsSessionAndRequestsCarryClientHeader() {
        issue()
        store.authenticated(user)
        val client = OkHttpClient.Builder().addInterceptor(SessionInterceptor(store)).addInterceptor { chain ->
            assertEquals("android", chain.request().header("X-Cafe-Client"))
            assertNull(chain.request().header("X-User-Id"))
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(401)
                .message("Unauthorized").body("".toResponseBody()).build()
        }.build()
        client.newCall(Request.Builder().url(url).build()).execute().close()
        assertNull(store.user.value)
        assertFalse(store.hasSession())
    }

    @Test fun oldUnauthorizedResponseCannotEraseNewLogin() {
        issue()
        val previous = store.generation
        store.clear()
        issue("new-session")
        store.authenticated(user)
        store.clear(previous)
        assertEquals(user, store.user.value)
        assertEquals("new-session", store.loadForRequest(url).single().value)
    }
}
