package com.se114.cafe.feature.staff

import com.se114.cafe.network.dto.ProductVariantResponse
import com.se114.cafe.feature.menu.MenuProduct
import org.junit.Assert.*
import org.junit.Test

class StaffOrdersTest {
    private val product = MenuProduct("coffee", "Coffee", "Coffee", listOf(ProductVariantResponse(2, "M", 35000.toBigDecimal(), true)))

    @Test fun draft_retainsUnavailableSelectionsAndUsesUpdatedPrices() {
        val draft = DraftItem(product.id, 2, product.name, "M", 30000.toBigDecimal(), 2)
        val row = draft.resolve(product)
        assertTrue(row.priceChanged)
        assertEquals(70000.toBigDecimal(), row.amount)
        assertNull(row.issue)
        assertEquals("Tạm hết", draft.resolve(product.copy(available = false)).issue)
        assertEquals("Kích cỡ đã ngừng bán", draft.resolve(product.copy(variants = emptyList())).issue)
        assertEquals(draft, draft.resolve(null).item)
        assertNull(draft.resolve(null).line)
    }

    @Test fun counterDraft_isNotSharedWithAnotherSessionViewModel() {
        val first = StaffOrdersViewModel()
        val draft = CounterDraft(listOf(DraftItem("8", 4, "Latte", "M", 30000.toBigDecimal(), 2)), 9, "ít đá")
        try {
            first.editDraft(draft)
            assertEquals(CounterDraft(), StaffOrdersViewModel().draft.value)
            assertEquals(draft, first.draft.value)
        } finally {
            first.editDraft(CounterDraft())
        }
    }

    @Test fun counterDraft_buildsRequestFromServerIdsAndLeavesPricesToServer() {
        val item = DraftItem("17", 23, "Latte", "M", 35000.toBigDecimal(), 2)
        val draft = CounterDraft(listOf(item), 5000000000L, " ít đá ")
        val request = draft.request()
        assertEquals(5000000000L, request.tableId)
        assertEquals(17L, request.items.single().productId)
        assertEquals(23L, request.items.single().variantId)
        assertEquals(2, request.items.single().quantity)
        assertEquals("ít đá", request.note)
        assertNull(draft.copy(tableId = null).request().tableId)
    }
}
