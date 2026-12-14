package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.DepartmentEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.i18n.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun InventoryScreen(
    settings: StoreSettingsEntity,
    departments: List<DepartmentEntity>,
    products: List<ProductEntity>,
    onSaveProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onSaveDepartment: (DepartmentEntity) -> Unit,
    onDeleteDepartment: (DepartmentEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic

    var searchQuery by remember { mutableStateOf("") }
    var selectedDeptId by remember { mutableStateOf<Long?>(null) }
    var filterMode by remember { mutableStateOf("ALL") } // "ALL", "LOW", "EXPIRY"
    var showScanner by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var showDeptManager by remember { mutableStateOf(false) }

    val deptMap = remember(departments) { departments.associateBy { it.id } }

    val filtered = remember(products, searchQuery, selectedDeptId, filterMode) {
        products.filter { p ->
            val matchesDept = selectedDeptId == null || p.departmentId == selectedDeptId
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                p.nameEn.contains(q, ignoreCase = true) ||
                p.nameAr.contains(q, ignoreCase = true) ||
                p.barcode.contains(q, ignoreCase = true)
            val matchesAlert = when (filterMode) {
                "LOW" -> p.stockQty <= p.lowStockThreshold
                "EXPIRY" -> (FormatUtils.daysUntil(p.expiryDateMillis) ?: 999) <= 7
                else -> true
            }
            matchesDept && matchesSearch && matchesAlert
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = { code ->
                showScanner = false
                searchQuery = code
            },
            onDismiss = { showScanner = false }
        )
    }

    if (showProductDialog) {
        ProductEditorDialog(
            initial = editingProduct,
            departments = departments,
            onSave = {
                onSaveProduct(it)
                showProductDialog = false
            },
            onDismiss = { showProductDialog = false }
        )
    }

    if (showDeptManager) {
        DepartmentsManagerDialog(
            departments = departments,
            onSaveDepartment = onSaveDepartment,
            onDeleteDepartment = onDeleteDepartment,
            onDismiss = { showDeptManager = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showScanner = true }) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = strings.scanBarcode)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("inventory_search_input")
                )

                OutlinedButton(
                    onClick = { showDeptManager = true },
                    modifier = Modifier.testTag("manage_departments_button")
                ) {
                    Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.departmentsTitle)
                }
            }

            // Alert filter chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filterMode == "ALL",
                    onClick = { filterMode = "ALL" },
                    label = { Text("${strings.all} (${products.size})") }
                )
                FilterChip(
                    selected = filterMode == "LOW",
                    onClick = { filterMode = if (filterMode == "LOW") "ALL" else "LOW" },
                    label = { Text(strings.lowStockBadge) }
                )
                FilterChip(
                    selected = filterMode == "EXPIRY",
                    onClick = { filterMode = if (filterMode == "EXPIRY") "ALL" else "EXPIRY" },
                    label = { Text(strings.nearExpiryAlerts) }
                )
            }

            // Department chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { product ->
                    val dept = deptMap[product.departmentId]
                    val margin = product.sellingPrice - product.purchasePrice
                    val daysToExp = FormatUtils.daysUntil(product.expiryDateMillis)
                    val isLow = product.stockQty <= product.lowStockThreshold

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isAr) product.nameAr else product.nameEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${dept?.let { if (isAr) it.nameAr else it.nameEn } ?: ""} • ${product.barcode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingProduct = product
                                            showProductDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = strings.edit)
                                    }
                                    IconButton(onClick = { onDeleteProduct(product) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${strings.purchaseCost}: ${FormatUtils.money(product.purchasePrice, settings, isAr)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "${strings.sellingPrice}: ${FormatUtils.money(product.sellingPrice, settings, isAr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${strings.profitMargin}: ${FormatUtils.money(margin, settings, isAr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (margin >= 0) StatusSuccess else MaterialTheme.colorScheme.error
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isLow) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${strings.stockRemaining}: ${FormatUtils.qty(product.stockQty, product.unitType, isAr)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isLow) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (daysToExp != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (daysToExp <= 7) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (daysToExp <= 0) strings.expired else String.format(strings.expiresInDays, daysToExp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (daysToExp <= 7) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingProduct = null
                showProductDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_product_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.addProduct)
        }
    }
}

