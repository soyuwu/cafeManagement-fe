package com.se114.cafe

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.se114.cafe.feature.admin.AdminScreen
import com.se114.cafe.feature.admin.AdminViewModel
import com.se114.cafe.network.api.AdminApi
import com.se114.cafe.network.api.CategoryApi
import com.se114.cafe.network.api.ProductApi
import com.se114.cafe.repository.CategoryRepository
import com.se114.cafe.repository.ProductRepository
import com.se114.cafe.ui.theme.CafeRole
import com.se114.cafe.ui.theme.CafeTheme
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.atomic.AtomicBoolean

class AdminLoadFeedbackTest {
    @get:Rule val compose = createComposeRule()

    @Test fun failedOverviewShowsOneMessageAndRetryLoadsCurrentTab() {
        val online = AtomicBoolean(false)
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val success = online.get()
            val body = if (success) """[{"id":1,"fullName":"Lan","role":"STAFF"}]""" else "backend detail"
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(if (success) 200 else 503).message("test")
                .body(body.toResponseBody("application/json".toMediaType())).build()
        }.build()
        val retrofit = Retrofit.Builder().baseUrl("http://localhost/").client(client)
            .addConverterFactory(GsonConverterFactory.create()).build()
        val model = AdminViewModel(
            retrofit.create(AdminApi::class.java),
            ProductRepository(retrofit.create(ProductApi::class.java)),
            CategoryRepository(retrofit.create(CategoryApi::class.java))
        )
        compose.setContent { CafeTheme(CafeRole.Admin) { AdminScreen(model) } }

        val message = hasText("Kiểm tra kết nối mạng")
        compose.waitUntil(5_000) { compose.onAllNodes(message).fetchSemanticsNodes().size == 1 }
        compose.onNodeWithText("503", substring = true).assertDoesNotExist()
        compose.onNode(hasText("Nhân viên") and hasClickAction()).performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(message).fetchSemanticsNodes().size == 1 }
        online.set(true)
        compose.onNodeWithText("Thử lại").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Lan").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Lan").assertIsDisplayed()
        compose.onNode(message).assertDoesNotExist()
    }
}
