package com.se114.cafe.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.se114.cafe.feature.admin.AdminScreen
import com.se114.cafe.feature.customer.*
import com.se114.cafe.feature.customer.OrdersScreen as CustomerOrdersScreen
import com.se114.cafe.feature.menu.rememberMenuSync
import com.se114.cafe.feature.order.*
import com.se114.cafe.feature.staff.*
import com.se114.cafe.feature.staff.OrdersScreen as StaffOrdersScreen
import com.se114.cafe.ui.theme.CafeRole
import com.se114.cafe.ui.theme.CafeTheme

@Composable
fun AppNavGraph(model: StaffOrdersViewModel = viewModel(), orders: OrderViewModel = viewModel(), startDestination: String = "orders") {
    val nav = rememberNavController()
    val menu by model.state.collectAsState()
    val draft by model.draft.collectAsState()
    val action by orders.state.collectAsState()
    val activity = LocalActivity.current
    CafeTheme(CafeRole.Staff) {
        if (!menuNetworkReady { activity?.finish() }) return@CafeTheme
        NavHost(nav, startDestination = startDestination) {
            composable("orders") {
                var retry by remember { mutableIntStateOf(0) }
                val queue = rememberOrderRead(retry, action.revision, orders::queue)
                StaffOrdersScreen(menu, queue, { retry++ }, { nav.navigate("orders/$it") },
                    { nav.navigate("counter") }, orders::status,
                    { id, available -> orders.availability(id.toLong(), available) { model.setAvailability(id, it) } },
                    model::refreshProducts, model::refreshAvailability, { nav.navigate("admin") })
            }
            composable("admin") {
                CafeTheme(CafeRole.Admin) { AdminScreen() }
            }
            composable("counter") {
                var retry by remember { mutableIntStateOf(0) }
                val tables = rememberOrderRead(retry, action.revision, orders::tables)
                LaunchedEffect(action.createdId) {
                    action.createdId?.let { id ->
                        nav.navigate("orders/$id") { popUpTo("counter") { inclusive = true } }
                        orders.openedOrder()
                    }
                }
                Column {
                    OrderReadStatus(tables) { retry++ }
                    CounterOrderScreen(menu.products, menu.categories, model::refreshProducts, model::refreshAvailability,
                        { nav.popBackStack() }, draft, tables.data.orEmpty(), model::editDraft, action.revision) {
                        orders.create(draft.request(), atCounter = true) { model.editDraft(CounterDraft()) }
                    }
                }
            }
            composable("orders/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = requireNotNull(entry.arguments).getLong("id")
                var retry by remember { mutableIntStateOf(0) }
                val detail = rememberOrderRead(id to retry, action.revision) { orders.detail(id) }
                val order = detail.data
                if (order == null) {
                    Column {
                        StaffHeader("Chi tiết đơn", { nav.popBackStack() })
                        OrderReadStatus(detail) { retry++ }
                    }
                } else {
                    OrderDetailScreen(order, { nav.popBackStack() },
                        { order.stage.next?.let { orders.status(id, it) } },
                        { orders.status(id, "CANCELLED") }, { transfer, ref -> orders.pay(order, transfer, ref) })
                }
            }
        }
        OrderFeedback(action, orders::clearError)
    }
}

private const val CustomerMenu = "customer/menu"
private const val CustomerCart = "customer/cart"
private const val CustomerOrders = "customer/orders"

@Composable
fun AppNavGraphCustomer(model: CustomerViewModel = viewModel(), orders: OrderViewModel = viewModel()) {
    val nav = rememberNavController()
    val state by model.state.collectAsState()
    val action by orders.state.collectAsState()
    val activity = LocalActivity.current
    CafeTheme(CafeRole.Customer) {
        if (!menuNetworkReady { activity?.finish() }) return@CafeTheme
        NavHost(nav, startDestination = CustomerMenu) {
            composable(CustomerMenu) {
                val sync = rememberMenuSync(model::refreshProducts, model::refreshAvailability)
                MenuScreen(state, sync, model::setQuantity, { nav.navigate(CustomerCart) }, { nav.navigate(CustomerOrders) })
            }
            composable(CustomerCart) {
                var retry by remember { mutableIntStateOf(0) }
                val tables = rememberOrderRead(retry, action.revision, orders::tables)
                val sync = rememberMenuSync(model::refreshProducts, model::refreshAvailability, action.revision)
                LaunchedEffect(action.createdId) {
                    if (action.createdId != null) {
                        nav.navigate(CustomerOrders) { popUpTo(CustomerCart) { inclusive = true } }
                        orders.openedOrder()
                    }
                }
                Column {
                    OrderReadStatus(tables) { retry++ }
                    CartScreen(state, sync, model::setQuantity, model::setNote, tables.data.orEmpty(), model::selectTable,
                        { state.request()?.let { orders.create(it, atCounter = false, model::clearCart) } },
                        { nav.popBackStack() })
                }
            }
            composable(CustomerOrders) {
                var retry by remember { mutableIntStateOf(0) }
                val history = rememberOrderRead(retry, action.revision, orders::history)
                val (active, past) = history.data.orEmpty().partition { it.orderStatus in setOf("PENDING", "PREPARING", "READY") }
                Column {
                    OrderReadStatus(history) { retry++ }
                    CustomerOrdersScreen(active.map { it.activeCard() }, past.map { it.pastCard() },
                        onBackClick = { nav.popBackStack() }, loaded = history.data != null)
                }
            }
        }
        OrderFeedback(action, orders::clearError)
    }
}
