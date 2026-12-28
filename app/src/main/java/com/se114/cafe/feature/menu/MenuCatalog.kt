package com.se114.cafe.feature.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.se114.cafe.network.dto.ProductVariantResponse
import com.se114.cafe.ui.components.CafeCard
import com.se114.cafe.ui.components.CafeFilterChip
import com.se114.cafe.ui.components.CafeStatusTone
import com.se114.cafe.ui.components.ProductImage
import com.se114.cafe.ui.components.StatusBadge
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

data class MenuCategory(val id: String, val name: String)

data class MenuProduct(
    val id: String,
    val name: String,
    val categoryId: String,
    val variants: List<ProductVariantResponse>,
    val available: Boolean = true,
    val minPrice: BigDecimal? = null,
    val imageUrl: String? = null
)

fun dong(value: BigDecimal): String = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(value) + "đ"

@Composable
fun MenuCatalog(
    products: List<MenuProduct>,
    categories: List<MenuCategory>,
    category: String?,
    quantities: Map<String, Int>,
    onCategoryChange: (String) -> Unit,
    onProductClick: (MenuProduct) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val visible = products.filter { it.categoryId == category }
        if (categories.isEmpty()) {
            Text("Chưa có sản phẩm", Modifier.padding(horizontal = 16.dp))
        }
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { item ->
                CafeFilterChip(
                    label = item.name,
                    selected = item.id == category,
                    onClick = { onCategoryChange(item.id) },
                    shape = CircleShape
                )
            }
        }
        if (categories.isNotEmpty() && visible.isEmpty()) {
            Text("Chưa có món trong danh mục này", Modifier.padding(horizontal = 16.dp))
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visible, key = { it.id }) { product ->
                MenuProductCard(product, quantities[product.id] ?: 0, { onProductClick(product) })
            }
        }
    }
}

@Composable
fun MenuProductCard(product: MenuProduct, quantity: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    CafeCard(
        modifier = modifier.fillMaxWidth(),
        enabled = product.variants.isNotEmpty(),
        containerColor = if (product.available) colors.surface else colors.surfaceVariant,
        border = BorderStroke(1.dp, if (quantity > 0) colors.secondary else colors.outline),
        contentPadding = PaddingValues(12.dp),
        verticalSpacing = 4.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProductImage(imageUrl = product.imageUrl, modifier = Modifier.size(88.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(product.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    if (quantity > 0) Surface(
                        shape = CircleShape,
                        color = colors.secondary,
                        contentColor = colors.onSecondary
                    ) {
                        Text(
                            quantity.toString(),
                            Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                product.minPrice?.let { Text("Từ " + dong(it), style = MaterialTheme.typography.bodyMedium) }
                if (!product.available) StatusBadge("Tạm hết", CafeStatusTone.Warning)
                if (product.variants.isEmpty()) Text("Chưa có kích cỡ", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
