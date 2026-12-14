package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.dao.SaleOrderWithItems
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DepartmentEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.SaleOrderEntity
import com.example.data.local.entity.SaleOrderItemEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.i18n.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.viewmodel.PosState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    settings: StoreSettingsEntity,
    departments: List<DepartmentEntity>,
    products: List<ProductEntity>,
    customers: List<CustomerEntity>,
    employees: List<EmployeeEntity>,
    orders: List<SaleOrderWithItems>,
    posState: PosState,
    onSetOrderType: (String) -> Unit,
    onSetPaymentMethod: (String) -> Unit,
    onSetDiscount: (Double) -> Unit,
    onSetDeliveryFee: (Double?) -> Unit,
    onSelectCustomer: (CustomerEntity?) -> Unit,
    onUpdateCustomerFields: (String, String, String) -> Unit,
    onSelectCourier: (Long?) -> Unit,
    onAddToCart: (ProductEntity, Double) -> Unit,
    onAddByBarcode: (String) -> Boolean,
    onUpdateCartQty: (Long, Double) -> Unit,
    onToggleWholesale: (Long) -> Unit,
    onClearCart: () -> Unit,
    onCompleteOrder: () -> Unit,
    onProcessReturn: (SaleOrderEntity, SaleOrderItemEntity, Double, String) -> Unit,
    onShowReceipt: (SaleOrderWithItems) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic

    var searchQuery by remember { mutableStateOf("") }
    var selectedDeptId by remember { mutableStateOf<Long?>(null) }
    var showScanner by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showReturnsDialog by remember { mutableStateOf(false) }
    var weightDialogProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val filteredProducts = remember(products, searchQuery, selectedDeptId) {
        products.filter { p ->
            val matchesDept = selectedDeptId == null || p.departmentId == selectedDeptId
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                p.nameEn.contains(q, ignoreCase = true) ||
                p.nameAr.contains(q, ignoreCase = true) ||
                p.barcode.contains(q, ignoreCase = true)
            matchesDept && matchesQuery
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = { code ->
                showScanner = false
                if (onAddByBarcode(code)) {
                    searchQuery = ""
                } else {
                    searchQuery = code
                }
            },
            onDismiss = { showScanner = false }
        )
    }

    if (weightDialogProduct != null) {
        WeightInputDialog(
            product = weightDialogProduct!!,
            settings = settings,
            onConfirm = { qty ->
                onAddToCart(weightDialogProduct!!, qty)
                weightDialogProduct = null
            },
            onDismiss = { weightDialogProduct = null }
        )
    }

    if (showReturnsDialog) {
        BackHandler { showReturnsDialog = false }
        SalesReturnsDialog(
            settings = settings,
            orders = orders,
            onProcessReturn = onProcessReturn,
            onViewReceipt = onShowReceipt,
            onDismiss = { showReturnsDialog = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 780.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Left / Main Catalog Area
            Column(
                modifier = Modifier
                    .weight(if (isWide) 1.35f else 1f)
                    .fillMaxHeight()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mode switch + Returns Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                        SegmentedButton(
                            selected = posState.orderType == "POS",
                            onClick = { onSetOrderType("POS") },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = { Icon(Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("mode_pos_button")
                        ) {
                            Text(strings.directPosSale, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        SegmentedButton(
                            selected = posState.orderType == "DELIVERY",
                            onClick = { onSetOrderType("DELIVERY") },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = { Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("mode_delivery_button")
                        ) {
                            Text(strings.deliveryOrderMode, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedButton(
                        onClick = { showReturnsDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("open_returns_button")
                    ) {
                        Icon(Icons.Default.AssignmentReturn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.salesReturns, maxLines = 1)
                    }
                }

                // Barcode & Quick Search Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.enterBarcodeOrName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (onAddByBarcode(searchQuery)) {
                                    searchQuery = ""
                                }
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pos_search_input")
                    )

                    Button(
                        onClick = { showScanner = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("pos_scan_button")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = strings.scanBarcode)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.scanBarcode)
                    }
                }

                // Department Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedDeptId == null,
                            onClick = { selectedDeptId = null },
                            label = { Text(strings.all) }
                        )
                    }
                    items(departments, key = { it.id }) { dept ->
                        FilterChip(
                            selected = selectedDeptId == dept.id,
                            onClick = { selectedDeptId = if (selectedDeptId == dept.id) null else dept.id },
                            label = { Text(if (isAr) dept.nameAr else dept.nameEn) }
                        )
                    }
                }

                // Product Grid
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = if (isWide) 16.dp else 84.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        PosProductTile(
                            product = product,
                            settings = settings,
                            isArabic = isAr,
                            onTap = {
                                if (product.unitType == "KG") {
                                    weightDialogProduct = product
                                } else {
                                    onAddToCart(product, 1.0)
                                }
                            }
                        )
                    }
                }
            }

            // Wide screen persistent Cart pane
            if (isWide) {
                Surface(
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    PosCartPanel(
                        settings = settings,
                        posState = posState,
                        customers = customers,
                        employees = employees,
                        onSetPaymentMethod = onSetPaymentMethod,
                        onSetDiscount = onSetDiscount,
                        onSetDeliveryFee = onSetDeliveryFee,
                        onSelectCustomer = onSelectCustomer,
                        onUpdateCustomerFields = onUpdateCustomerFields,
                        onSelectCourier = onSelectCourier,
                        onUpdateCartQty = onUpdateCartQty,
                        onToggleWholesale = onToggleWholesale,
                        onClearCart = onClearCart,
                        onCompleteOrder = onCompleteOrder
                    )
                }
            }
        }

        // Compact screen Floating Cart Button
        if (!isWide) {
            val totalCount = posState.cart.size
            val subtotal = posState.cart.sumOf { it.lineTotal }
            FloatingActionButton(
                onClick = { showCartSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("open_cart_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BadgedBox(
                        badge = {
                            if (totalCount > 0) {
                                Badge { Text(totalCount.toString()) }
                            }
                        }
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = strings.cartTitle)
                    }
                    Text(
                        text = if (totalCount == 0) strings.cartTitle else FormatUtils.money(subtotal, settings, isAr),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showCartSheet) {
        BackHandler { showCartSheet = false }
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false }
        ) {
            Box(modifier = Modifier.height(560.dp)) {
                PosCartPanel(
                    settings = settings,
                    posState = posState,
                    customers = customers,
                    employees = employees,
                    onSetPaymentMethod = onSetPaymentMethod,
                    onSetDiscount = onSetDiscount,
                    onSetDeliveryFee = onSetDeliveryFee,
                    onSelectCustomer = onSelectCustomer,
                    onUpdateCustomerFields = onUpdateCustomerFields,
                    onSelectCourier = onSelectCourier,
                    onUpdateCartQty = onUpdateCartQty,
                    onToggleWholesale = onToggleWholesale,
                    onClearCart = onClearCart,
                    onCompleteOrder = {
                        onCompleteOrder()
                        showCartSheet = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PosProductTile(
    product: ProductEntity,
    settings: StoreSettingsEntity,
    isArabic: Boolean,
    onTap: () -> Unit
) {
    val strings = LocalAppStrings.current
    val name = if (isArabic) product.nameAr else product.nameEn
    val isLow = product.stockQty <= product.lowStockThreshold
    val isOut = product.stockQty <= 0.0

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isOut, onClick = onTap)
            .testTag("pos_product_${product.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (product.unitType == "KG") {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = if (product.unitType == "KG") strings.unitKg else strings.unitPiece,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = FormatUtils.qty(product.stockQty, product.unitType, isArabic),
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isOut -> MaterialTheme.colorScheme.error
                        isLow -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = FormatUtils.money(product.sellingPrice, settings, isArabic),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = strings.addToCart,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PosCartPanel(
    settings: StoreSettingsEntity,
    posState: PosState,
    customers: List<CustomerEntity>,
    employees: List<EmployeeEntity>,
    onSetPaymentMethod: (String) -> Unit,
    onSetDiscount: (Double) -> Unit,
    onSetDeliveryFee: (Double?) -> Unit,
    onSelectCustomer: (CustomerEntity?) -> Unit,
    onUpdateCustomerFields: (String, String, String) -> Unit,
    onSelectCourier: (Long?) -> Unit,
    onUpdateCartQty: (Long, Double) -> Unit,
    onToggleWholesale: (Long) -> Unit,
    onClearCart: () -> Unit,
    onCompleteOrder: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    val subtotal = posState.cart.sumOf { it.lineTotal }
    val deliveryFee = if (posState.orderType == "DELIVERY") {
        posState.customDeliveryFee ?: settings.defaultDeliveryFee
    } else 0.0
    val grandTotal = (subtotal - posState.discountAmount + deliveryFee).coerceAtLeast(0.0)

    var discountText by remember(posState.discountAmount) {
        mutableStateOf(if (posState.discountAmount == 0.0) "" else posState.discountAmount.toString())
    }
    var feeText by remember(posState.customDeliveryFee, settings.defaultDeliveryFee) {
        mutableStateOf((posState.customDeliveryFee ?: settings.defaultDeliveryFee).toString())
    }
    var customerMenuExpanded by remember { mutableStateOf(false) }
    var courierMenuExpanded by remember { mutableStateOf(false) }

    val couriers = remember(employees) {
        employees.filter { it.isCourier || it.role == "COURIER" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.cartTitle, style = MaterialTheme.typography.titleLarge)
            if (posState.cart.isNotEmpty()) {
                TextButton(onClick = onClearCart) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (posState.cart.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.emptyCart,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                posState.cart.forEach { item ->
                    val name = if (isAr) item.product.nameAr else item.product.nameEn
                    val step = if (item.product.unitType == "KG") 0.25 else 1.0
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { onUpdateCartQty(item.product.id, 0.0) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onUpdateCartQty(item.product.id, item.quantity - step) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = null)
                                    }
                                    Text(
                                        text = FormatUtils.qty(item.quantity, item.product.unitType, isAr),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    IconButton(
                                        onClick = { onUpdateCartQty(item.product.id, item.quantity + step) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                    }
                                }
                                if (item.product.wholesalePrice != null && item.product.wholesalePrice > 0.0) {
                                    FilterChip(
                                        selected = item.useWholesale,
                                        onClick = { onToggleWholesale(item.product.id) },
                                        label = {
                                            Text(
                                                if (item.useWholesale) strings.wholesalePriceLabel else strings.retailPriceLabel,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                                Text(
                                    text = FormatUtils.money(item.lineTotal, settings, isAr),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Payment Method Selection
            Text(strings.paymentMethod, style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "CASH" to strings.payCash,
                    "CREDIT" to strings.payCredit,
                    "WALLET" to strings.payWallet
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = posState.paymentMethod == code,
                        onClick = { onSetPaymentMethod(code) },
                        label = { Text(label) }
                    )
                }
            }

            // Customer / Delivery details
            if (posState.orderType == "DELIVERY" || posState.paymentMethod == "CREDIT") {
                Text(strings.customerDetails, style = MaterialTheme.typography.titleSmall)
                Box {
                    OutlinedButton(
                        onClick = { customerMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val selectedCust = customers.firstOrNull { it.id == posState.selectedCustomerId }
                        Text(selectedCust?.name ?: strings.selectCustomer)
                    }
                    DropdownMenu(
                        expanded = customerMenuExpanded,
                        onDismissRequest = { customerMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.selectCustomer) },
                            onClick = {
                                onSelectCustomer(null)
                                customerMenuExpanded = false
                            }
                        )
                        customers.forEach { cust ->
                            DropdownMenuItem(
                                text = {
                                    Text("${cust.name} (${cust.phone})")
                                },
                                onClick = {
                                    onSelectCustomer(cust)
                                    customerMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = posState.customerName,
                    onValueChange = { onUpdateCustomerFields(it, posState.customerPhone, posState.deliveryAddress) },
                    label = { Text(strings.customerName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = posState.customerPhone,
                    onValueChange = { onUpdateCustomerFields(posState.customerName, it, posState.deliveryAddress) },
                    label = { Text(strings.customerPhone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (posState.orderType == "DELIVERY") {
                OutlinedTextField(
                    value = posState.deliveryAddress,
                    onValueChange = { onUpdateCustomerFields(posState.customerName, posState.customerPhone, it) },
                    label = { Text(strings.deliveryAddress) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = {
                            feeText = it
                            onSetDeliveryFee(it.toDoubleOrNull())
                        },
                        label = { Text(strings.deliveryFee) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.weight(1.3f)) {
                        val selectedCourier = couriers.firstOrNull { it.id == posState.selectedCourierId }
                        OutlinedButton(
                            onClick = { courierMenuExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Text(
                                text = selectedCourier?.let { if (isAr) it.nameAr else it.nameEn }
                                    ?: strings.assignCourier,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = courierMenuExpanded,
                            onDismissRequest = { courierMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.noCourierSelected) },
                                onClick = {
                                    onSelectCourier(null)
                                    courierMenuExpanded = false
                                }
                            )
                            couriers.forEach { courier ->
                                DropdownMenuItem(
                                    text = { Text(if (isAr) courier.nameAr else courier.nameEn) },
                                    onClick = {
                                        onSelectCourier(courier.id)
                                        courierMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = discountText,
                onValueChange = {
                    discountText = it
                    onSetDiscount(it.toDoubleOrNull() ?: 0.0)
                },
                label = { Text(strings.discount) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(strings.subtotal, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(FormatUtils.money(subtotal, settings, isAr))
        }
        if (posState.orderType == "DELIVERY") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.deliveryFee, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(FormatUtils.money(deliveryFee, settings, isAr))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(strings.grandTotal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                FormatUtils.money(grandTotal, settings, isAr),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Button(
            onClick = onCompleteOrder,
            enabled = posState.cart.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("complete_sale_button")
        ) {
            Text(strings.completeSale, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun WeightInputDialog(
    product: ProductEntity,
    settings: StoreSettingsEntity,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var weightText by remember { mutableStateOf("0.5") }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(if (isAr) product.nameAr else product.nameEn, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${FormatUtils.money(product.sellingPrice, settings, isAr)} / ${strings.unitKg}",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("0.25", "0.5", "1.0", "1.5", "2.0").forEach { preset ->
                        AssistChip(
                            onClick = { weightText = preset },
                            label = { Text("$preset ${if (isAr) "كجم" else "kg"}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text(strings.weightKgInput) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val parsed = weightText.toDoubleOrNull() ?: 0.0
                Text(
                    "${strings.subtotal}: ${FormatUtils.money(parsed * product.sellingPrice, settings, isAr)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Button(
                        onClick = { if (parsed > 0.0) onConfirm(parsed) },
                        enabled = parsed > 0.0
                    ) {
                        Text(strings.addToCart)
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesReturnsDialog(
    settings: StoreSettingsEntity,
    orders: List<SaleOrderWithItems>,
    onProcessReturn: (SaleOrderEntity, SaleOrderItemEntity, Double, String) -> Unit,
    onViewReceipt: (SaleOrderWithItems) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var query by remember { mutableStateOf("") }
    var selectedItemPair by remember { mutableStateOf<Pair<SaleOrderEntity, SaleOrderItemEntity>?>(null) }
    var returnQtyText by remember { mutableStateOf("") }
    var reasonText by remember { mutableStateOf("") }

    val matchingOrders = remember(orders, query) {
        orders.filter {
            query.isBlank() ||
                it.order.invoiceNumber.contains(query, ignoreCase = true) ||
                it.order.customerName.contains(query, ignoreCase = true)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(540.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.salesReturns, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.lookupInvoice) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedItemPair != null) {
                    val (order, item) = selectedItemPair!!
                    val maxRet = (item.quantity - item.returnedQuantity).coerceAtLeast(0.0)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "${order.invoiceNumber} — ${if (isAr) item.productNameAr else item.productNameEn}",
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = returnQtyText,
                                onValueChange = { returnQtyText = it },
                                label = { Text("${strings.returnQuantity} (max $maxRet)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = reasonText,
                                onValueChange = { reasonText = it },
                                label = { Text(strings.returnReason) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { selectedItemPair = null }) { Text(strings.cancel) }
                                Button(
                                    onClick = {
                                        val q = returnQtyText.toDoubleOrNull() ?: 0.0
                                        if (q > 0.0) {
                                            onProcessReturn(order, item, q, reasonText)
                                            selectedItemPair = null
                                        }
                                    }
                                ) {
                                    Text(strings.processReturn)
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matchingOrders, key = { it.order.id }) { orderWithItems ->
                        val order = orderWithItems.order
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(order.invoiceNumber, fontWeight = FontWeight.Bold)
                                        Text(
                                            FormatUtils.money(order.grandTotal, settings, isAr),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    TextButton(onClick = { onViewReceipt(orderWithItems) }) {
                                        Text(strings.receiptTitle)
                                    }
                                }
                                orderWithItems.items.forEach { item ->
                                    val remaining = (item.quantity - item.returnedQuantity).coerceAtLeast(0.0)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(if (isAr) item.productNameAr else item.productNameEn, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                "${FormatUtils.qty(item.quantity, item.unitType, isAr)} (${strings.returnedLabel}: ${item.returnedQuantity})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (remaining > 0.0) {
                                            OutlinedButton(
                                                onClick = {
                                                    selectedItemPair = order to item
                                                    returnQtyText = remaining.toString()
                                                    reasonText = ""
                                                }
                                            ) {
                                                Text(strings.processReturn)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.close) }
                }
            }
        }
    }
}
