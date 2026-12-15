package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CartLineDraft
import com.example.data.local.ErpRepository
import com.example.data.local.MarketErpDatabase
import com.example.data.local.PurchaseLineDraft
import com.example.data.local.SeedData
import com.example.data.local.dao.PurchaseInvoiceWithItems
import com.example.data.local.dao.SaleOrderWithItems
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DepartmentEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PresetShiftEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.SaleOrderEntity
import com.example.data.local.entity.SaleOrderItemEntity
import com.example.data.local.entity.SaleReturnEntity
import com.example.data.local.entity.SpoilageLogEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.data.local.entity.SyncLogEntity
import com.example.data.sync.ConnectivityMonitor
import com.example.data.sync.WebSyncClient
import com.example.data.sync.WebSyncResponse
import com.example.i18n.AppStrings
import com.example.i18n.FormatUtils
import com.example.i18n.ShiftFormatter
import com.example.i18n.WeekDay
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    DASHBOARD,
    POS,
    INVENTORY,
    DELIVERY,
    STAFF,
    FINANCE
}

data class CartItemUi(
    val product: ProductEntity,
    val quantity: Double,
    val useWholesale: Boolean = false
) {
    val activeUnitPrice: Double
        get() = if (useWholesale && product.wholesalePrice != null && product.wholesalePrice > 0.0) {
            product.wholesalePrice
        } else {
            product.sellingPrice
        }
    val lineTotal: Double get() = activeUnitPrice * quantity
}

data class DashboardKpis(
    val inventoryCostValue: Double = 0.0,
    val inventoryRetailValue: Double = 0.0,
    val netSales: Double = 0.0,
    val grossProfit: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val totalSpoilageLoss: Double = 0.0,
    val netProfit: Double = 0.0,
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val nearExpiryProducts: List<ProductEntity> = emptyList(),
    val presentStaffToday: Int = 0,
    val totalStaff: Int = 0,
    val activeDeliveryCount: Int = 0
)

data class CourierCustodySummary(
    val courier: EmployeeEntity,
    val deliveredCount: Int,
    val unsettledCash: Double,
    val settledCash: Double,
    val activeOutCount: Int
)

data class PosState(
    val orderType: String = "POS",
    val paymentMethod: String = "CASH",
    val cart: List<CartItemUi> = emptyList(),
    val discountAmount: Double = 0.0,
    val customDeliveryFee: Double? = null,
    val selectedCustomerId: Long? = null,
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val selectedCourierId: Long? = null,
    val notes: String = ""
)

@OptIn(FlowPreview::class)
class ErpViewModel(application: Application) : AndroidViewModel(application) {
    private val db = MarketErpDatabase.getInstance(application)
    private val repository = ErpRepository(db)
    private val webSyncClient = WebSyncClient()
    private val connectivityMonitor = ConnectivityMonitor(application)

    private val _currentTab = MutableStateFlow(AppTab.DASHBOARD)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _financeSubTab = MutableStateFlow(0)
    val financeSubTab: StateFlow<Int> = _financeSubTab.asStateFlow()

    private val _posState = MutableStateFlow(PosState())
    val posState: StateFlow<PosState> = _posState.asStateFlow()

    private val _latestReceipt = MutableStateFlow<SaleOrderWithItems?>(null)
    val latestReceipt: StateFlow<SaleOrderWithItems?> = _latestReceipt.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val isOnline: StateFlow<Boolean> = connectivityMonitor.isOnline

