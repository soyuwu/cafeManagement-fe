package com.se114.cafe.feature.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.se114.cafe.feature.menu.MenuCatalog
import com.se114.cafe.feature.menu.MenuSelectionDialog
import com.se114.cafe.feature.menu.MenuSync
import com.se114.cafe.ui.components.CafeLoadFeedback
import com.se114.cafe.ui.components.LoadStatus
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.ui.components.CafeSystemBarStyle
import com.se114.cafe.ui.components.CafeTextField

@Composable
internal fun MenuScreen(
    state: CustomerState,
    sync: MenuSync,
    onQuantityChange: (String, Long, Int) -> Unit,
    onViewCart: () -> Unit,
    onOpenOrders: () -> Unit
) {
    CafeSystemBarStyle(darkHeader = false)

    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val (products, categories) = state.menu
    val category = selectedCategory?.takeIf { id -> categories.any { it.id == id } } ?: categories.firstOrNull()?.id

    Scaffold(
        snackbarHost = { CafeLoadFeedback(sync.status, sync.retry) },
        bottomBar = {
            if (state.quantity > 0) {
                Surface(
                    onClick = onViewCart,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        Modifier
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Xem giỏ hàng · ${state.quantity} món", style = MaterialTheme.typography.labelLarge)
                        Text(dong(state.total), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Hôm nay uống gì?", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                OutlinedIconButton(
                    onClick = onOpenOrders,
                    modifier = Modifier.size(48.dp),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = "Đơn của tôi")
                }
            }
            CafeTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                label = "Tìm món",
                leadingIcon = { Icon(Icons.Outlined.Search, null) }
            )

            if (categories.isNotEmpty() || (sync.status == LoadStatus.Ready)) {
                MenuCatalog(
                    products = products.filter { it.name.contains(query.trim(), ignoreCase = true) },
                    categories = categories,
                    category = category,
                    quantities = state.cart.groupBy { it.productId }.mapValues { (_, lines) -> lines.sumOf { it.quantity } },
                    onCategoryChange = { selectedCategory = it },
                    onProductClick = { editing = it.id },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    products.find { it.id == editing }?.let { product ->
        MenuSelectionDialog(
            product = product,
            quantitiesByVariant = state.cart.filter { it.productId == product.id }.associate { it.variantId to it.quantity },
            onQuantityChange = { variant, quantity ->
                onQuantityChange(product.id, variant, quantity)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
}
