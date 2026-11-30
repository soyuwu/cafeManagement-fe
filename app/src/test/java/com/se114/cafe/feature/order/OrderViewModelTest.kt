package com.se114.cafe.feature.order

import com.google.gson.JsonParser
import com.se114.cafe.network.api.OrderApi
import com.se114.cafe.network.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
class OrderViewModelTest {
    private val order = """{"id":5000000000,"orderCode":"CF123","orderSource":"STAFF","orderStatus":"PENDING","paymentStatus":"UNPAID","totalAmount":37250.50,"discountAmount":0,"createdAt":"2026-01-01T09:00:00","items":[]}"""
    private val draft = CreateOrder(9, listOf(OrderItemRequest(4, 7, 2)), "ít đá")
    private var status = 201
    private var responseBody = order
    private val requests = mutableListOf<Triple<String, String?, String>>()
    private val release = CountDownLatch(1)
    private val client = OkHttpClient.Builder().addInterceptor { chain ->
        check(release.await(5, TimeUnit.SECONDS))
        val request = chain.request()
        val json = Buffer().apply { request.body?.writeTo(this) }.readUtf8()
        requests += Triple("${request.method} ${request.url.encodedPath}", request.header("X-User-Id"), json)
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(status).message("test")
            .body(responseBody.toResponseBody("application/json".toMediaType())).build()
    }.build()
    private val api = Retrofit.Builder().baseUrl("http://localhost/").client(client)
        .addConverterFactory(GsonConverterFactory.create()).build().create(OrderApi::class.java)
    private val model = OrderViewModel(api, 11, 23)

    @Before fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun cleanup() = Dispatchers.resetMain()

    private suspend fun finished() = withTimeout(5000) { model.state.first { !it.sending } }

    @Test fun checkout_waitsForServerAndSendsOnlyOnce() = runBlocking {
        var cleared = 0
        model.create(draft, false) { cleared++ }
        model.create(draft, false) { cleared++ }
        assertTrue(model.state.value.sending)
        assertEquals(0, cleared)
        release.countDown()
        assertEquals(5000000000L, finished().createdId)
        assertEquals(1, cleared)
        val (path, actor, body) = requests.single()
        assertEquals("POST /api/orders", path)
        assertEquals("23", actor)
        val json = JsonParser.parseString(body).asJsonObject
        assertEquals(9L, json["tableId"].asLong)
        assertEquals(7L, json["items"].asJsonArray[0].asJsonObject["variantId"].asLong)
    }

    @Test fun counter_conflictKeepsDraftAndReportsError() = runBlocking {
        status = 409
        responseBody = "{}"
        release.countDown()
        var cleared = false
        model.create(draft.copy(tableId = null), true) { cleared = true }
        val state = finished()
        assertFalse(cleared)
        assertNull(state.createdId)
        assertNotNull(state.error)
        assertEquals("POST /api/staff/orders", requests.single().first)
        assertEquals("11", requests.single().second)
    }

    @Test fun statusAndPayment_useServerIdAndExactDecimalTotal() = runBlocking {
        status = 200
        release.countDown()
        val record = model.detail(5000000000L)
        model.status(record.id, "PREPARING")
        assertNull(finished().error)
        responseBody = """{"id":3,"status":"SUCCESS"}"""
        model.pay(record, true, " REF-1 ")
        assertNull(finished().error)
        assertEquals(listOf("GET /api/staff/orders/5000000000", "PATCH /api/staff/orders/5000000000/status",
            "POST /api/staff/orders/5000000000/payments"), requests.map { it.first })
        assertEquals("PREPARING", JsonParser.parseString(requests[1].third).asJsonObject["status"].asString)
        val payment = JsonParser.parseString(requests.last().third).asJsonObject
        assertEquals("BANK_TRANSFER", payment["method"].asString)
        assertEquals("REF-1", payment["referenceCode"].asString)
        assertEquals("37250.50".toBigDecimal(), payment["amount"].asBigDecimal)
    }
}
