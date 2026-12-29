package com.se114.cafe.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.se114.cafe.feature.admin.AdminScreen
import com.se114.cafe.feature.customer.CartScreen
import com.se114.cafe.feature.customer.CustomerViewModel
import com.se114.cafe.feature.customer.MenuScreen
import com.se114.cafe.feature.customer.OrdersScreen as CustomerOrdersScreen
import com.se114.cafe.feature.customer.activeCard
import com.se114.cafe.feature.customer.pastCard
import com.se114.cafe.feature.menu.rememberMenuSync
import com.se114.cafe.feature.order.OrderFeedback
import com.se114.cafe.ui.components.CafeLoadFeedback
import com.se114.cafe.feature.order.OrderViewModel
import com.se114.cafe.feature.order.rememberOrderRead
import com.se114.cafe.network.RetrofitClient
import com.se114.cafe.network.StaffOrderRealtimeEvent
import com.se114.cafe.feature.staff.CounterDraft
import com.se114.cafe.feature.staff.CounterOrderScreen
import com.se114.cafe.feature.staff.OrderDetailScreen
import com.se114.cafe.feature.staff.OrdersScreen as StaffOrdersScreen
import com.se114.cafe.feature.staff.StaffHeader
import com.se114.cafe.feature.staff.StaffOrdersViewModel
import com.se114.cafe.feature.staff.stage
import com.se114.cafe.ui.theme.CafeRole
import com.se114.cafe.ui.theme.CafeTheme
import kotlinx.coroutines.flow.collect

@Composable
fun AppNavGraph(model: StaffOrdersViewModel = viewModel(), orders: OrderViewModel = viewModel(), startDestination: String = "orders", isAdmin: Boolean = false) {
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
                var realtimeConnected by remember { mutableStateOf(false) }
                var refreshRevision by remember { mutableIntStateOf(0) }
                val lifecycle = LocalLifecycleOwner.current.lifecycle
                LaunchedEffect(lifecycle) {
                    lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        try {
                            RetrofitClient.staffOrderRealtime.events().collect { event ->
                                when (event) {
                                    StaffOrderRealtimeEvent.Connected -> {
                                        realtimeConnected = true
                                        refreshRevision++
                                    }
                                    StaffOrderRealtimeEvent.Disconnected -> realtimeConnected = false
                                    is StaffOrderRealtimeEvent.OrderCreated -> refreshRevision++
                                }
                            }
                        } finally {
                            realtimeConnected = false
                        }
                    }
                }
                val queue = rememberOrderRead(
                    key = retry,
                    revision = action.revision,
                    refreshRevision = refreshRevision,
                    realtimeConnected = realtimeConnected,
                    read = orders::queue
                )
                StaffOrdersScreen(
                    state = menu,
                    queue = queue,
                    retry = { retry++ },
                    open = { nav.navigate("orders/$it") },
                    create = { nav.navigate("counter") },
                    advance = orders::status,
                    toggleAvailability = { id, available -> orders.availability(id.toLong(), available) { model.setAvailability(id, it) } },
                    refreshProducts = model::refreshProducts,
                    refreshAvailability = model::refreshAvailability,
                    openAdmin = if (isAdmin) ({ nav.navigate("admin") }) else null
                )
            }
            composable("admin") {
                if (isAdmin) CafeTheme(CafeRole.Admin) {
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.material3.TextButton(onClick = { nav.navigate("orders") }) { androidx.compose.material3.Text("Đơn hàng tại quầy") }
                        AdminScreen()
                    }
                }
            }
            composable("counter") {
                var retry by remember { mutableIntStateOf(0) }
                val tables = rememberOrderRead(retry, action.revision, read = orders::tables)
                LaunchedEffect(action.createdId) {
                    action.createdId?.let { id ->
                        nav.navigate("orders/$id") { popUpTo("counter") { inclusive = true } }
                        orders.openedOrder()
                    }
                }
                CounterOrderScreen(
                    products = menu.products,
                    categories = menu.categories,
                    refreshProducts = model::refreshProducts,
                    refreshAvailability = model::refreshAvailability,
                    back = { nav.popBackStack() },
                    order = draft,
                    tables = tables.data.orEmpty(),
                    update = model::editDraft,
                    revision = action.revision,
                    tableStatus = tables.status,
                    retryTables = { retry++ }
                ) {
                    orders.create(draft.request(), atCounter = true) { model.editDraft(CounterDraft()) }
                }
            }
            composable("orders/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = requireNotNull(entry.arguments).getLong("id")
                var retry by remember { mutableIntStateOf(0) }
                val detail = rememberOrderRead(id to retry, action.revision) { orders.detail(id) }
                val order = detail.data
                if (order == null) {
                    Scaffold(
                        topBar = { StaffHeader("Chi tiết đơn", { nav.popBackStack() }) },
                        snackbarHost = { CafeLoadFeedback(detail.status) { retry++ } }
                    ) { padding -> androidx.compose.foundation.layout.Spacer(Modifier.padding(padding)) }
                } else {
                    OrderDetailScreen(
                        order = order,
                        back = { nav.popBackStack() },
                        advance = { order.stage.next?.let { orders.status(id, it) } },
                        cancel = { orders.status(id, "CANCELLED") },
                        readStatus = { CafeLoadFeedback(detail.status) { retry++ } },
                        collect = { transfer, ref -> orders.pay(order, transfer, ref) }
                    )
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
                val tables = rememberOrderRead(retry, action.revision, read = orders::tables)
                val sync = rememberMenuSync(model::refreshProducts, model::refreshAvailability, action.revision)
                LaunchedEffect(action.createdId) {
                    if (action.createdId != null) {
                        nav.navigate(CustomerOrders) { popUpTo(CustomerCart) { inclusive = true } }
                        orders.openedOrder()
                    }
                }
                CartScreen(
                    state = state,
                    sync = sync,
                    onQuantityChange = model::setQuantity,
                    onNoteChange = model::setNote,
                    tables = tables.data.orEmpty(),
                    selectTable = model::selectTable,
                    submit = { state.request()?.let { orders.create(it, atCounter = false, model::clearCart) } },
                    onBack = { nav.popBackStack() },
                    tableStatus = tables.status,
                    retryTables = { retry++ }
                )
            }
            composable(CustomerOrders) {
                var retry by remember { mutableIntStateOf(0) }
                val history = rememberOrderRead(retry, action.revision, read = orders::history)
                val (active, past) = history.data.orEmpty().partition { it.orderStatus in setOf("PENDING", "PREPARING", "READY") }
                CustomerOrdersScreen(
                    activeOrders = active.map { it.activeCard() },
                    pastOrders = past.map { it.pastCard() },
                    onBackClick = { nav.popBackStack() },
                    loaded = history.data != null,
                    readStatus = { CafeLoadFeedback(history.status) { retry++ } }
                )
            }
        }
        OrderFeedback(action, orders::clearError)
    }
}
