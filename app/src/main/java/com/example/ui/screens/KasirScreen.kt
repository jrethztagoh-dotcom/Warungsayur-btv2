package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CartItem
import com.example.data.model.PosCategories
import com.example.data.model.PosFormatters
import com.example.data.model.Product
import com.example.ui.viewmodel.PosUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasirScreen(
    state: PosUiState,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onProductPick: (Product) -> Unit,
    onCartStep: (Int, Int) -> Unit,
    onCartRemove: (Int) -> Unit,
    onClearCart: () -> Unit,
    onCashReceivedChange: (String) -> Unit,
    onQuickCash: (String) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onCheckout: () -> Unit,
    onToggleMobileCartSheet: (Boolean) -> Unit
) {
    val q = state.searchQuery.trim().lowercase()
    val filteredProducts = state.products.filter { prod ->
        val matchCat = state.selectedCategory == "Semua" || prod.category == state.selectedCategory
        val matchQuery = q.isEmpty() ||
            prod.name.lowercase().contains(q) ||
            prod.category.lowercase().contains(q)
        matchCat && matchQuery
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 720.dp

        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                ) {
                    CatalogFilterHeader(
                        searchQuery = state.searchQuery,
                        selectedCategory = state.selectedCategory,
                        onSearchChange = onSearchChange,
                        onCategorySelect = onCategorySelect
                    )
                    Spacer(Modifier.height(8.dp))
                    ProductCatalogGrid(
                        products = filteredProducts,
                        columns = 3,
                        onProductPick = onProductPick,
                        modifier = Modifier.weight(1f)
                    )
                }

                CartPaymentCard(
                    state = state,
                    onCartStep = onCartStep,
                    onCartRemove = onCartRemove,
                    onClearCart = onClearCart,
                    onCashReceivedChange = onCashReceivedChange,
                    onQuickCash = onQuickCash,
                    onCustomerNameChange = onCustomerNameChange,
                    onCheckout = onCheckout,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    CatalogFilterHeader(
                        searchQuery = state.searchQuery,
                        selectedCategory = state.selectedCategory,
                        onSearchChange = onSearchChange,
                        onCategorySelect = onCategorySelect
                    )
                    Spacer(Modifier.height(8.dp))
                    ProductCatalogGrid(
                        products = filteredProducts,
                        columns = 2,
                        bottomExtraPadding = 88.dp,
                        onProductPick = onProductPick,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Floating Cart Bar on Compact Phone
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleMobileCartSheet(true) }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("open_cart_bar"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Keranjang",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${state.cart.size} item di keranjang",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = PosFormatters.formatIdr(state.cartTotal),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Bayar",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (state.isMobileCartSheetOpen) {
                ModalBottomSheet(
                    onDismissRequest = { onToggleMobileCartSheet(false) },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ) {
                    CartPaymentContent(
                        state = state,
                        onCartStep = onCartStep,
                        onCartRemove = onCartRemove,
                        onClearCart = onClearCart,
                        onCashReceivedChange = onCashReceivedChange,
                        onQuickCash = onQuickCash,
                        onCustomerNameChange = onCustomerNameChange,
                        onCheckout = onCheckout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 24.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogFilterHeader(
    searchQuery: String,
    selectedCategory: String,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit
) {
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = {
            Text(
                "Cari beras, cabai, bawang, bayam...",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = "Hapus pencarian")
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kasir_search_input")
    )

    Spacer(Modifier.height(10.dp))

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(PosCategories.ALL) { category ->
            val selected = category == selectedCategory
            FilterChip(
                selected = selected,
                onClick = { onCategorySelect(category) },
                label = { Text(category) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("category_chip_$category")
            )
        }
    }
}

@Composable
private fun ProductCatalogGrid(
    products: List<Product>,
    columns: Int,
    bottomExtraPadding: androidx.compose.ui.unit.Dp = 12.dp,
    onProductPick: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    if (products.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.ShoppingBasket,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Barang tidak ditemukan.\nTambah barang baru di tab Produk.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(bottom = bottomExtraPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
    ) {
        items(products, key = { it.id }) { prod ->
            ProductTileCard(
                product = prod,
                onClick = { onProductPick(prod) }
            )
        }
    }
}

@Composable
private fun ProductTileCard(
    product: Product,
    onClick: () -> Unit
) {
    val isOut = product.stock <= 0.0
    val isLow = !isOut && product.stock <= (if (product.unit == "kg") 2.0 else 5.0)

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isOut) 0.58f else 1f)
            .testTag("product_tile_${product.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isOut) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = product.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = PosFormatters.formatIdr(product.sellPrice),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "/ ${product.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isOut) {
                        "Stok Habis"
                    } else {
                        "Stok: ${PosFormatters.formatQty(product.stock, product.unit)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOut || isLow) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun CartPaymentCard(
    state: PosUiState,
    onCartStep: (Int, Int) -> Unit,
    onCartRemove: (Int) -> Unit,
    onClearCart: () -> Unit,
    onCashReceivedChange: (String) -> Unit,
    onQuickCash: (String) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onCheckout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        CartPaymentContent(
            state = state,
            onCartStep = onCartStep,
            onCartRemove = onCartRemove,
            onClearCart = onClearCart,
            onCashReceivedChange = onCashReceivedChange,
            onQuickCash = onQuickCash,
            onCustomerNameChange = onCustomerNameChange,
            onCheckout = onCheckout,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CartPaymentContent(
    state: PosUiState,
    onCartStep: (Int, Int) -> Unit,
    onCartRemove: (Int) -> Unit,
    onClearCart: () -> Unit,
    onCashReceivedChange: (String) -> Unit,
    onQuickCash: (String) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onCheckout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Keranjang Belanja", style = MaterialTheme.typography.titleMedium)
            TextButton(
                onClick = onClearCart,
                enabled = state.cart.isNotEmpty(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("clear_cart_button")
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Kosongkan")
            }
        }

        Spacer(Modifier.height(6.dp))

        if (state.cart.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Keranjang masih kosong. Ketuk barang untuk memilih berat atau jumlah.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                state.cart.forEachIndexed { idx, item ->
                    CartItemRow(
                        item = item,
                        onDecrease = { onCartStep(idx, -1) },
                        onIncrease = { onCartStep(idx, 1) },
                        onRemove = { onCartRemove(idx) }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Total Box
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Jumlah Item",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${state.cart.size} item",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total Bayar",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = PosFormatters.formatIdr(state.cartTotal),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.cashReceivedText,
                onValueChange = onCashReceivedChange,
                label = { Text("Uang Diterima (Rp)") },
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cash_received_input")
            )
            OutlinedTextField(
                value = state.customerName,
                onValueChange = onCustomerNameChange,
                label = { Text("Pembeli / Catatan") },
                placeholder = { Text("Misal: Bu Siti") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("customer_name_input")
            )
        }

        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(
                "exact" to "Uang Pas",
                "10000" to "10.000",
                "20000" to "20.000",
                "50000" to "50.000",
                "100000" to "100.000",
                "clear" to "Reset"
            ).forEach { (mode, label) ->
                OutlinedButton(
                    onClick = { onQuickCash(mode) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.testTag("quick_cash_$mode")
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        val isUnderpaid = state.cashReceivedAmount > 0L && state.cashReceivedAmount < state.cartTotal
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Kembalian", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = if (isUnderpaid) "Kurang bayar" else PosFormatters.formatIdr(state.changeAmount),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isUnderpaid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onCheckout,
            enabled = state.cart.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("checkout_button")
        ) {
            Text(
                text = "Proses Pembayaran & Struk",
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${PosFormatters.formatQty(item.qty, item.unit)} × ${PosFormatters.formatIdr(item.unitPrice)} = ${
                        PosFormatters.formatIdr(item.subtotal)
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDecrease,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Kurangi jumlah", modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onIncrease,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah jumlah", modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Hapus dari keranjang",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
