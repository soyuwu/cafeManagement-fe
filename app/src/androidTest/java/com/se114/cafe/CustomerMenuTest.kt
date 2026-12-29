package com.se114.cafe

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.se114.cafe.feature.order.OrderViewModel
import com.se114.cafe.feature.customer.CustomerState
import com.se114.cafe.feature.customer.CustomerViewModel
import com.se114.cafe.feature.menu.*
import com.se114.cafe.navigation.AppNavGraphCustomer
import com.se114.cafe.network.dto.ProductVariantResponse
import com.se114.cafe.ui.components.CafeLoadFeedback
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class CustomerMenuTest {
    @get:Rule val compose = createComposeRule()

    @Test fun customer_searchEditCartAndReturnToMenu() {
        if (android.os.Build.VERSION.SDK_INT >= 37) {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.grantRuntimePermission(instrumentation.targetContext.packageName,
                android.Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
        val size = ProductVariantResponse(5, "M", 35000.toBigDecimal(), true)
        val menu = MenuData(listOf(MenuProduct("7", "Latte", "1", listOf(size), minPrice = size.price),
            MenuProduct("8", "Mocha", "1", listOf(size))), listOf(MenuCategory("1", "Cà phê")))
        val model = CustomerViewModel(CustomerState(menu), null)
        val orders = OrderViewModel(OrderTestApi())
        compose.setContent { AppNavGraphCustomer(model, orders) }
        compose.onNodeWithText("Tìm món").performTextInput("Lat")
        compose.onNodeWithText("Mocha").assertDoesNotExist()
        compose.onNodeWithText("Latte").performClick()
        compose.onNodeWithText("Cập nhật · 35.000đ").performClick()
        compose.onNodeWithText("Xem giỏ hàng · 1 món").performClick()
        compose.onNodeWithText("+").performClick()
        compose.onNodeWithText("Tạm tính (2 món)").assertIsDisplayed()
        compose.onNodeWithText("Đặt món").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithText("Xem giỏ hàng · 2 món").assertIsDisplayed()
        compose.onNodeWithContentDescription("Đơn của tôi").performClick()
        compose.onNodeWithText("Chưa có đơn hàng.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithText("Xem giỏ hàng · 2 món").assertIsDisplayed()
        compose.onNodeWithText("Xem giỏ hàng · 2 món").performClick()
        compose.onNodeWithText("Chọn bàn").performClick()
        compose.onNodeWithText("Bàn A").performClick()
        compose.onNodeWithText("Đặt món").performClick()
        compose.onNodeWithText("CF-123").assertIsDisplayed()
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithText("Xem giỏ hàng", substring = true).assertDoesNotExist()
    }

    @Test fun menuSync_canRetryAfterNetworkError() {
        val firstRead = CompletableDeferred<Unit>()
        var fail = true
        var loaded by mutableStateOf(false)
        compose.setContent {
            val sync = rememberMenuSync({
                firstRead.await()
                if (fail) throw IOException("backend detail")
                loaded = true
            }, {})
            CafeLoadFeedback(sync.status, sync.retry)
            if (loaded) androidx.compose.material3.Text("Đã tải")
        }
        compose.onNodeWithContentDescription("Đang tải").assertIsDisplayed()
        compose.onNodeWithText("Đang tải").assertDoesNotExist()
        compose.runOnIdle { firstRead.complete(Unit) }
        compose.onNodeWithText("Kiểm tra kết nối mạng").assertIsDisplayed()
        compose.onNodeWithText("backend detail").assertDoesNotExist()
        compose.onNodeWithText("Thử lại").performClick()
        compose.onNodeWithText("Kiểm tra kết nối mạng").assertIsDisplayed()
        compose.runOnIdle { fail = false }
        compose.onNodeWithText("Thử lại").performClick()
        compose.onNodeWithText("Đã tải").assertIsDisplayed()
        compose.onNodeWithText("Kiểm tra kết nối mạng").assertDoesNotExist()
    }
}
