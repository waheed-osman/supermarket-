package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PurchaseLineDraft
import com.example.data.local.dao.PurchaseInvoiceWithItems
import com.example.data.local.dao.SaleOrderWithItems
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.SaleReturnEntity
import com.example.data.local.entity.SpoilageLogEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.data.local.entity.SyncLogEntity
import com.example.i18n.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BarcodeScannerDialog
import kotlinx.coroutines.launch

@Composable
fun FinanceScreen(
    settings: StoreSettingsEntity,
    products: List<ProductEntity>,
    orders: List<SaleOrderWithItems>,
    returns: List<SaleReturnEntity>,
    purchases: List<PurchaseInvoiceWithItems>,
    spoilageLogs: List<SpoilageLogEntity>,
    expenses: List<ExpenseEntity>,
    syncLogs: List<SyncLogEntity>,
    pendingSyncCount: Int,
    isOnline: Boolean,
    isSyncing: Boolean,
    onRecordPurchase: (String, List<PurchaseLineDraft>, String) -> Unit,
    onRecordSpoilage: (ProductEntity, Double, String) -> Unit,
    onAddExpense: (String, String, Double, String) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onExportJsonBackup: suspend () -> String,
    onExportCsvReport: suspend () -> String,
    onRestoreJsonBackup: (String) -> Unit,
    onMergeJsonSync: (String) -> Unit,
    onSaveSyncConfig: (String, String, String, Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onShowReceipt: (SaleOrderWithItems) -> Unit
) {
    val strings = LocalAppStrings.current
    var activeTab by remember { mutableStateOf(0) } // 0=Purchases, 1=Spoilage, 2=Expenses, 3=Reports & Sync

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf(
                0 to strings.tabPurchases,
                1 to strings.tabSpoilage,
                2 to strings.tabExpenses,
                3 to strings.tabReports
            ).forEachIndexed { idx, (tabIdx, label) ->
                SegmentedButton(
                    selected = activeTab == tabIdx,
                    onClick = { activeTab = tabIdx },
                    shape = SegmentedButtonDefaults.itemShape(idx, 4)
                ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        when (activeTab) {
            0 -> PurchasesTab(settings, products, purchases, onRecordPurchase)
            1 -> SpoilageTab(settings, products, spoilageLogs, onRecordSpoilage)
            2 -> ExpensesTab(settings, expenses, onAddExpense, onDeleteExpense)
            3 -> ReportsAndBackupTab(
                settings = settings,
                orders = orders,
                returns = returns,
                purchases = purchases,
                spoilageLogs = spoilageLogs,
                expenses = expenses,
                syncLogs = syncLogs,
                pendingSyncCount = pendingSyncCount,
                isOnline = isOnline,
                isSyncing = isSyncing,
                onExportJsonBackup = onExportJsonBackup,
                onExportCsvReport = onExportCsvReport,
                onRestoreJsonBackup = onRestoreJsonBackup,
                onMergeJsonSync = onMergeJsonSync,
                onSaveSyncConfig = onSaveSyncConfig,
                onSyncNow = onSyncNow,
                onShowReceipt = onShowReceipt
            )
        }
    }
}

@Composable
private fun PurchasesTab(
    settings: StoreSettingsEntity,
    products: List<ProductEntity>,
    purchases: List<PurchaseInvoiceWithItems>,
    onRecordPurchase: (String, List<PurchaseLineDraft>, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var supplier by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(products.firstOrNull()) }
    var qtyText by remember { mutableStateOf("10") }
    var costText by remember { mutableStateOf(products.firstOrNull()?.purchasePrice?.toString() ?: "") }
    var productMenuOpen by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    val draftLines = remember { mutableStateListOf<PurchaseLineDraft>() }

    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = { code ->
                showScanner = false
                val match = products.firstOrNull { it.barcode == code }
                if (match != null) {
                    selectedProduct = match
                    costText = match.purchasePrice.toString()
                }
            },
            onDismiss = { showScanner = false }
        )
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.newPurchaseInvoice, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = supplier,
                        onValueChange = { supplier = it },
                        label = { Text(strings.supplierName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { productMenuOpen = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    selectedProduct?.let { if (isAr) it.nameAr else it.nameEn } ?: strings.all,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            DropdownMenu(expanded = productMenuOpen, onDismissRequest = { productMenuOpen = false }) {
                                products.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text("${if (isAr) p.nameAr else p.nameEn} (${p.barcode})") },
                                        onClick = {
                                            selectedProduct = p
                                            costText = p.purchasePrice.toString()
                                            productMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { showScanner = true }) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = strings.scanBarcode)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it },
                            label = { Text(strings.stockQuantity) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = costText,
                            onValueChange = { costText = it },
                            label = { Text(strings.purchaseCost) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val p = selectedProduct
                                val q = qtyText.toDoubleOrNull() ?: 0.0
                                val c = costText.toDoubleOrNull() ?: 0.0
                                if (p != null && q > 0.0 && c >= 0.0) {
                                    draftLines.add(PurchaseLineDraft(p, q, c))
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Text(strings.add)
                        }
                    }

                    draftLines.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${if (isAr) line.product.nameAr else line.product.nameEn} (${line.quantity} × ${line.unitCost})",
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { draftLines.removeAt(idx) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(strings.expenseNotes) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onRecordPurchase(supplier.ifBlank { "Supplier" }, draftLines.toList(), notes)
                            draftLines.clear()
                            supplier = ""
                            notes = ""
                        },
                        enabled = draftLines.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.recordPurchase)
                    }
                }
            }
        }

        items(purchases, key = { it.invoice.id }) { p ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${p.invoice.invoiceNumber} • ${p.invoice.supplierName}", fontWeight = FontWeight.Bold)
                        Text(FormatUtils.money(p.invoice.totalAmount, settings, isAr), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(FormatUtils.dateTime(p.invoice.createdAt, isAr), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    p.items.forEach { item ->
                        Text(
                            "• ${if (isAr) item.productNameAr else item.productNameEn}: ${item.quantity} × ${FormatUtils.money(item.unitCost, settings, isAr)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpoilageTab(
    settings: StoreSettingsEntity,
    products: List<ProductEntity>,
    spoilageLogs: List<SpoilageLogEntity>,
    onRecordSpoilage: (ProductEntity, Double, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var selectedProduct by remember { mutableStateOf(products.firstOrNull()) }
    var qtyText by remember { mutableStateOf("1") }
    var reason by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.recordSpoilage, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedProduct?.let { if (isAr) it.nameAr else it.nameEn } ?: "")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            products.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${if (isAr) p.nameAr else p.nameEn} (${FormatUtils.qty(p.stockQty, p.unitType, isAr)})") },
                                    onClick = {
                                        selectedProduct = p
                                        menuOpen = false
                                    }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it },
                            label = { Text(strings.stockQuantity) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text(strings.spoilageReason) },
                            singleLine = true,
                            modifier = Modifier.weight(1.6f)
                        )
                    }
                    Button(
                        onClick = {
                            val p = selectedProduct
                            val q = qtyText.toDoubleOrNull() ?: 0.0
                            if (p != null && q > 0.0) {
                                onRecordSpoilage(p, q, reason.ifBlank { "Expired / Damaged" })
                                reason = ""
                            }
                        },
                        enabled = selectedProduct != null && (qtyText.toDoubleOrNull() ?: 0.0) > 0.0,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.recordSpoilage)
                    }
                }
            }
        }

        items(spoilageLogs, key = { it.id }) { log ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isAr) log.productNameAr else log.productNameEn, fontWeight = FontWeight.Bold)
                        Text("${log.reason} • ${FormatUtils.dateTime(log.createdAt, isAr)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "-${FormatUtils.money(log.lossValue, settings, isAr)}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpensesTab(
    settings: StoreSettingsEntity,
    expenses: List<ExpenseEntity>,
    onAddExpense: (String, String, Double, String) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var category by remember { mutableStateOf("ELECTRICITY") }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val categories = listOf(
        "ELECTRICITY" to strings.catElectricity,
        "PACKAGING" to strings.catPackaging,
        "MAINTENANCE" to strings.catMaintenance,
        "SALARIES" to strings.catSalaries,
        "RENT" to strings.catRent,
        "OTHER" to strings.catOther
    )

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.addExpense, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { (code, label) ->
                            FilterChip(
                                selected = category == code,
                                onClick = { category = code },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(strings.expenseTitle) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text(strings.expenseAmount) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text(strings.expenseNotes) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0 && title.isNotBlank()) {
                                onAddExpense(category, title, amt, notes)
                                title = ""
                                amountText = ""
                                notes = ""
                            }
                        },
                        enabled = title.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.addExpense)
                    }
                }
            }
        }

        items(expenses, key = { it.id }) { exp ->
            val catLabel = categories.firstOrNull { it.first == exp.category }?.second ?: exp.category
            Card(shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(exp.title, fontWeight = FontWeight.Bold)
                        Text("$catLabel • ${FormatUtils.dateTime(exp.createdAt, isAr)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        FormatUtils.money(exp.amount, settings, isAr),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    IconButton(onClick = { onDeleteExpense(exp) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsAndBackupTab(
    settings: StoreSettingsEntity,
    orders: List<SaleOrderWithItems>,
    returns: List<SaleReturnEntity>,
    purchases: List<PurchaseInvoiceWithItems>,
    spoilageLogs: List<SpoilageLogEntity>,
    expenses: List<ExpenseEntity>,
    syncLogs: List<SyncLogEntity>,
    pendingSyncCount: Int,
    isOnline: Boolean,
    isSyncing: Boolean,
    onExportJsonBackup: suspend () -> String,
    onExportCsvReport: suspend () -> String,
    onRestoreJsonBackup: (String) -> Unit,
    onMergeJsonSync: (String) -> Unit,
    onSaveSyncConfig: (String, String, String, Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onShowReceipt: (SaleOrderWithItems) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var logFilter by remember { mutableStateOf("SALES") }
    var syncUrl by remember(settings.webSyncUrl) { mutableStateOf(settings.webSyncUrl) }
    var syncToken by remember(settings.webSyncToken) { mutableStateOf(settings.webSyncToken) }
    var storeSyncId by remember(settings.storeSyncId) { mutableStateOf(settings.storeSyncId) }
    var autoSyncEnabled by remember(settings.autoSyncEnabled) { mutableStateOf(settings.autoSyncEnabled) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJsonBackup()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = onExportCsvReport()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) {
                onRestoreJsonBackup(text)
            }
        }
    }

    val mergeJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) {
                onMergeJsonSync(text)
            }
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Web ERP Sync Center Card
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.webSyncCenterTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isOnline) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    if (isOnline) strings.onlineLabel else strings.offlineLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Status Metrics Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (pendingSyncCount > 0) "${strings.pendingChangesLabel}: $pendingSyncCount" else strings.allSyncedLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (pendingSyncCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${strings.lastSyncTimeLabel}: ${settings.lastSyncAt?.let { FormatUtils.dateTime(it, isAr) } ?: strings.neverSyncedLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (settings.lastSyncConflictCount > 0 || settings.lastSyncSummary.isNotBlank()) {
                        Text(
                            text = "${strings.conflictsResolvedLabel}: ${settings.lastSyncConflictCount} • ${settings.lastSyncSummary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = syncUrl,
                        onValueChange = { syncUrl = it },
                        label = { Text(strings.webSyncUrlLabel) },
                        placeholder = { Text("https://erp.example.com/api/sync") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("web_sync_url_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = storeSyncId,
                            onValueChange = { storeSyncId = it },
                            label = { Text(strings.storeSyncIdLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = syncToken,
                            onValueChange = { syncToken = it },
                            label = { Text(strings.webSyncTokenLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.autoSyncLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = autoSyncEnabled,
                            onCheckedChange = { autoSyncEnabled = it },
                            modifier = Modifier.testTag("auto_sync_switch")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSaveSyncConfig(syncUrl, syncToken, storeSyncId, autoSyncEnabled) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_sync_config_button")
                        ) {
                            Text(strings.saveSyncConfig, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                onSaveSyncConfig(syncUrl, syncToken, storeSyncId, autoSyncEnabled)
                                onSyncNow()
                            },
                            enabled = !isSyncing,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_now_button")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isSyncing) strings.syncingLabel else strings.syncNowLabel, maxLines = 1)
                        }
                    }

                    if (syncLogs.isNotEmpty()) {
                        HorizontalDivider()
                        Text(strings.syncLogsTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        syncLogs.take(4).forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${log.direction} • ${log.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${log.message} • ${FormatUtils.dateTime(log.createdAt, isAr)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Unified JSON Backup & Smart Merge Card
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.backupRestoreTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { exportJsonLauncher.launch("marketerp_sync_v2.json") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.exportJsonBackup, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { mergeJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("merge_json_button")
                        ) {
                            Icon(Icons.Default.MergeType, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.mergeJsonSync, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_json_button")
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.importJsonBackup, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { exportCsvLauncher.launch("marketerp_report.csv") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.exportCsvReport, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val json = onExportJsonBackup()
                                    FormatUtils.shareFileContent(
                                        context,
                                        "marketerp_sync_v2.json",
                                        "application/json",
                                        json,
                                        strings.shareBackup
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.shareBackup, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "SALES" to strings.filterSales,
                    "RETURNS" to strings.filterReturns,
                    "PURCHASES" to strings.filterPurchases,
                    "SPOILAGE" to strings.filterSpoilage,
                    "EXPENSES" to strings.filterExpenses
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = logFilter == code,
                        onClick = { logFilter = code },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (logFilter) {
            "SALES" -> items(orders, key = { "s_${it.order.id}" }) { o ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${o.order.invoiceNumber} (${o.order.orderType})", fontWeight = FontWeight.Bold)
                            Text(FormatUtils.dateTime(o.order.createdAt, isAr), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(FormatUtils.money(o.order.grandTotal, settings, isAr), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = { onShowReceipt(o) }) { Text(strings.receiptTitle) }
                    }
                }
            }
            "RETURNS" -> items(returns, key = { "r_${it.id}" }) { r ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${r.invoiceNumber} • ${if (isAr) r.productNameAr else r.productNameEn}", fontWeight = FontWeight.Bold)
                            Text(r.reason, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("-${FormatUtils.money(r.refundAmount, settings, isAr)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            "PURCHASES" -> items(purchases, key = { "p_${it.invoice.id}" }) { p ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${p.invoice.invoiceNumber} • ${p.invoice.supplierName}", fontWeight = FontWeight.Bold)
                            Text(FormatUtils.dateTime(p.invoice.createdAt, isAr), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(FormatUtils.money(p.invoice.totalAmount, settings, isAr), fontWeight = FontWeight.Bold)
                    }
                }
            }
            "SPOILAGE" -> items(spoilageLogs, key = { "sp_${it.id}" }) { s ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isAr) s.productNameAr else s.productNameEn, fontWeight = FontWeight.Bold)
                            Text(s.reason, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("-${FormatUtils.money(s.lossValue, settings, isAr)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            else -> items(expenses, key = { "ex_${it.id}" }) { e ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.title, fontWeight = FontWeight.Bold)
                            Text(FormatUtils.dateTime(e.createdAt, isAr), style = MaterialTheme.typography.bodySmall)
                        }
                        Text("-${FormatUtils.money(e.amount, settings, isAr)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