    val settings: StateFlow<StoreSettingsEntity> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SeedData.defaultSettings())

    val departments: StateFlow<List<DepartmentEntity>> = repository.departments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<ProductEntity>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<SaleOrderWithItems>> = repository.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val returns: StateFlow<List<SaleReturnEntity>> = repository.returns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchases: StateFlow<List<PurchaseInvoiceWithItems>> = repository.purchases
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spoilageLogs: StateFlow<List<SpoilageLogEntity>> = repository.spoilageLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repository.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val employees: StateFlow<List<EmployeeEntity>> = repository.employees
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val presetShifts: StateFlow<List<PresetShiftEntity>> = repository.presetShifts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SeedData.defaultPresetShifts())

    val syncLogs: StateFlow<List<SyncLogEntity>> = repository.syncLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSyncCount: StateFlow<Int> = repository.pendingSyncCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val dashboardKpis: StateFlow<DashboardKpis> = combine(
        products,
        orders,
        returns,
        expenses,
        spoilageLogs,
        employees
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val prods = arr[0] as List<ProductEntity>
        @Suppress("UNCHECKED_CAST")
        val orderList = arr[1] as List<SaleOrderWithItems>
        @Suppress("UNCHECKED_CAST")
        val returnList = arr[2] as List<SaleReturnEntity>
        @Suppress("UNCHECKED_CAST")
        val expenseList = arr[3] as List<ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val spoilageList = arr[4] as List<SpoilageLogEntity>
        @Suppress("UNCHECKED_CAST")
        val empList = arr[5] as List<EmployeeEntity>

        val costValue = prods.sumOf { it.purchasePrice * it.stockQty }
        val retailValue = prods.sumOf { it.sellingPrice * it.stockQty }

        val validOrders = orderList.filter { it.order.deliveryStatus != "CANCELLED" }
        val totalOrderRevenue = validOrders.sumOf { it.order.subtotal - it.order.discountAmount }
        val totalReturnedRevenue = returnList.sumOf { it.refundAmount }
        val netSales = (totalOrderRevenue - totalReturnedRevenue).coerceAtLeast(0.0)

        val totalOrderCost = validOrders.sumOf { it.order.totalCost }
        val totalRestoredCost = returnList.sumOf { it.restoredCost }
        val netCogs = (totalOrderCost - totalRestoredCost).coerceAtLeast(0.0)

        val grossProfit = netSales - netCogs
        val totalExp = expenseList.sumOf { it.amount }
        val totalSpoil = spoilageList.sumOf { it.lossValue }
        val netProfit = grossProfit - totalExp - totalSpoil

        val lowStock = prods.filter { it.stockQty <= it.lowStockThreshold }
        val nearExpiry = prods.filter { p ->
            val d = FormatUtils.daysUntil(p.expiryDateMillis)
            d != null && d <= 7
        }

        val today = WeekDay.today()
        val presentToday = empList.count { !ShiftFormatter.isOff(ShiftFormatter.getDayShift(it, today)) }
        val activeDeliveries = orderList.count {
            it.order.orderType == "DELIVERY" &&
                (it.order.deliveryStatus == "PREPARING" || it.order.deliveryStatus == "OUT_FOR_DELIVERY")
        }

        DashboardKpis(
            inventoryCostValue = costValue,
            inventoryRetailValue = retailValue,
            netSales = netSales,
            grossProfit = grossProfit,
            totalExpenses = totalExp,
            totalSpoilageLoss = totalSpoil,
            netProfit = netProfit,
            lowStockProducts = lowStock,
            nearExpiryProducts = nearExpiry,
            presentStaffToday = presentToday,
            totalStaff = empList.size,
            activeDeliveryCount = activeDeliveries
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardKpis())

    val courierSummaries: StateFlow<List<CourierCustodySummary>> = combine(employees, orders) { empList, orderList ->
        val couriers = empList.filter { it.isCourier || it.role == "COURIER" }
        couriers.map { courier ->
            val courierOrders = orderList.map { it.order }.filter { it.courierId == courier.id && it.orderType == "DELIVERY" }
            val deliveredCash = courierOrders.filter { it.deliveryStatus == "DELIVERED_COLLECTED" && it.paymentMethod == "CASH" }
            val unsettled = deliveredCash.filter { !it.isCourierSettled }.sumOf { it.grandTotal - it.returnedAmount }
            val settled = deliveredCash.filter { it.isCourierSettled }.sumOf { it.grandTotal - it.returnedAmount }
            val activeOut = courierOrders.count { it.deliveryStatus == "PREPARING" || it.deliveryStatus == "OUT_FOR_DELIVERY" }
            CourierCustodySummary(
                courier = courier,
                deliveredCount = courierOrders.count { it.deliveryStatus == "DELIVERED_COLLECTED" },
                unsettledCash = unsettled.coerceAtLeast(0.0),
                settledCash = settled.coerceAtLeast(0.0),
                activeOutCount = activeOut
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeededIfEmpty()
        }

        // Auto-sync when device is online, auto-sync is enabled, URL is configured, and pending changes exist
        viewModelScope.launch {
            combine(isOnline, pendingSyncCount, settings) { online, pending, cfg ->
                Triple(online, pending, cfg)
            }
                .debounce(1800L)
                .distinctUntilChanged()
                .collect { (online, pending, cfg) ->
                    if (online && pending > 0 && cfg.autoSyncEnabled && cfg.webSyncUrl.isNotBlank() && !_isSyncing.value) {
                        performWebSync(isAuto = true, strings = null)
                    }
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        connectivityMonitor.stop()
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun selectFinanceSubTab(subTab: Int) {
        _financeSubTab.value = subTab
    }

    fun openWebSyncCenter() {
        _financeSubTab.value = 3
        _currentTab.value = AppTab.FINANCE
    }

    fun toggleLanguage() {
        viewModelScope.launch { repository.toggleLanguage() }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch { repository.toggleDarkTheme() }
    }

    fun saveSettings(updated: StoreSettingsEntity) {
        viewModelScope.launch { repository.saveSettings(updated) }
    }

    fun updateStoreSyncConfig(
        webSyncUrl: String,
        webSyncToken: String,
        storeSyncId: String,
        autoSyncEnabled: Boolean,
        savedMsg: String
    ) {
        viewModelScope.launch {
            repository.updateStoreSyncConfig(webSyncUrl, webSyncToken, storeSyncId, autoSyncEnabled)
            _snackbarEvents.emit(savedMsg)
        }
    }

    fun syncNow(strings: AppStrings) {
        viewModelScope.launch {
            performWebSync(isAuto = false, strings = strings)
        }
    }

    private suspend fun performWebSync(isAuto: Boolean, strings: AppStrings?) {
        if (_isSyncing.value) return
        val cfg = settings.value
        val direction = if (isAuto) "AUTO_SYNC" else "MANUAL_SYNC"
        if (cfg.webSyncUrl.isBlank()) {
            if (!isAuto && strings != null) {
                _snackbarEvents.emit(strings.syncUrlMissingMsg)
            }
            return
        }
        if (!isOnline.value) {
            repository.recordSyncStatusOnly("OFFLINE_QUEUED", "Offline")
            repository.addSyncLog(
                direction = direction,
                status = "OFFLINE_QUEUED",
                recordsPushed = 0,
                recordsPulled = 0,
                message = "Device offline"
            )
            if (!isAuto && strings != null) {
                _snackbarEvents.emit(strings.syncOfflineQueuedMsg)
            }
            return
        }

        _isSyncing.value = true
        try {
            val pendingBefore = repository.countAllPendingChangesOnce()
            val payload = repository.exportFullBackupJson()
            when (val res = webSyncClient.pushAndPull(cfg.webSyncUrl, cfg.webSyncToken, payload)) {
                is WebSyncResponse.SuccessWithPayload -> {
                    val merged = repository.mergeSyncPayload(res.payloadJson, markLocalSynced = true)
                    val status = if (merged.conflictsResolved > 0) "CONFLICT_RESOLVED" else "SUCCESS"
                    repository.addSyncLog(
                        direction = direction,
                        status = status,
                        recordsPushed = pendingBefore,
                        recordsPulled = merged.recordsPulled,
                        conflictsResolved = merged.conflictsResolved,
                        message = "HTTP ${res.httpCode} (${merged.summary})"
                    )
                    if (!isAuto && strings != null) {
                        _snackbarEvents.emit("${strings.syncSuccessMsg} (${merged.summary})")
                    }
                }
                is WebSyncResponse.SuccessAck -> {
                    val summary = "↑$pendingBefore ↓0 ⚡0"
                    repository.markAllLocalPendingAsSynced("SUCCESS", 0, summary)
                    repository.addSyncLog(
                        direction = direction,
                        status = "SUCCESS",
                        recordsPushed = pendingBefore,
                        recordsPulled = 0,
                        conflictsResolved = 0,
                        message = "HTTP ${res.httpCode} ($summary)"
                    )
                    if (!isAuto && strings != null) {
                        _snackbarEvents.emit("${strings.syncSuccessMsg} ($summary)")
                    }
                }
                is WebSyncResponse.Error -> {
                    repository.recordSyncStatusOnly("ERROR", res.message)
                    repository.addSyncLog(
                        direction = direction,
                        status = "ERROR",
                        message = res.message
                    )
                    if (!isAuto) {
                        _snackbarEvents.emit(res.message)
                    }
                }
            }
        } catch (e: Exception) {
            val msg = e.message ?: "Sync failed"
            repository.recordSyncStatusOnly("ERROR", msg)
            repository.addSyncLog(direction = direction, status = "ERROR", message = msg)
            if (!isAuto) {
                _snackbarEvents.emit(msg)
            }
        } finally {
            _isSyncing.value = false
        }
    }

    // POS Actions
    fun setPosOrderType(type: String) {
        _posState.update { it.copy(orderType = type) }
    }

    fun setPosPaymentMethod(method: String) {
        _posState.update { it.copy(paymentMethod = method) }
    }

    fun setPosDiscount(discount: Double) {
        _posState.update { it.copy(discountAmount = discount.coerceAtLeast(0.0)) }
    }

    fun setPosDeliveryFee(fee: Double?) {
        _posState.update { it.copy(customDeliveryFee = fee?.coerceAtLeast(0.0)) }
    }

    fun selectCustomerForPos(customer: CustomerEntity?) {
        _posState.update {
            if (customer == null) {
                it.copy(selectedCustomerId = null)
            } else {
                it.copy(
                    selectedCustomerId = customer.id,
                    customerName = customer.name,
                    customerPhone = customer.phone,
                    deliveryAddress = customer.address
                )
            }
        }
    }

    fun updateCustomerFields(name: String, phone: String, address: String) {
        _posState.update {
            it.copy(
                customerName = name,
                customerPhone = phone,
                deliveryAddress = address
            )
        }
    }

    fun selectCourierForPos(courierId: Long?) {
        _posState.update { it.copy(selectedCourierId = courierId) }
    }

    fun addProductToCart(product: ProductEntity, qty: Double = if (product.unitType == "KG") 0.5 else 1.0) {
        if (qty <= 0.0) return
        _posState.update { state ->
            val existingIdx = state.cart.indexOfFirst { it.product.id == product.id }
            val updatedCart = if (existingIdx >= 0) {
                state.cart.toMutableList().also { list ->
                    val old = list[existingIdx]
                    list[existingIdx] = old.copy(quantity = old.quantity + qty)
                }
            } else {
                state.cart + CartItemUi(product = product, quantity = qty)
            }
            state.copy(cart = updatedCart)
        }
    }

    fun addProductByBarcode(barcode: String, notFoundMsg: String): Boolean {
        val clean = barcode.trim()
        if (clean.isEmpty()) return false
        val found = products.value.firstOrNull { it.barcode.equals(clean, ignoreCase = true) }
        return if (found != null) {
            addProductToCart(found)
            true
        } else {
            _snackbarEvents.tryEmit(notFoundMsg)
            false
        }
    }

    fun updateCartItemQty(productId: Long, newQty: Double) {
        _posState.update { state ->
            val updated = if (newQty <= 0.0) {
                state.cart.filterNot { it.product.id == productId }
            } else {
                state.cart.map { if (it.product.id == productId) it.copy(quantity = newQty) else it }
            }
            state.copy(cart = updated)
        }
    }

    fun toggleCartItemWholesale(productId: Long) {
        _posState.update { state ->
            state.copy(
                cart = state.cart.map {
                    if (it.product.id == productId) it.copy(useWholesale = !it.useWholesale) else it
                }
            )
        }
    }

    fun clearCart() {
        _posState.update {
            PosState(orderType = it.orderType)
        }
    }

    fun completeOrder(successMessage: String) {
        val state = _posState.value
        if (state.cart.isEmpty()) return
        val currentSettings = settings.value
        val fee = if (state.orderType == "DELIVERY") {
            state.customDeliveryFee ?: currentSettings.defaultDeliveryFee
        } else 0.0

        val courier = employees.value.firstOrNull { it.id == state.selectedCourierId }
        val courierName = if (courier != null) {
            if (currentSettings.languageCode == "ar") courier.nameAr else courier.nameEn
        } else ""

        viewModelScope.launch {
            val receipt = repository.completeSaleOrder(
                orderType = state.orderType,
                paymentMethod = state.paymentMethod,
                lines = state.cart.map { CartLineDraft(it.product, it.quantity, it.activeUnitPrice) },
                discountAmount = state.discountAmount,
                deliveryFee = fee,
                customerId = state.selectedCustomerId,
                customerName = state.customerName,
                customerPhone = state.customerPhone,
                deliveryAddress = state.deliveryAddress,
                courierId = state.selectedCourierId,
                courierName = courierName,
                notes = state.notes
            )
            _latestReceipt.value = receipt
            _posState.value = PosState(orderType = state.orderType)
            _snackbarEvents.emit(successMessage)
        }
    }

    fun showReceipt(order: SaleOrderWithItems?) {
        _latestReceipt.value = order
    }

    fun processReturn(
        order: SaleOrderEntity,
        item: SaleOrderItemEntity,
        qty: Double,
        reason: String,
        successMessage: String
    ) {
        viewModelScope.launch {
            repository.processItemReturn(order, item, qty, reason)
            _snackbarEvents.emit(successMessage)
        }
    }

    // Inventory & Departments
    fun saveDepartment(dept: DepartmentEntity) {
        viewModelScope.launch { repository.saveDepartment(dept) }
    }

    fun deleteDepartment(dept: DepartmentEntity) {
        viewModelScope.launch { repository.deleteDepartment(dept) }
    }

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch { repository.saveProduct(product) }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch { repository.deleteProduct(product) }
    }

    // Delivery & Customers
    fun updateDeliveryStatus(orderId: Long, newStatus: String) {
        viewModelScope.launch { repository.updateDeliveryStatus(orderId, newStatus) }
    }

    fun settleCourierCustody(courierId: Long) {
        viewModelScope.launch { repository.settleCourierCustody(courierId) }
    }

    fun settleCustomerCredit(customerId: Long, amount: Double) {
        viewModelScope.launch { repository.settleCustomerCredit(customerId, amount) }
    }

    // Purchases, Spoilage, Expenses
    fun recordPurchase(supplier: String, lines: List<PurchaseLineDraft>, notes: String, successMsg: String) {
        viewModelScope.launch {
            repository.recordPurchaseInvoice(supplier, lines, notes)
            _snackbarEvents.emit(successMsg)
        }
    }

    fun recordSpoilage(product: ProductEntity, qty: Double, reason: String, successMsg: String) {
        val dept = departments.value.firstOrNull { it.id == product.departmentId }
        viewModelScope.launch {
            repository.recordSpoilage(product, dept, qty, reason)
            _snackbarEvents.emit(successMsg)
        }
    }

    fun addExpense(category: String, title: String, amount: Double, notes: String) {
        viewModelScope.launch { repository.addExpense(category, title, amount, notes) }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch { repository.deleteExpense(expense) }
    }

    // Staff, Preset Shifts & Payroll
    fun saveEmployee(employee: EmployeeEntity) {
        viewModelScope.launch { repository.saveEmployee(employee) }
    }

    fun deleteEmployee(employee: EmployeeEntity) {
        viewModelScope.launch { repository.deleteEmployee(employee) }
    }

    fun updateEmployeeDayShift(emp: EmployeeEntity, day: WeekDay, shift: String, isModified: Boolean) {
        val updated = ShiftFormatter.withUpdatedDay(emp, day, shift, isModified)
        viewModelScope.launch { repository.saveEmployee(updated) }
    }

    fun resetEmployeeWeekToRegular(emp: EmployeeEntity) {
        viewModelScope.launch { repository.resetEmployeeWeekToRegular(emp) }
    }

    fun applyShiftToEmployeeDays(
        emp: EmployeeEntity,
        days: Set<WeekDay>,
        shift: String,
        markModified: Boolean
    ) {
        viewModelScope.launch { repository.applyShiftToEmployeeDays(emp, days, shift, markModified) }
    }

    fun swapEmployeeDays(emp: EmployeeEntity, dayA: WeekDay, dayB: WeekDay) {
        viewModelScope.launch { repository.swapEmployeeDays(emp, dayA, dayB) }
    }

    fun savePresetShift(preset: PresetShiftEntity) {
        viewModelScope.launch { repository.savePresetShift(preset) }
    }

    fun deletePresetShift(preset: PresetShiftEntity) {
        viewModelScope.launch { repository.deletePresetShift(preset) }
    }

    fun payEmployeeSalary(emp: EmployeeEntity, title: String, notes: String, successMsg: String) {
        viewModelScope.launch {
            repository.payEmployeeSalary(emp, title, notes)
            _snackbarEvents.emit(successMsg)
        }
    }

    // Backup, Merge & Export
    suspend fun exportJsonBackup(): String {
        val json = repository.exportFullBackupJson()
        repository.addSyncLog(
            direction = "JSON_EXPORT",
            status = "SUCCESS",
            message = "Unified v2 JSON exported"
        )
        return json
    }

    suspend fun exportCsvReport(): String = repository.exportInventoryAndSalesCsv()

    fun restoreFromJson(jsonText: String, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            try {
                repository.importFullBackupJson(jsonText)
                repository.addSyncLog(
                    direction = "JSON_IMPORT",
                    status = "SUCCESS",
                    message = "Full JSON replace restore"
                )
                _snackbarEvents.emit(successMsg)
            } catch (_: Exception) {
                _snackbarEvents.emit(errorMsg)
            }
        }
    }

    fun mergeFromJson(jsonText: String, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            try {
                val res = repository.mergeSyncPayload(jsonText, markLocalSynced = false)
                repository.addSyncLog(
                    direction = "JSON_MERGE",
                    status = if (res.conflictsResolved > 0) "CONFLICT_RESOLVED" else "SUCCESS",
                    recordsPulled = res.recordsPulled,
                    conflictsResolved = res.conflictsResolved,
                    message = res.summary
                )
                _snackbarEvents.emit("$successMsg (${res.summary})")
            } catch (_: Exception) {
                _snackbarEvents.emit(errorMsg)
            }
        }
    }
}
