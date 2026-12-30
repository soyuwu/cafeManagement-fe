package com.se114.cafe.feature.admin

import com.google.gson.JsonParser
import com.se114.cafe.network.api.*
import com.se114.cafe.repository.CategoryRepository
import com.se114.cafe.repository.ProductRepository
import java.time.LocalDate
import java.util.Collections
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
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModelTest {
    private val requests = Collections.synchronizedList(mutableListOf<Request>())
    private val product = """{"id":5000000000,"name":"Latte","categoryId":3,"isAvailable":false,"isActive":true,"description":"Milk","imageUrl":"latte.jpg","sortOrder":8,"variants":[]}"""
    private val variant = """{"id":7,"size":"L","price":12345.67,"isActive":true}"""
    private val staff = """{"id":12,"fullName":"Lan","role":"STAFF"}"""
    private var fail = false
    private val http = OkHttpClient.Builder().addInterceptor { chain ->
        val req = chain.request()
        requests.add(req)
        val path = req.url.encodedPath
        val body = when {
            path.endsWith("uploads/image") -> """{"imageUrl":"https://res.cloudinary.com/demo/image/upload/v1/latte.jpg"}"""
            path.endsWith("revenue") -> """{"paidOrderCount":1,"revenue":6123.45}"""
            path.endsWith("top-products") -> """[{"productName":"A","quantity":1,"revenue":500},{"productName":"B","quantity":3,"revenue":400}]"""
            path.endsWith("categories") && req.method == "GET" -> """[{"id":3,"name":"Coffee"}]"""
            path.endsWith("categories") -> """{"id":4,"name":"Tea"}"""
            path.endsWith("users") && req.method == "GET" -> """[$staff,{"id":2,"role":"CUSTOMER"},{"id":3,"role":"ADMIN"}]"""
            path.endsWith("users") -> staff
            req.method == "DELETE" -> ""
            path.contains("variants") -> variant
            req.method == "GET" -> "[$product]"
            else -> product
        }
        val code = when {
            fail -> 409
            req.method == "DELETE" -> 204
            req.method == "POST" -> 201
            else -> 200
        }
        Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(code).message("test")
            .body(body.toResponseBody("application/json".toMediaType())).build()
    }.build()
    private val retrofit = Retrofit.Builder().baseUrl("http://localhost/").client(http)
        .addConverterFactory(GsonConverterFactory.create()).build()
    private val model = AdminViewModel(retrofit.create(AdminApi::class.java),
        ProductRepository(retrofit.create(ProductApi::class.java)), CategoryRepository(retrofit.create(CategoryApi::class.java)))

    @Before fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun cleanup() = Dispatchers.resetMain()

    private suspend fun finished() = withTimeout(5000) { model.write.first { !it.busy } }
    private fun Request.json() = JsonParser.parseString(Buffer().apply { body!!.writeTo(this) }.readUtf8()).asJsonObject

    @Test fun report_loadsInclusiveDaysAcrossYearsAndRanksByQuantity() = runBlocking {
        val report = model.report(14, 7, LocalDate.of(2027, 1, 2))
        val ranking = requests.single { it.url.encodedPath.endsWith("top-products") }
        assertEquals("2026-12-27", ranking.url.queryParameter("from"))
        assertEquals("2027-01-02", ranking.url.queryParameter("to"))
        assertTrue(requests.all { it.header("X-User-Id") == null })
        val daily = requests.filter { it.url.encodedPath.endsWith("revenue") }
        assertEquals(14, daily.size)
        assertTrue(daily.all { it.url.queryParameter("from") == it.url.queryParameter("to") })
        assertEquals("2026-12-20", daily.first().url.queryParameter("from"))
        assertEquals("2027-01-02", daily.last().url.queryParameter("to"))
        assertEquals("85728.30".toBigDecimal(), report.days.sumOf { it.amount })
        assertEquals("B", report.ranking.first().productName)
        assertEquals("400".toBigDecimal(), report.ranking.first().revenue)
    }

    @Test fun products_createAndHidePreserveMetadataAndAvailability() = runBlocking {
        val catalog = model.catalog()
        val old = catalog.products.single()
        assertEquals("Coffee", catalog.categories.single().name)
        var id: Long? = null
        model.saveProduct(null, " Cold brew ", 3, Availability.Available) { id = it }
        assertNull(finished().error)
        assertEquals(5000000000L, id)
        assertEquals("POST", requests.last().method)
        assertEquals("Cold brew", requests.last().json()["name"].asString)
        model.saveProduct(old, old.name, 3, Availability.Hidden) {}
        assertNull(finished().error)
        val req = requests.last()
        assertEquals("PUT", req.method)
        assertEquals("/api/products/5000000000", req.url.encodedPath)
        assertEquals("Milk", req.json()["description"].asString)
        assertEquals("latte.jpg", req.json()["imageUrl"].asString)
        assertFalse(req.json()["isAvailable"].asBoolean)
        assertFalse(req.json()["isActive"].asBoolean)
        assertFalse(req.json().has("sortOrder"))
    }

    @Test fun products_uploadsSelectedImageBeforeCreatingProduct() = runBlocking {
        val image = SelectedImage("latte.jpg", "image/jpeg", byteArrayOf(1, 2, 3, 4))
        var id: Long? = null
        model.saveProduct(null, "Latte moi", 3, Availability.Available, image) { id = it }
        assertNull(finished().error)
        assertEquals(5000000000L, id)
        assertEquals(listOf("POST /api/uploads/image", "POST /api/products"),
            requests.map { "${it.method} ${it.url.encodedPath}" })
        assertTrue(requests.first().body!!.contentType().toString().startsWith("multipart/form-data"))
        assertEquals("https://res.cloudinary.com/demo/image/upload/v1/latte.jpg",
            requests.last().json()["imageUrl"].asString)
    }

    @Test fun products_rejectsInvalidSelectedImageBeforeUpload() = runBlocking {
        val invalidType = SelectedImage("note.txt", "text/plain", byteArrayOf(1, 2, 3))
        model.saveProduct(null, "Latte moi", 3, Availability.Available, invalidType) {}
        assertNotNull(finished().error)
        assertTrue(requests.isEmpty())

        val oversized = SelectedImage("big.png", "image/png", ByteArray(MAX_PRODUCT_IMAGE_BYTES + 1))
        model.saveProduct(null, "Latte moi", 3, Availability.Available, oversized) {}
        assertNotNull(finished().error)
        assertTrue(requests.isEmpty())
    }

    @Test fun newCategory_usesBackendIdInProductRequest() = runBlocking {
        var categoryId: Long? = null
        model.createCategory(" Tea ") { categoryId = it }
        assertNull(finished().error)
        assertEquals("Tea", requests.last().json()["name"].asString)
        model.saveProduct(null, "Oolong", requireNotNull(categoryId), Availability.Available) {}
        assertNull(finished().error)
        assertEquals(4L, requests.last().json()["categoryId"].asLong)
    }

    @Test fun variants_useServerIdsDecimalPriceWithoutActorHeader() = runBlocking {
        val body = VariantRequest("L", "12345.67".toBigDecimal(), true)
        model.saveVariant(24, null, body) {}
        assertNull(finished().error)
        model.saveVariant(24, 7, body) {}
        assertNull(finished().error)
        model.removeVariant(24, 7) {}
        assertNull(finished().error)
        assertEquals(listOf("POST /api/products/24/variants", "PUT /api/products/24/variants/7",
            "DELETE /api/products/24/variants/7"), requests.map { "${it.method} ${it.url.encodedPath}" })
        assertTrue(requests.all { it.header("X-User-Id") == null })
        assertEquals(body.price, requests.first().json()["price"].asBigDecimal)
    }

    @Test fun staff_filtersRolesAndOnlyConfirmsSuccessfulCreation() = runBlocking {
        assertEquals(listOf("Lan"), model.employees().map { it.fullName })
        val staffRequest = CreateStaff("Lan", "0900000000", "lan@example.com", "test-password")
        var saved = 0
        model.createStaff(staffRequest) { saved++ }
        assertNull(finished().error)
        assertEquals("STAFF", requests.last().json()["role"].asString)
        assertEquals("/api/users", requests.last().url.encodedPath)
        fail = true
        model.createStaff(staffRequest) { saved++ }
        assertNotNull(finished().error)
        assertEquals(1, saved)
    }
}
