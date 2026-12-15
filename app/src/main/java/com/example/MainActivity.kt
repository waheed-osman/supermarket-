package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.i18n.LocalAppStrings
import com.example.i18n.getStrings
import com.example.ui.components.ReceiptDialog
import com.example.ui.components.StoreBrandingDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeliveryScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.StaffScreen
import com.example.ui.theme.MarketErpTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.ErpViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ErpViewModel = viewModel()
            MarketErpRoot(viewModel = viewModel)
        }
    }
}

private data class NavItemMeta(
    val tab: AppTab,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketErpRoot(viewModel: ErpViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val financeSubTab by viewModel.financeSubTab.collectAsStateWithLifecycle()
    val departments by viewModel.departments.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val returns by viewModel.returns.collectAsStateWithLifecycle()
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()
    val spoilageLogs by viewModel.spoilageLogs.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val employees by viewModel.employees.collectAsStateWithLifecycle()
    val presetShifts by viewModel.presetShifts.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val kpis by viewModel.dashboardKpis.collectAsStateWithLifecycle()
    val courierSummaries by viewModel.courierSummaries.collectAsStateWithLifecycle()
    val posState by viewModel.posState.collectAsStateWithLifecycle()
    val latestReceipt by viewModel.latestReceipt.collectAsStateWithLifecycle()

    val isArabic = settings.languageCode == "ar"
    val strings = remember(isArabic) { getStrings(isArabic) }
    val snackbarHostState = remember { SnackbarHostState() }
    var showBrandingDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back press on secondary tabs returns smoothly to Dashboard
    if (currentTab != AppTab.DASHBOARD) {
        BackHandler { viewModel.selectTab(AppTab.DASHBOARD) }
    }

    MarketErpTheme(
        darkTheme = settings.isDarkTheme,
        isArabic = isArabic
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides strings.layoutDirection,
            LocalAppStrings provides strings
        ) {
            if (showBrandingDialog) {
                StoreBrandingDialog(
                    settings = settings,
                    onSave = { viewModel.saveSettings(it) },
                    onToggleLanguage = { viewModel.toggleLanguage() },
                    onDismiss = { showBrandingDialog = false }
                )
            }

            if (latestReceipt != null) {
                ReceiptDialog(
                    orderWithItems = latestReceipt!!,
                    settings = settings,
                    onDismiss = { viewModel.showReceipt(null) }
                )
            }

            val navItems = listOf(
                NavItemMeta(AppTab.DASHBOARD, strings.navDashboard, Icons.Default.Dashboard, "nav_dashboard"),
                NavItemMeta(AppTab.POS, strings.navPos, Icons.Default.PointOfSale, "nav_pos"),
                NavItemMeta(AppTab.INVENTORY, strings.navInventory, Icons.Default.Inventory2, "nav_inventory"),
                NavItemMeta(AppTab.DELIVERY, strings.navDelivery, Icons.Default.LocalShipping, "nav_delivery"),
                NavItemMeta(AppTab.STAFF, strings.navStaff, Icons.Default.Badge, "nav_staff"),
                NavItemMeta(AppTab.FINANCE, strings.navFinance, Icons.Default.AccountBalance, "nav_finance")
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 780.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable { showBrandingDialog = true }
                                        .testTag("store_branding_button")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Storefront,
                                                contentDescription = strings.editStoreBranding,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (isArabic) settings.storeNameAr else settings.storeNameEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isArabic) settings.branchNameAr else settings.branchNameEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        if (settings.webSyncUrl.isNotBlank()) {
                                            viewModel.syncNow(strings)
                                        } else {
                                            viewModel.openWebSyncCenter()
                                        }
                                    },
                                    modifier = Modifier.testTag("topbar_sync_button")
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        BadgedBox(
                                            badge = {
                                                if (pendingSyncCount > 0) {
                                                    Badge { Text(pendingSyncCount.toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    !isOnline -> Icons.Default.CloudOff
                                                    settings.webSyncUrl.isNotBlank() && pendingSyncCount == 0 -> Icons.Default.CloudDone
                                                    else -> Icons.Default.Sync
                                                },
                                                contentDescription = strings.syncNowLabel
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.toggleDarkTheme() },
                                    modifier = Modifier.testTag("theme_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (settings.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = strings.darkMode
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { viewModel.toggleLanguage() },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .testTag("language_toggle_button")
                                ) {
                                    Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.languageToggleLabel, fontWeight = FontWeight.Bold)
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar {
                                navItems.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentTab == item.tab,
                                        onClick = { viewModel.selectTab(item.tab) },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag(item.tag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                navItems.forEach { item ->
                                    NavigationRailItem(
                                        selected = currentTab == item.tab,
                                        onClick = { viewModel.selectTab(item.tab) },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label, maxLines = 1) },
                                        modifier = Modifier.testTag(item.tag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (currentTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    settings = settings,
                                    kpis = kpis,
                                    customers = customers,
                                    onNavigateTab = { viewModel.selectTab(it) },
                                    onCollectCustomerCredit = { custId, amt ->
                                        viewModel.settleCustomerCredit(custId, amt)
                                    }
                                )
                                AppTab.POS -> PosScreen(
                                    settings = settings,
                                    departments = departments,
                                    products = products,
                                    customers = customers,
                                    employees = employees,
                                    orders = orders,
                                    posState = posState,
                                    onSetOrderType = { viewModel.setPosOrderType(it) },
                                    onSetPaymentMethod = { viewModel.setPosPaymentMethod(it) },
                                    onSetDiscount = { viewModel.setPosDiscount(it) },
                                    onSetDeliveryFee = { viewModel.setPosDeliveryFee(it) },
                                    onSelectCustomer = { viewModel.selectCustomerForPos(it) },
                                    onUpdateCustomerFields = { n, p, a -> viewModel.updateCustomerFields(n, p, a) },
                                    onSelectCourier = { viewModel.selectCourierForPos(it) },
                                    onAddToCart = { p, q -> viewModel.addProductToCart(p, q) },
                                    onAddByBarcode = { code -> viewModel.addProductByBarcode(code, strings.barcodeNotFound) },
                                    onUpdateCartQty = { id, q -> viewModel.updateCartItemQty(id, q) },
                                    onToggleWholesale = { id -> viewModel.toggleCartItemWholesale(id) },
                                    onClearCart = { viewModel.clearCart() },
                                    onCompleteOrder = { viewModel.completeOrder(strings.saleCompletedMsg) },
                                    onProcessReturn = { order, item, qty, reason ->
                                        viewModel.processReturn(order, item, qty, reason, strings.returnProcessedMsg)
                                    },
                                    onShowReceipt = { viewModel.showReceipt(it) }
                                )
                                AppTab.INVENTORY -> InventoryScreen(
                                    settings = settings,
                                    departments = departments,
                                    products = products,
                                    onSaveProduct = { viewModel.saveProduct(it) },
                                    onDeleteProduct = { viewModel.deleteProduct(it) },
                                    onSaveDepartment = { viewModel.saveDepartment(it) },
                                    onDeleteDepartment = { viewModel.deleteDepartment(it) }
                                )
                                AppTab.DELIVERY -> DeliveryScreen(
                                    settings = settings,
                                    orders = orders,
                                    courierSummaries = courierSummaries,
                                    onUpdateDeliveryStatus = { id, st -> viewModel.updateDeliveryStatus(id, st) },
                                    onSettleCourierCustody = { id -> viewModel.settleCourierCustody(id) },
                                    onViewReceipt = { viewModel.showReceipt(it) }
                                )
                                AppTab.STAFF -> StaffScreen(
                                    settings = settings,
                                    employees = employees,
                                    presetShifts = presetShifts,
                                    onSaveEmployee = { viewModel.saveEmployee(it) },
                                    onDeleteEmployee = { viewModel.deleteEmployee(it) },
                                    onUpdateDayShift = { emp, day, shift, mod ->
                                        viewModel.updateEmployeeDayShift(emp, day, shift, mod)
                                    },
                                    onResetWeekToRegular = { viewModel.resetEmployeeWeekToRegular(it) },
                                    onApplyShiftToDays = { emp, days, shift, mod ->
                                        viewModel.applyShiftToEmployeeDays(emp, days, shift, mod)
                                    },
                                    onSwapDays = { emp, dayA, dayB ->
                                        viewModel.swapEmployeeDays(emp, dayA, dayB)
                                    },
                                    onSavePresetShift = { viewModel.savePresetShift(it) },
                                    onDeletePresetShift = { viewModel.deletePresetShift(it) },
                                    onPaySalary = { emp, title, notes ->
                                        viewModel.payEmployeeSalary(emp, title, notes, strings.salaryPaidSuccess)
                                    }
                                )
                                AppTab.FINANCE -> FinanceScreen(
                                    settings = settings,
                                    products = products,
                                    orders = orders,
                                    returns = returns,
                                    purchases = purchases,
                                    spoilageLogs = spoilageLogs,
                                    expenses = expenses,
                                    syncLogs = syncLogs,
                                    pendingSyncCount = pendingSyncCount,
                                    isOnline = isOnline,
                                    isSyncing = isSyncing,
                                    activeTab = financeSubTab,
                                    onSelectTab = { viewModel.selectFinanceSubTab(it) },
                                    onRecordPurchase = { sup, lines, notes ->
                                        viewModel.recordPurchase(sup, lines, notes, strings.purchaseRecordedMsg)
                                    },
                                    onRecordSpoilage = { prod, qty, reason ->
                                        viewModel.recordSpoilage(prod, qty, reason, strings.spoilageRecordedMsg)
                                    },
                                    onAddExpense = { cat, title, amt, notes ->
                                        viewModel.addExpense(cat, title, amt, notes)
                                    },
                                    onDeleteExpense = { viewModel.deleteExpense(it) },
                                    onExportJsonBackup = { viewModel.exportJsonBackup() },
                                    onExportCsvReport = { viewModel.exportCsvReport() },
                                    onRestoreJsonBackup = { json ->
                                        viewModel.restoreFromJson(json, strings.restoreSuccessMsg, strings.restoreErrorMsg)
                                    },
                                    onMergeJsonSync = { json ->
                                        viewModel.mergeFromJson(json, strings.syncSuccessMsg, strings.restoreErrorMsg)
                                    },
                                    onSaveSyncConfig = { url, token, storeId, autoSync ->
                                        viewModel.updateStoreSyncConfig(url, token, storeId, autoSync, strings.syncConfigSavedMsg)
                                    },
                                    onSyncNow = { viewModel.syncNow(strings) },
                                    onShowReceipt = { viewModel.showReceipt(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