@Composable
private fun ProductEditorDialog(
    initial: ProductEntity?,
    departments: List<DepartmentEntity>,
    onSave: (ProductEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic

    var nameEn by remember { mutableStateOf(initial?.nameEn ?: "") }
    var nameAr by remember { mutableStateOf(initial?.nameAr ?: "") }
    var barcode by remember { mutableStateOf(initial?.barcode ?: "${System.currentTimeMillis().toString().takeLast(12)}") }
    var deptId by remember { mutableStateOf(initial?.departmentId ?: departments.firstOrNull()?.id ?: 1L) }
    var unitType by remember { mutableStateOf(initial?.unitType ?: "PIECE") }
    var costText by remember { mutableStateOf(initial?.purchasePrice?.toString() ?: "") }
    var priceText by remember { mutableStateOf(initial?.sellingPrice?.toString() ?: "") }
    var wholesaleText by remember { mutableStateOf(initial?.wholesalePrice?.toString() ?: "") }
    var stockText by remember { mutableStateOf(initial?.stockQty?.toString() ?: "10") }
    var lowThresholdText by remember { mutableStateOf(initial?.lowStockThreshold?.toString() ?: "5") }
    var expiryDaysText by remember {
        val d = FormatUtils.daysUntil(initial?.expiryDateMillis)
        mutableStateOf(d?.toString() ?: "")
    }
    var deptDropdownOpen by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }

    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = {
                barcode = it
                showScanner = false
            },
            onDismiss = { showScanner = false }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp)) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initial == null) strings.addProduct else strings.editProduct,
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text(strings.productNameEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameAr,
                    onValueChange = { nameAr = it },
                    label = { Text(strings.productNameAr) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text(strings.barcodeLabel) },
                    trailingIcon = {
                        IconButton(onClick = { showScanner = true }) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = strings.scanBarcode)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box {
                    val selectedDept = departments.firstOrNull { it.id == deptId }
                    OutlinedButton(
                        onClick = { deptDropdownOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${strings.departmentLabel}: ${selectedDept?.let { if (isAr) it.nameAr else it.nameEn } ?: ""}")
                    }
                    DropdownMenu(
                        expanded = deptDropdownOpen,
                        onDismissRequest = { deptDropdownOpen = false }
                    ) {
                        departments.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(if (isAr) d.nameAr else d.nameEn) },
                                onClick = {
                                    deptId = d.id
                                    deptDropdownOpen = false
                                }
                            )
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = unitType == "PIECE",
                        onClick = { unitType = "PIECE" },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text(strings.unitPiece) }
                    SegmentedButton(
                        selected = unitType == "KG",
                        onClick = { unitType = "KG" },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text(strings.unitKg) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        label = { Text(strings.purchaseCost) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(strings.sellingPrice) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                val costVal = costText.toDoubleOrNull() ?: 0.0
                val priceVal = priceText.toDoubleOrNull() ?: 0.0
                Text(
                    "${strings.profitMargin}: ${String.format("%.2f", priceVal - costVal)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusSuccess,
                    fontWeight = FontWeight.SemiBold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wholesaleText,
                        onValueChange = { wholesaleText = it },
                        label = { Text(strings.wholesalePriceLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text(strings.stockQuantity) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lowThresholdText,
                        onValueChange = { lowThresholdText = it },
                        label = { Text(strings.lowStockThreshold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expiryDaysText,
                        onValueChange = { expiryDaysText = it },
                        label = { Text(strings.expiryDaysOptional) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Button(
                        onClick = {
                            val expDays = expiryDaysText.toIntOrNull()
                            val expMillis = expDays?.let { System.currentTimeMillis() + it * 24L * 3600_000L }
                            onSave(
                                ProductEntity(
                                    id = initial?.id ?: 0L,
                                    departmentId = deptId,
                                    nameEn = nameEn.ifBlank { nameAr }.ifBlank { "Item" },
                                    nameAr = nameAr.ifBlank { nameEn }.ifBlank { "صنف" },
                                    barcode = barcode.trim(),
                                    unitType = unitType,
                                    purchasePrice = costVal,
                                    sellingPrice = priceVal,
                                    wholesalePrice = wholesaleText.toDoubleOrNull(),
                                    stockQty = stockText.toDoubleOrNull() ?: 0.0,
                                    lowStockThreshold = lowThresholdText.toDoubleOrNull() ?: 5.0,
                                    expiryDateMillis = expMillis
                                )
                            )
                        }
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}

@Composable
private fun DepartmentsManagerDialog(
    departments: List<DepartmentEntity>,
    onSaveDepartment: (DepartmentEntity) -> Unit,
    onDeleteDepartment: (DepartmentEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var newNameEn by remember { mutableStateOf("") }
    var newNameAr by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(460.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.departmentsTitle, style = MaterialTheme.typography.titleLarge)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newNameEn,
                        onValueChange = { newNameEn = it },
                        label = { Text("EN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newNameAr,
                        onValueChange = { newNameAr = it },
                        label = { Text("AR") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newNameEn.isNotBlank() || newNameAr.isNotBlank()) {
                                onSaveDepartment(
                                    DepartmentEntity(
                                        code = "dept_${System.currentTimeMillis()}",
                                        nameEn = newNameEn.ifBlank { newNameAr },
                                        nameAr = newNameAr.ifBlank { newNameEn },
                                        sortOrder = departments.size + 1
                                    )
                                )
                                newNameEn = ""
                                newNameAr = ""
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Text(strings.add)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(departments, key = { it.id }) { dept ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (isAr) dept.nameAr else dept.nameEn, fontWeight = FontWeight.Medium)
                                IconButton(onClick = { onDeleteDepartment(dept) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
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
