package com.example.data.local

import androidx.room.withTransaction
import com.example.data.local.dao.PurchaseInvoiceWithItems
import com.example.data.local.dao.SaleOrderWithItems
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DepartmentEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PresetShiftEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.PurchaseInvoiceEntity
import com.example.data.local.entity.PurchaseItemEntity
import com.example.data.local.entity.SaleOrderEntity
import com.example.data.local.entity.SaleOrderItemEntity
import com.example.data.local.entity.SaleReturnEntity
import com.example.data.local.entity.SpoilageLogEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.data.local.entity.SyncLogEntity
import com.example.data.local.entity.SyncStatus
import com.example.i18n.ShiftFormatter
import com.example.i18n.WeekDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CartLineDraft(
    val product: ProductEntity,
    val quantity: Double,
    val unitPrice: Double
)

data class PurchaseLineDraft(
    val product: ProductEntity,
    val quantity: Double,
    val unitCost: Double
)

data class SyncMergeResult(
    val recordsPushed: Int,
    val recordsPulled: Int,
    val conflictsResolved: Int,
    val summary: String
)

class ErpRepository(private val db: MarketErpDatabase) {
    private val settingsDao = db.storeSettingsDao()
    private val departmentDao = db.departmentDao()
    private val productDao = db.productDao()
    private val customerDao = db.customerDao()
    private val saleDao = db.saleDao()
    private val purchaseDao = db.purchaseDao()
    private val spoilageDao = db.spoilageDao()
    private val expenseDao = db.expenseDao()
    private val employeeDao = db.employeeDao()
    private val presetShiftDao = db.presetShiftDao()
    private val syncLogDao = db.syncLogDao()

    val settings: Flow<StoreSettingsEntity> = settingsDao.observeSettings().map {
        it ?: SeedData.defaultSettings()
    }
    val departments: Flow<List<DepartmentEntity>> = departmentDao.observeAll()
    val products: Flow<List<ProductEntity>> = productDao.observeAll()
    val customers: Flow<List<CustomerEntity>> = customerDao.observeAll()
    val orders: Flow<List<SaleOrderWithItems>> = saleDao.observeAllOrdersWithItems()
    val returns: Flow<List<SaleReturnEntity>> = saleDao.observeAllReturns()
    val purchases: Flow<List<PurchaseInvoiceWithItems>> = purchaseDao.observeAllWithItems()
    val spoilageLogs: Flow<List<SpoilageLogEntity>> = spoilageDao.observeAll()
    val expenses: Flow<List<ExpenseEntity>> = expenseDao.observeAll()
    val employees: Flow<List<EmployeeEntity>> = employeeDao.observeAll()
    val presetShifts: Flow<List<PresetShiftEntity>> = presetShiftDao.observeAll()
    val syncLogs: Flow<List<SyncLogEntity>> = syncLogDao.observeRecent()

    val pendingSyncCount: Flow<Int> = combine(
        listOf(
            settings.map { if (it.syncStatus != SyncStatus.SYNCED) 1 else 0 },
            departments.map { list -> list.count { it.syncStatus != SyncStatus.SYNCED } },
            products.map { list -> list.count { it.syncStatus != SyncStatus.SYNCED } },
            customers.map { list -> list.count { it.syncStatus != SyncStatus.SYNCED } },
            orders.map { list -> list.count { it.order.syncStatus != SyncStatus.SYNCED } },
            returns.map { list -> list.count { it.syncStatus != SyncStatus.SYNCED } },
            purchases.map { list -> list.count { it.invoice.syncStatus != SyncStatus.SYNCED } },
            spoilageLogs.map { list -> list.count { it.syncStatus != SyncStatus.SYNCED } },
            expenses.map { list -> list.count { it.syncStatus != SyncStatus.SYNCED } },
            employees.map { list -> list.count { it.syncStatus != SyncStatus.SYNCED } },
            presetShifts.map { list -> list.count { it.syncStatus != SyncStatus.SYNCED } }
        )
    ) { counts -> counts.sum() }

    suspend fun ensureSeededIfEmpty() {
        db.withTransaction {
            if (settingsDao.getSettingsOnce() == null) {
                settingsDao.upsert(SeedData.defaultSettings().copy(syncStatus = SyncStatus.SYNCED))
            }
            if (presetShiftDao.getAllOnce().isEmpty()) {
                presetShiftDao.insertAll(SeedData.defaultPresetShifts().map { it.copy(syncStatus = SyncStatus.SYNCED) })
            }
            if (departmentDao.getAllOnce().isEmpty()) {
                val depts = SeedData.defaultDepartments().map { it.copy(syncStatus = SyncStatus.SYNCED) }
                val insertedIds = departmentDao.insertAll(depts)
                val idMap = depts.mapIndexed { idx, dept -> dept.code to insertedIds[idx] }.toMap()
                val seedProducts = SeedData.defaultProducts(idMap).map { it.copy(syncStatus = SyncStatus.SYNCED) }
                productDao.insertAll(seedProducts)
            }
            if (employeeDao.getAllOnce().isEmpty()) {
                employeeDao.insertAll(SeedData.defaultEmployees().map { it.copy(syncStatus = SyncStatus.SYNCED) })
            }
            if (customerDao.getAllOnce().isEmpty()) {
                customerDao.insertAll(SeedData.defaultCustomers().map { it.copy(syncStatus = SyncStatus.SYNCED) })
            }
            if (saleDao.getAllOrdersOnce().isEmpty()) {
                val allProducts = productDao.getAllOnce()
                val allEmployees = employeeDao.getAllOnce()
                val allCustomers = customerDao.getAllOnce()
                SeedData.sampleOrders(allProducts, allEmployees, allCustomers).forEach { (order, items) ->
                    val id = saleDao.insertOrder(order.copy(syncStatus = SyncStatus.SYNCED))
                    saleDao.insertItems(items.map { it.copy(orderId = id) })
                }
                if (expenseDao.getAllOnce().isEmpty()) {
                    expenseDao.insertAll(SeedData.sampleExpenses().map { it.copy(syncStatus = SyncStatus.SYNCED) })
                }
                if (spoilageDao.getAllOnce().isEmpty()) {
                    spoilageDao.insertAll(SeedData.sampleSpoilage(allProducts).map { it.copy(syncStatus = SyncStatus.SYNCED) })
                }
                if (purchaseDao.getAllInvoicesOnce().isEmpty()) {
                    SeedData.samplePurchase(allProducts)?.let { (inv, items) ->
                        val pId = purchaseDao.insertInvoice(inv.copy(syncStatus = SyncStatus.SYNCED))
                        purchaseDao.insertItems(items.map { it.copy(purchaseId = pId) })
                    }
                }
            }
        }
    }

    suspend fun saveSettings(settings: StoreSettingsEntity) {
        settingsDao.upsert(
            settings.copy(
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun updateStoreSyncConfig(
        webSyncUrl: String,
        webSyncToken: String,
        storeSyncId: String,
        autoSyncEnabled: Boolean
    ) {
        val current = settingsDao.getSettingsOnce() ?: SeedData.defaultSettings()
        settingsDao.upsert(
            current.copy(
                webSyncUrl = webSyncUrl.trim(),
                webSyncToken = webSyncToken.trim(),
                storeSyncId = storeSyncId.trim().ifBlank { "store-main-01" },
                autoSyncEnabled = autoSyncEnabled,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun toggleLanguage() {
        val current = settingsDao.getSettingsOnce() ?: SeedData.defaultSettings()
        val nextLang = if (current.languageCode == "ar") "en" else "ar"
        settingsDao.upsert(
            current.copy(
                languageCode = nextLang,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun toggleDarkTheme() {
        val current = settingsDao.getSettingsOnce() ?: SeedData.defaultSettings()
        settingsDao.upsert(
            current.copy(
                isDarkTheme = !current.isDarkTheme,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun saveDepartment(department: DepartmentEntity) {
        val stamped = department.copy(
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        if (stamped.id == 0L) departmentDao.insert(stamped) else departmentDao.update(stamped)
    }

    suspend fun deleteDepartment(department: DepartmentEntity) {
        departmentDao.delete(department)
    }

    suspend fun saveProduct(product: ProductEntity) {
        val stamped = product.copy(
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        if (stamped.id == 0L) productDao.insert(stamped) else productDao.update(stamped)
    }

    suspend fun deleteProduct(product: ProductEntity) {
        productDao.delete(product)
    }

    suspend fun saveCustomer(customer: CustomerEntity): Long {
        val stamped = customer.copy(
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        return if (stamped.id == 0L) customerDao.insert(stamped) else {
            customerDao.update(stamped)
            stamped.id
        }
    }

    suspend fun settleCustomerCredit(customerId: Long, paymentAmount: Double) {
        if (paymentAmount <= 0.0) return
        customerDao.adjustCreditBalance(customerId, -paymentAmount, System.currentTimeMillis())
    }

    suspend fun completeSaleOrder(
        orderType: String,
        paymentMethod: String,
        lines: List<CartLineDraft>,
        discountAmount: Double,
        deliveryFee: Double,
        customerId: Long?,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        courierId: Long?,
        courierName: String,
        notes: String
    ): SaleOrderWithItems {
        return db.withTransaction {
            val now = System.currentTimeMillis()
            val existingCount = saleDao.getAllOrdersOnce().size
            val invoiceNumber = "INV-${1001 + existingCount}"
            val subtotal = lines.sumOf { it.unitPrice * it.quantity }
            val effectiveDelivery = if (orderType == "DELIVERY") deliveryFee else 0.0
            val grandTotal = (subtotal - discountAmount + effectiveDelivery).coerceAtLeast(0.0)
            val totalCost = lines.sumOf { it.product.purchasePrice * it.quantity }

            var resolvedCustomerId = customerId
            if ((paymentMethod == "CREDIT" || orderType == "DELIVERY") && resolvedCustomerId == null && customerName.isNotBlank()) {
                resolvedCustomerId = customerDao.insert(
                    CustomerEntity(
                        name = customerName.trim(),
                        phone = customerPhone.trim(),
                        address = deliveryAddress.trim(),
                        creditBalance = 0.0,
                        createdAt = now,
                        updatedAt = now,
                        syncStatus = SyncStatus.PENDING
                    )
                )
            }

            if (paymentMethod == "CREDIT" && resolvedCustomerId != null) {
                customerDao.adjustCreditBalance(resolvedCustomerId, grandTotal, now)
            }

            val status = if (orderType == "DELIVERY") "PREPARING" else "COMPLETED"
            val orderEntity = SaleOrderEntity(
                invoiceNumber = invoiceNumber,
                orderType = orderType,
                paymentMethod = paymentMethod,
                subtotal = subtotal,
                discountAmount = discountAmount,
                deliveryFee = effectiveDelivery,
                grandTotal = grandTotal,
                totalCost = totalCost,
                customerId = resolvedCustomerId,
                customerName = customerName.trim(),
                customerPhone = customerPhone.trim(),
                deliveryAddress = deliveryAddress.trim(),
                courierId = courierId,
                courierName = courierName.trim(),
                deliveryStatus = status,
                notes = notes.trim(),
                createdAt = now,
                updatedAt = now,
                syncStatus = SyncStatus.PENDING
            )

            val orderId = saleDao.insertOrder(orderEntity)
            val itemEntities = lines.map { line ->
                SaleOrderItemEntity(
                    orderId = orderId,
                    productId = line.product.id,
                    productNameEn = line.product.nameEn,
                    productNameAr = line.product.nameAr,
                    barcode = line.product.barcode,
                    unitType = line.product.unitType,
                    quantity = line.quantity,
                    unitPrice = line.unitPrice,
                    unitCost = line.product.purchasePrice,
                    lineTotal = line.unitPrice * line.quantity
                )
            }
            saleDao.insertItems(itemEntities)

            lines.forEach { line ->
                productDao.adjustStock(line.product.id, -line.quantity, now)
            }

            SaleOrderWithItems(order = orderEntity.copy(id = orderId), items = itemEntities)
        }
    }

    suspend fun processItemReturn(
        order: SaleOrderEntity,
        item: SaleOrderItemEntity,
        returnQty: Double,
        reason: String
    ) {
        val maxReturnable = (item.quantity - item.returnedQuantity).coerceAtLeast(0.0)
        val actualQty = returnQty.coerceIn(0.0, maxReturnable)
        if (actualQty <= 0.0) return

        db.withTransaction {
            val now = System.currentTimeMillis()
            val refundAmount = actualQty * item.unitPrice
            val restoredCost = actualQty * item.unitCost

            saleDao.addReturnedQtyToItem(item.id, actualQty)
            saleDao.addReturnedAmountToOrder(order.id, refundAmount, now)
            productDao.adjustStock(item.productId, actualQty, now)

            if (order.paymentMethod == "CREDIT" && order.customerId != null) {
                customerDao.adjustCreditBalance(order.customerId, -refundAmount, now)
            }

            saleDao.insertReturn(
                SaleReturnEntity(
                    orderId = order.id,
                    invoiceNumber = order.invoiceNumber,
                    productId = item.productId,
                    productNameEn = item.productNameEn,
                    productNameAr = item.productNameAr,
                    returnedQty = actualQty,
                    refundAmount = refundAmount,
                    restoredCost = restoredCost,
                    reason = reason.trim(),
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = SyncStatus.PENDING
                )
            )
        }
    }

    suspend fun updateDeliveryStatus(orderId: Long, newStatus: String) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val existing = saleDao.getOrderWithItems(orderId) ?: return@withTransaction
            val oldStatus = existing.order.deliveryStatus
            if (oldStatus == newStatus) return@withTransaction

            if (newStatus == "CANCELLED" && oldStatus != "CANCELLED") {
                existing.items.forEach { item ->
                    val remainingQty = (item.quantity - item.returnedQuantity).coerceAtLeast(0.0)
                    if (remainingQty > 0) {
                        productDao.adjustStock(item.productId, remainingQty, now)
                    }
                }
                if (existing.order.paymentMethod == "CREDIT" && existing.order.customerId != null) {
                    customerDao.adjustCreditBalance(existing.order.customerId, -existing.order.grandTotal, now)
                }
            }
            saleDao.updateDeliveryStatus(orderId, newStatus, now)
        }
    }

    suspend fun settleCourierCustody(courierId: Long) {
        saleDao.settleCourierOrders(courierId, System.currentTimeMillis())
    }

    suspend fun recordPurchaseInvoice(
        supplierName: String,
        lines: List<PurchaseLineDraft>,
        notes: String
    ) {
        if (lines.isEmpty()) return
        db.withTransaction {
            val now = System.currentTimeMillis()
            val count = purchaseDao.getAllInvoicesOnce().size
            val invoiceNumber = "PUR-${1001 + count}"
            val totalAmount = lines.sumOf { it.quantity * it.unitCost }
            val invoiceId = purchaseDao.insertInvoice(
                PurchaseInvoiceEntity(
                    invoiceNumber = invoiceNumber,
                    supplierName = supplierName.trim(),
                    totalAmount = totalAmount,
                    notes = notes.trim(),
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = SyncStatus.PENDING
                )
            )
            val items = lines.map { line ->
                PurchaseItemEntity(
                    purchaseId = invoiceId,
                    productId = line.product.id,
                    productNameEn = line.product.nameEn,
                    productNameAr = line.product.nameAr,
                    barcode = line.product.barcode,
                    quantity = line.quantity,
                    unitCost = line.unitCost,
                    lineTotal = line.quantity * line.unitCost
                )
            }
            purchaseDao.insertItems(items)
            lines.forEach { line ->
                productDao.receiveStockWithCost(line.product.id, line.quantity, line.unitCost, now)
            }
        }
    }

    suspend fun recordSpoilage(
        product: ProductEntity,
        department: DepartmentEntity?,
        quantity: Double,
        reason: String
    ) {
        if (quantity <= 0.0) return
        db.withTransaction {
            val now = System.currentTimeMillis()
            productDao.adjustStock(product.id, -quantity, now)
            spoilageDao.insert(
                SpoilageLogEntity(
                    productId = product.id,
                    productNameEn = product.nameEn,
                    productNameAr = product.nameAr,
                    departmentNameEn = department?.nameEn ?: "",
                    departmentNameAr = department?.nameAr ?: "",
                    quantity = quantity,
                    unitCost = product.purchasePrice,
                    lossValue = quantity * product.purchasePrice,
                    reason = reason.trim(),
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = SyncStatus.PENDING
                )
            )
        }
    }

    suspend fun addExpense(category: String, title: String, amount: Double, notes: String) {
        if (amount <= 0.0) return
        val now = System.currentTimeMillis()
        expenseDao.insert(
            ExpenseEntity(
                category = category,
                title = title.trim(),
                amount = amount,
                notes = notes.trim(),
                createdAt = now,
                updatedAt = now,
                syncStatus = SyncStatus.PENDING
            )
        )
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.delete(expense)
    }

    suspend fun saveEmployee(employee: EmployeeEntity) {
        val stamped = employee.copy(
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        if (stamped.id == 0L) employeeDao.insert(stamped) else employeeDao.update(stamped)
    }

    suspend fun deleteEmployee(employee: EmployeeEntity) {
        employeeDao.delete(employee)
    }

    suspend fun resetEmployeeWeekToRegular(emp: EmployeeEntity) {
        val reg = emp.regularShift
        saveEmployee(
            emp.copy(
                satShift = reg,
                sunShift = reg,
                monShift = reg,
                tueShift = reg,
                wedShift = reg,
                thuShift = reg,
                friShift = reg,
                satModified = false,
                sunModified = false,
                monModified = false,
                tueModified = false,
                wedModified = false,
                thuModified = false,
                friModified = false
            )
        )
    }

    suspend fun applyShiftToEmployeeDays(
        emp: EmployeeEntity,
        days: Set<WeekDay>,
        shift: String,
        markModified: Boolean
    ) {
        var updated = emp
        days.forEach { day ->
            updated = ShiftFormatter.withUpdatedDay(updated, day, shift, markModified)
        }
        saveEmployee(updated)
    }

    suspend fun swapEmployeeDays(emp: EmployeeEntity, dayA: WeekDay, dayB: WeekDay) {
        if (dayA == dayB) return
        val shiftA = ShiftFormatter.getDayShift(emp, dayA)
        val modA = ShiftFormatter.isDayModified(emp, dayA)
        val shiftB = ShiftFormatter.getDayShift(emp, dayB)
        val modB = ShiftFormatter.isDayModified(emp, dayB)
        val afterA = ShiftFormatter.withUpdatedDay(emp, dayA, shiftB, modB)
        val afterB = ShiftFormatter.withUpdatedDay(afterA, dayB, shiftA, modA)
        saveEmployee(afterB)
    }

    suspend fun savePresetShift(preset: PresetShiftEntity) {
        val stamped = preset.copy(
            canonicalShift = preset.canonicalShift.trim(),
            labelAr = preset.labelAr.trim(),
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        if (stamped.id == 0L) presetShiftDao.insert(stamped) else presetShiftDao.update(stamped)
    }

    suspend fun deletePresetShift(preset: PresetShiftEntity) {
        presetShiftDao.delete(preset)
    }

    suspend fun payEmployeeSalary(employee: EmployeeEntity, expenseTitle: String, expenseNotes: String) {
        val netSalary = (employee.baseSalary + employee.bonuses - employee.advances - employee.deductions).coerceAtLeast(0.0)
        db.withTransaction {
            val now = System.currentTimeMillis()
            if (netSalary > 0.0) {
                expenseDao.insert(
                    ExpenseEntity(
                        category = "SALARIES",
                        title = expenseTitle,
                        amount = netSalary,
                        notes = expenseNotes,
                        createdAt = now,
                        updatedAt = now,
                        syncStatus = SyncStatus.PENDING
                    )
                )
            }
            employeeDao.update(
                employee.copy(
                    advances = 0.0,
                    bonuses = 0.0,
                    deductions = 0.0,
                    lastPaidAt = now,
                    updatedAt = now,
                    syncStatus = SyncStatus.PENDING
                )
            )
        }
    }

    suspend fun countAllPendingChangesOnce(): Int {
        var count = 0
        if ((settingsDao.getSettingsOnce()?.syncStatus ?: SyncStatus.SYNCED) != SyncStatus.SYNCED) count++
        count += departmentDao.getAllOnce().count { it.syncStatus != SyncStatus.SYNCED }
        count += productDao.getAllOnce().count { it.syncStatus != SyncStatus.SYNCED }
        count += customerDao.getAllOnce().count { it.syncStatus != SyncStatus.SYNCED }
        count += saleDao.getAllOrdersOnce().count { it.syncStatus != SyncStatus.SYNCED }
        count += saleDao.getAllReturnsOnce().count { it.syncStatus != SyncStatus.SYNCED }
        count += purchaseDao.getAllInvoicesOnce().count { it.syncStatus != SyncStatus.SYNCED }
        count += spoilageDao.getAllOnce().count { it.syncStatus != SyncStatus.SYNCED }
        count += expenseDao.getAllOnce().count { it.syncStatus != SyncStatus.SYNCED }
        count += employeeDao.getAllOnce().count { it.syncStatus != SyncStatus.SYNCED }
        count += presetShiftDao.getAllOnce().count { it.syncStatus != SyncStatus.SYNCED }
        return count
    }

    suspend fun markAllLocalPendingAsSynced(statusLabel: String, conflicts: Int, summary: String) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            departmentDao.markAllSynced()
            productDao.markAllSynced()
            customerDao.markAllSynced()
            saleDao.markAllOrdersSynced()
            saleDao.markAllReturnsSynced()
            purchaseDao.markAllSynced()
            spoilageDao.markAllSynced()
            expenseDao.markAllSynced()
            employeeDao.markAllSynced()
            presetShiftDao.markAllSynced()
            val cur = settingsDao.getSettingsOnce() ?: SeedData.defaultSettings()
            settingsDao.upsert(
                cur.copy(
                    lastSyncAt = now,
                    lastSyncStatus = statusLabel,
                    lastSyncConflictCount = conflicts,
                    lastSyncSummary = summary,
                    syncStatus = SyncStatus.SYNCED
                )
            )
        }
    }

    suspend fun recordSyncStatusOnly(statusLabel: String, summary: String, conflicts: Int = 0) {
        val now = System.currentTimeMillis()
        val cur = settingsDao.getSettingsOnce() ?: SeedData.defaultSettings()
        settingsDao.upsert(
            cur.copy(
                lastSyncAt = if (statusLabel == "SUCCESS" || statusLabel == "CONFLICT_RESOLVED") now else cur.lastSyncAt,
                lastSyncStatus = statusLabel,
                lastSyncConflictCount = conflicts,
                lastSyncSummary = summary
            )
        )
    }

    suspend fun addSyncLog(
        direction: String,
        status: String,
        recordsPushed: Int = 0,
        recordsPulled: Int = 0,
        conflictsResolved: Int = 0,
        message: String = ""
    ) {
        syncLogDao.insert(
            SyncLogEntity(
                direction = direction,
                status = status,
                recordsPushed = recordsPushed,
                recordsPulled = recordsPulled,
                conflictsResolved = conflictsResolved,
                message = message,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun exportFullBackupJson(): String {
        val settings = settingsDao.getSettingsOnce() ?: SeedData.defaultSettings()
        val depts = departmentDao.getAllOnce()
        val products = productDao.getAllOnce()
        val customers = customerDao.getAllOnce()
        val orders = saleDao.getAllOrdersOnce()
        val orderItems = saleDao.getAllOrderItemsOnce()
        val returns = saleDao.getAllReturnsOnce()
        val purchases = purchaseDao.getAllInvoicesOnce()
        val purchaseItems = purchaseDao.getAllItemsOnce()
        val spoilage = spoilageDao.getAllOnce()
        val expenses = expenseDao.getAllOnce()
        val employees = employeeDao.getAllOnce()
        val presets = presetShiftDao.getAllOnce()
        val now = System.currentTimeMillis()

        val root = JSONObject()
        root.put("schemaVersion", 2)
        root.put("version", 2)
        root.put("exportedAt", now)
        root.put("syncTimestamp", now)
        root.put("storeSyncId", settings.storeSyncId)

        root.put("settings", JSONObject().apply {
            put("storeNameEn", settings.storeNameEn)
            put("storeNameAr", settings.storeNameAr)
            put("branchNameEn", settings.branchNameEn)
            put("branchNameAr", settings.branchNameAr)
            put("taglineEn", settings.taglineEn)
            put("taglineAr", settings.taglineAr)
            put("currencyEn", settings.currencyEn)
            put("currencyAr", settings.currencyAr)
            put("languageCode", settings.languageCode)
            put("isDarkTheme", settings.isDarkTheme)
            put("defaultDeliveryFee", settings.defaultDeliveryFee)
            put("receiptFooterEn", settings.receiptFooterEn)
            put("receiptFooterAr", settings.receiptFooterAr)
            put("storeSyncId", settings.storeSyncId)
            put("autoSyncEnabled", settings.autoSyncEnabled)
            put("updatedAt", settings.updatedAt)
            put("syncStatus", settings.syncStatus)
        })

        root.put("departments", JSONArray().apply {
            depts.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("syncId", d.syncId)
                    put("code", d.code)
                    put("nameEn", d.nameEn)
                    put("nameAr", d.nameAr)
                    put("iconKey", d.iconKey)
                    put("colorHex", d.colorHex)
                    put("sortOrder", d.sortOrder)
                    put("updatedAt", d.updatedAt)
                    put("syncStatus", d.syncStatus)
                })
            }
        })

        root.put("products", JSONArray().apply {
            products.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("syncId", p.syncId)
                    put("departmentId", p.departmentId)
                    put("nameEn", p.nameEn)
                    put("nameAr", p.nameAr)
                    put("barcode", p.barcode)
                    put("unitType", p.unitType)
                    put("purchasePrice", p.purchasePrice)
                    put("sellingPrice", p.sellingPrice)
                    put("wholesalePrice", p.wholesalePrice ?: JSONObject.NULL)
                    put("stockQty", p.stockQty)
                    put("lowStockThreshold", p.lowStockThreshold)
                    put("expiryDateMillis", p.expiryDateMillis ?: JSONObject.NULL)
                    put("updatedAt", p.updatedAt)
                    put("syncStatus", p.syncStatus)
                })
            }
        })

        root.put("customers", JSONArray().apply {
            customers.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("syncId", c.syncId)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("address", c.address)
                    put("creditBalance", c.creditBalance)
                    put("createdAt", c.createdAt)
                    put("updatedAt", c.updatedAt)
                    put("syncStatus", c.syncStatus)
                })
            }
        })

        root.put("orders", JSONArray().apply {
            orders.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id)
                    put("syncId", o.syncId)
                    put("invoiceNumber", o.invoiceNumber)
                    put("orderType", o.orderType)
                    put("paymentMethod", o.paymentMethod)
                    put("subtotal", o.subtotal)
                    put("discountAmount", o.discountAmount)
                    put("deliveryFee", o.deliveryFee)
                    put("grandTotal", o.grandTotal)
                    put("totalCost", o.totalCost)
                    put("returnedAmount", o.returnedAmount)
                    put("customerId", o.customerId ?: JSONObject.NULL)
                    put("customerName", o.customerName)
                    put("customerPhone", o.customerPhone)
                    put("deliveryAddress", o.deliveryAddress)
                    put("courierId", o.courierId ?: JSONObject.NULL)
                    put("courierName", o.courierName)
                    put("deliveryStatus", o.deliveryStatus)
                    put("isCourierSettled", o.isCourierSettled)
                    put("notes", o.notes)
                    put("createdAt", o.createdAt)
                    put("updatedAt", o.updatedAt)
                    put("syncStatus", o.syncStatus)
                })
            }
        })

        root.put("orderItems", JSONArray().apply {
            orderItems.forEach { i ->
                put(JSONObject().apply {
                    put("id", i.id)
                    put("orderId", i.orderId)
                    put("productId", i.productId)
                    put("productNameEn", i.productNameEn)
                    put("productNameAr", i.productNameAr)
                    put("barcode", i.barcode)
                    put("unitType", i.unitType)
                    put("quantity", i.quantity)
                    put("returnedQuantity", i.returnedQuantity)
                    put("unitPrice", i.unitPrice)
                    put("unitCost", i.unitCost)
                    put("lineTotal", i.lineTotal)
                })
            }
        })

        root.put("returns", JSONArray().apply {
            returns.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("syncId", r.syncId)
                    put("orderId", r.orderId)
                    put("invoiceNumber", r.invoiceNumber)
                    put("productId", r.productId)
                    put("productNameEn", r.productNameEn)
                    put("productNameAr", r.productNameAr)
                    put("returnedQty", r.returnedQty)
                    put("refundAmount", r.refundAmount)
                    put("restoredCost", r.restoredCost)
                    put("reason", r.reason)
                    put("createdAt", r.createdAt)
                    put("updatedAt", r.updatedAt)
                    put("syncStatus", r.syncStatus)
                })
            }
        })

        root.put("purchases", JSONArray().apply {
            purchases.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("syncId", p.syncId)
                    put("invoiceNumber", p.invoiceNumber)
                    put("supplierName", p.supplierName)
                    put("totalAmount", p.totalAmount)
                    put("notes", p.notes)
                    put("createdAt", p.createdAt)
                    put("updatedAt", p.updatedAt)
                    put("syncStatus", p.syncStatus)
                })
            }
        })

        root.put("purchaseItems", JSONArray().apply {
            purchaseItems.forEach { i ->
                put(JSONObject().apply {
                    put("id", i.id)
                    put("purchaseId", i.purchaseId)
                    put("productId", i.productId)
                    put("productNameEn", i.productNameEn)
                    put("productNameAr", i.productNameAr)
                    put("barcode", i.barcode)
                    put("quantity", i.quantity)
                    put("unitCost", i.unitCost)
                    put("lineTotal", i.lineTotal)
                })
            }
        })

        root.put("spoilage", JSONArray().apply {
            spoilage.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("syncId", s.syncId)
                    put("productId", s.productId)
                    put("productNameEn", s.productNameEn)
                    put("productNameAr", s.productNameAr)
                    put("departmentNameEn", s.departmentNameEn)
                    put("departmentNameAr", s.departmentNameAr)
                    put("quantity", s.quantity)
                    put("unitCost", s.unitCost)
                    put("lossValue", s.lossValue)
                    put("reason", s.reason)
                    put("createdAt", s.createdAt)
                    put("updatedAt", s.updatedAt)
                    put("syncStatus", s.syncStatus)
                })
            }
        })

        root.put("expenses", JSONArray().apply {
            expenses.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("syncId", e.syncId)
                    put("category", e.category)
                    put("title", e.title)
                    put("amount", e.amount)
                    put("notes", e.notes)
                    put("createdAt", e.createdAt)
                    put("updatedAt", e.updatedAt)
                    put("syncStatus", e.syncStatus)
                })
            }
        })

        root.put("employees", JSONArray().apply {
            employees.forEach { emp ->
                put(JSONObject().apply {
                    put("id", emp.id)
                    put("syncId", emp.syncId)
                    put("nameEn", emp.nameEn)
                    put("nameAr", emp.nameAr)
                    put("role", emp.role)
                    put("phone", emp.phone)
                    put("isCourier", emp.isCourier)
                    put("regularShift", emp.regularShift)
                    put("satShift", emp.satShift)
                    put("sunShift", emp.sunShift)
                    put("monShift", emp.monShift)
                    put("tueShift", emp.tueShift)
                    put("wedShift", emp.wedShift)
                    put("thuShift", emp.thuShift)
                    put("friShift", emp.friShift)
                    put("satModified", emp.satModified)
                    put("sunModified", emp.sunModified)
                    put("monModified", emp.monModified)
                    put("tueModified", emp.tueModified)
                    put("wedModified", emp.wedModified)
                    put("thuModified", emp.thuModified)
                    put("friModified", emp.friModified)
                    put("baseSalary", emp.baseSalary)
                    put("advances", emp.advances)
                    put("bonuses", emp.bonuses)
                    put("deductions", emp.deductions)
                    put("lastPaidAt", emp.lastPaidAt ?: JSONObject.NULL)
                    put("sortOrder", emp.sortOrder)
                    put("updatedAt", emp.updatedAt)
                    put("syncStatus", emp.syncStatus)
                })
            }
        })

        root.put("presetShifts", JSONArray().apply {
            presets.forEach { ps ->
                put(JSONObject().apply {
                    put("id", ps.id)
                    put("syncId", ps.syncId)
                    put("canonicalShift", ps.canonicalShift)
                    put("labelAr", ps.labelAr)
                    put("isDayOff", ps.isDayOff)
                    put("sortOrder", ps.sortOrder)
                    put("updatedAt", ps.updatedAt)
                    put("syncStatus", ps.syncStatus)
                })
            }
        })

        return root.toString(2)
    }

    /**
     * Smart Last-Write-Wins merge of a unified Web Sync / JSON payload into Room.
     * Matches entities by syncId first, then natural keys (code, barcode, invoiceNumber, canonicalShift, etc.).
     */
    suspend fun mergeSyncPayload(jsonText: String, markLocalSynced: Boolean = true): SyncMergeResult {
        val root = JSONObject(jsonText)
        var pulled = 0
        var conflicts = 0
        val pushed = if (markLocalSynced) countAllPendingChangesOnce() else 0

        db.withTransaction {
            val now = System.currentTimeMillis()

            // 1. Settings (LWW)
            root.optJSONObject("settings")?.let { s ->
                val local = settingsDao.getSettingsOnce() ?: SeedData.defaultSettings()
                val remoteUpdated = s.optLong("updatedAt", 0L)
                if (remoteUpdated > local.updatedAt) {
                    if (local.syncStatus == SyncStatus.PENDING) conflicts++
                    settingsDao.upsert(
                        local.copy(
                            storeNameEn = s.optString("storeNameEn", local.storeNameEn),
                            storeNameAr = s.optString("storeNameAr", local.storeNameAr),
                            branchNameEn = s.optString("branchNameEn", local.branchNameEn),
                            branchNameAr = s.optString("branchNameAr", local.branchNameAr),
                            taglineEn = s.optString("taglineEn", local.taglineEn),
                            taglineAr = s.optString("taglineAr", local.taglineAr),
                            currencyEn = s.optString("currencyEn", local.currencyEn),
                            currencyAr = s.optString("currencyAr", local.currencyAr),
                            languageCode = s.optString("languageCode", local.languageCode),
                            isDarkTheme = s.optBoolean("isDarkTheme", local.isDarkTheme),
                            defaultDeliveryFee = s.optDouble("defaultDeliveryFee", local.defaultDeliveryFee),
                            receiptFooterEn = s.optString("receiptFooterEn", local.receiptFooterEn),
                            receiptFooterAr = s.optString("receiptFooterAr", local.receiptFooterAr),
                            storeSyncId = s.optString("storeSyncId", local.storeSyncId),
                            autoSyncEnabled = s.optBoolean("autoSyncEnabled", local.autoSyncEnabled),
                            updatedAt = remoteUpdated,
                            syncStatus = SyncStatus.SYNCED
                        )
                    )
                    pulled++
                }
            }

            // 2. Preset Shifts (LWW)
            val localPresets = presetShiftDao.getAllOnce().toMutableList()
            root.optJSONArray("presetShifts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rSyncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() }
                    val rCanonical = o.getString("canonicalShift")
                    val rUpdated = o.optLong("updatedAt", now)
                    val existing = localPresets.firstOrNull {
                        it.syncId == rSyncId || it.canonicalShift.equals(rCanonical, ignoreCase = true)
                    }
                    if (existing == null) {
                        presetShiftDao.insert(
                            PresetShiftEntity(
                                syncId = rSyncId,
                                canonicalShift = rCanonical,
                                labelAr = o.optString("labelAr", ""),
                                isDayOff = o.optBoolean("isDayOff", false),
                                sortOrder = o.optInt("sortOrder", i + 1),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        pulled++
                    } else if (rUpdated > existing.updatedAt) {
                        if (existing.syncStatus == SyncStatus.PENDING) conflicts++
                        presetShiftDao.update(
                            existing.copy(
                                syncId = rSyncId,
                                canonicalShift = rCanonical,
                                labelAr = o.optString("labelAr", existing.labelAr),
                                isDayOff = o.optBoolean("isDayOff", existing.isDayOff),
                                sortOrder = o.optInt("sortOrder", existing.sortOrder),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        pulled++
                    } else if (existing.syncStatus == SyncStatus.PENDING && existing.updatedAt > rUpdated && rUpdated > 0L) {
                        conflicts++
                    }
                }
            }

            // 3. Departments (LWW) + remote ID -> local ID map
            val deptIdMap = mutableMapOf<Long, Long>()
            val localDepts = departmentDao.getAllOnce().toMutableList()
            root.optJSONArray("departments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rId = o.optLong("id", 0L)
                    val rSyncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() }
                    val rCode = o.getString("code")
                    val rUpdated = o.optLong("updatedAt", now)
                    val existing = localDepts.firstOrNull { it.syncId == rSyncId || it.code == rCode }
                    if (existing == null) {
                        val newId = departmentDao.insert(
                            DepartmentEntity(
                                syncId = rSyncId,
                                code = rCode,
                                nameEn = o.getString("nameEn"),
                                nameAr = o.getString("nameAr"),
                                iconKey = o.optString("iconKey", "category"),
                                colorHex = o.optLong("colorHex", 0xFF0F766EL),
                                sortOrder = o.optInt("sortOrder", i),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        if (rId > 0L) deptIdMap[rId] = newId
                        pulled++
                    } else {
                        if (rId > 0L) deptIdMap[rId] = existing.id
                        if (rUpdated > existing.updatedAt) {
                            if (existing.syncStatus == SyncStatus.PENDING) conflicts++
                            departmentDao.update(
                                existing.copy(
                                    syncId = rSyncId,
                                    code = rCode,
                                    nameEn = o.getString("nameEn"),
                                    nameAr = o.getString("nameAr"),
                                    iconKey = o.optString("iconKey", existing.iconKey),
                                    colorHex = o.optLong("colorHex", existing.colorHex),
                                    sortOrder = o.optInt("sortOrder", existing.sortOrder),
                                    updatedAt = rUpdated,
                                    syncStatus = SyncStatus.SYNCED
                                )
                            )
                            pulled++
                        } else if (existing.syncStatus == SyncStatus.PENDING && existing.updatedAt > rUpdated && rUpdated > 0L) {
                            conflicts++
                        }
                    }
                }
            }
            val allLocalDepts = departmentDao.getAllOnce()
            val fallbackDeptId = allLocalDepts.firstOrNull()?.id ?: 1L

            // 4. Products (LWW) + remote ID -> local ID map
            val prodIdMap = mutableMapOf<Long, Long>()
            val localProducts = productDao.getAllOnce().toMutableList()
            root.optJSONArray("products")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rId = o.optLong("id", 0L)
                    val rSyncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() }
                    val rBarcode = o.getString("barcode")
                    val rUpdated = o.optLong("updatedAt", now)
                    val mappedDeptId = deptIdMap[o.optLong("departmentId", 0L)]
                        ?: allLocalDepts.firstOrNull { it.id == o.optLong("departmentId", 0L) }?.id
                        ?: fallbackDeptId
                    val existing = localProducts.firstOrNull { it.syncId == rSyncId || (rBarcode.isNotBlank() && it.barcode == rBarcode) }
                    if (existing == null) {
                        val newId = productDao.insert(
                            ProductEntity(
                                syncId = rSyncId,
                                departmentId = mappedDeptId,
                                nameEn = o.getString("nameEn"),
                                nameAr = o.getString("nameAr"),
                                barcode = rBarcode,
                                unitType = o.optString("unitType", "PIECE"),
                                purchasePrice = o.getDouble("purchasePrice"),
                                sellingPrice = o.getDouble("sellingPrice"),
                                wholesalePrice = if (o.isNull("wholesalePrice")) null else o.optDouble("wholesalePrice"),
                                stockQty = o.getDouble("stockQty"),
                                lowStockThreshold = o.optDouble("lowStockThreshold", 5.0),
                                expiryDateMillis = if (o.isNull("expiryDateMillis")) null else o.optLong("expiryDateMillis"),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        if (rId > 0L) prodIdMap[rId] = newId
                        pulled++
                    } else {
                        if (rId > 0L) prodIdMap[rId] = existing.id
                        if (rUpdated > existing.updatedAt) {
                            if (existing.syncStatus == SyncStatus.PENDING) conflicts++
                            productDao.update(
                                existing.copy(
                                    syncId = rSyncId,
                                    departmentId = mappedDeptId,
                                    nameEn = o.getString("nameEn"),
                                    nameAr = o.getString("nameAr"),
                                    barcode = rBarcode,
                                    unitType = o.optString("unitType", existing.unitType),
                                    purchasePrice = o.getDouble("purchasePrice"),
                                    sellingPrice = o.getDouble("sellingPrice"),
                                    wholesalePrice = if (o.isNull("wholesalePrice")) null else o.optDouble("wholesalePrice"),
                                    stockQty = o.getDouble("stockQty"),
                                    lowStockThreshold = o.optDouble("lowStockThreshold", existing.lowStockThreshold),
                                    expiryDateMillis = if (o.isNull("expiryDateMillis")) null else o.optLong("expiryDateMillis"),
                                    updatedAt = rUpdated,
                                    syncStatus = SyncStatus.SYNCED
                                )
                            )
                            pulled++
                        } else if (existing.syncStatus == SyncStatus.PENDING && existing.updatedAt > rUpdated && rUpdated > 0L) {
                            conflicts++
                        }
                    }
                }
            }

            // 5. Customers (LWW) + map
            val custIdMap = mutableMapOf<Long, Long>()
            val localCustomers = customerDao.getAllOnce().toMutableList()
            root.optJSONArray("customers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rId = o.optLong("id", 0L)
                    val rSyncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() }
                    val rName = o.getString("name")
                    val rPhone = o.optString("phone", "")
                    val rUpdated = o.optLong("updatedAt", now)
                    val existing = localCustomers.firstOrNull {
                        it.syncId == rSyncId || (rPhone.isNotBlank() && it.phone == rPhone && it.name == rName)
                    }
                    if (existing == null) {
                        val newId = customerDao.insert(
                            CustomerEntity(
                                syncId = rSyncId,
                                name = rName,
                                phone = rPhone,
                                address = o.optString("address", ""),
                                creditBalance = o.optDouble("creditBalance", 0.0),
                                createdAt = o.optLong("createdAt", now),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        if (rId > 0L) custIdMap[rId] = newId
                        pulled++
                    } else {
                        if (rId > 0L) custIdMap[rId] = existing.id
                        if (rUpdated > existing.updatedAt) {
                            if (existing.syncStatus == SyncStatus.PENDING) conflicts++
                            customerDao.update(
                                existing.copy(
                                    syncId = rSyncId,
                                    name = rName,
                                    phone = rPhone,
                                    address = o.optString("address", existing.address),
                                    creditBalance = o.optDouble("creditBalance", existing.creditBalance),
                                    updatedAt = rUpdated,
                                    syncStatus = SyncStatus.SYNCED
                                )
                            )
                            pulled++
                        } else if (existing.syncStatus == SyncStatus.PENDING && existing.updatedAt > rUpdated && rUpdated > 0L) {
                            conflicts++
                        }
                    }
                }
            }

            // 6. Employees (LWW) + map
            val empIdMap = mutableMapOf<Long, Long>()
            val localEmployees = employeeDao.getAllOnce().toMutableList()
            root.optJSONArray("employees")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rId = o.optLong("id", 0L)
                    val rSyncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() }
                    val rNameEn = o.getString("nameEn")
                    val rUpdated = o.optLong("updatedAt", now)
                    val existing = localEmployees.firstOrNull { it.syncId == rSyncId || it.nameEn.equals(rNameEn, ignoreCase = true) }
                    if (existing == null) {
                        val newId = employeeDao.insert(
                            EmployeeEntity(
                                syncId = rSyncId,
                                nameEn = rNameEn,
                                nameAr = o.getString("nameAr"),
                                role = o.optString("role", "STAFF"),
                                phone = o.optString("phone", ""),
                                isCourier = o.optBoolean("isCourier", false),
                                regularShift = o.getString("regularShift"),
                                satShift = o.getString("satShift"),
                                sunShift = o.getString("sunShift"),
                                monShift = o.getString("monShift"),
                                tueShift = o.getString("tueShift"),
                                wedShift = o.getString("wedShift"),
                                thuShift = o.getString("thuShift"),
                                friShift = o.getString("friShift"),
                                satModified = o.optBoolean("satModified", false),
                                sunModified = o.optBoolean("sunModified", false),
                                monModified = o.optBoolean("monModified", false),
                                tueModified = o.optBoolean("tueModified", false),
                                wedModified = o.optBoolean("wedModified", false),
                                thuModified = o.optBoolean("thuModified", false),
                                friModified = o.optBoolean("friModified", false),
                                baseSalary = o.optDouble("baseSalary", 3000.0),
                                advances = o.optDouble("advances", 0.0),
                                bonuses = o.optDouble("bonuses", 0.0),
                                deductions = o.optDouble("deductions", 0.0),
                                lastPaidAt = if (o.isNull("lastPaidAt")) null else o.optLong("lastPaidAt"),
                                sortOrder = o.optInt("sortOrder", i + 1),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        if (rId > 0L) empIdMap[rId] = newId
                        pulled++
                    } else {
                        if (rId > 0L) empIdMap[rId] = existing.id
                        if (rUpdated > existing.updatedAt) {
                            if (existing.syncStatus == SyncStatus.PENDING) conflicts++
                            employeeDao.update(
                                existing.copy(
                                    syncId = rSyncId,
                                    nameEn = rNameEn,
                                    nameAr = o.getString("nameAr"),
                                    role = o.optString("role", existing.role),
                                    phone = o.optString("phone", existing.phone),
                                    isCourier = o.optBoolean("isCourier", existing.isCourier),
                                    regularShift = o.getString("regularShift"),
                                    satShift = o.getString("satShift"),
                                    sunShift = o.getString("sunShift"),
                                    monShift = o.getString("monShift"),
                                    tueShift = o.getString("tueShift"),
                                    wedShift = o.getString("wedShift"),
                                    thuShift = o.getString("thuShift"),
                                    friShift = o.getString("friShift"),
                                    satModified = o.optBoolean("satModified", false),
                                    sunModified = o.optBoolean("sunModified", false),
                                    monModified = o.optBoolean("monModified", false),
                                    tueModified = o.optBoolean("tueModified", false),
                                    wedModified = o.optBoolean("wedModified", false),
                                    thuModified = o.optBoolean("thuModified", false),
                                    friModified = o.optBoolean("friModified", false),
                                    baseSalary = o.optDouble("baseSalary", existing.baseSalary),
                                    advances = o.optDouble("advances", existing.advances),
                                    bonuses = o.optDouble("bonuses", existing.bonuses),
                                    deductions = o.optDouble("deductions", existing.deductions),
                                    lastPaidAt = if (o.isNull("lastPaidAt")) null else o.optLong("lastPaidAt"),
                                    sortOrder = o.optInt("sortOrder", existing.sortOrder),
                                    updatedAt = rUpdated,
                                    syncStatus = SyncStatus.SYNCED
                                )
                            )
                            pulled++
                        } else if (existing.syncStatus == SyncStatus.PENDING && existing.updatedAt > rUpdated && rUpdated > 0L) {
                            conflicts++
                        }
                    }
                }
            }

            // 7. Sale Orders (LWW) + Items
            val orderIdMap = mutableMapOf<Long, Long>()
            val ordersUpdatedFromRemote = mutableSetOf<Long>()
            val localOrders = saleDao.getAllOrdersOnce().toMutableList()
            root.optJSONArray("orders")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rId = o.optLong("id", 0L)
                    val rSyncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() }
                    val rInv = o.getString("invoiceNumber")
                    val rUpdated = o.optLong("updatedAt", now)
                    val mappedCustId = if (o.isNull("customerId")) null else custIdMap[o.optLong("customerId")] ?: o.optLong("customerId")
                    val mappedCourierId = if (o.isNull("courierId")) null else empIdMap[o.optLong("courierId")] ?: o.optLong("courierId")
                    val existing = localOrders.firstOrNull { it.syncId == rSyncId || it.invoiceNumber == rInv }
                    if (existing == null) {
                        val newId = saleDao.insertOrder(
                            SaleOrderEntity(
                                syncId = rSyncId,
                                invoiceNumber = rInv,
                                orderType = o.getString("orderType"),
                                paymentMethod = o.getString("paymentMethod"),
                                subtotal = o.getDouble("subtotal"),
                                discountAmount = o.optDouble("discountAmount", 0.0),
                                deliveryFee = o.optDouble("deliveryFee", 0.0),
                                grandTotal = o.getDouble("grandTotal"),
                                totalCost = o.getDouble("totalCost"),
                                returnedAmount = o.optDouble("returnedAmount", 0.0),
                                customerId = mappedCustId,
                                customerName = o.optString("customerName", ""),
                                customerPhone = o.optString("customerPhone", ""),
                                deliveryAddress = o.optString("deliveryAddress", ""),
                                courierId = mappedCourierId,
                                courierName = o.optString("courierName", ""),
                                deliveryStatus = o.optString("deliveryStatus", "COMPLETED"),
                                isCourierSettled = o.optBoolean("isCourierSettled", false),
                                notes = o.optString("notes", ""),
                                createdAt = o.optLong("createdAt", now),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        if (rId > 0L) orderIdMap[rId] = newId
                        ordersUpdatedFromRemote.add(newId)
                        pulled++
                    } else {
                        if (rId > 0L) orderIdMap[rId] = existing.id
                        if (rUpdated > existing.updatedAt) {
                            if (existing.syncStatus == SyncStatus.PENDING) conflicts++
                            saleDao.updateOrder(
                                existing.copy(
                                    syncId = rSyncId,
                                    invoiceNumber = rInv,
                                    orderType = o.getString("orderType"),
                                    paymentMethod = o.getString("paymentMethod"),
                                    subtotal = o.getDouble("subtotal"),
                                    discountAmount = o.optDouble("discountAmount", 0.0),
                                    deliveryFee = o.optDouble("deliveryFee", 0.0),
                                    grandTotal = o.getDouble("grandTotal"),
                                    totalCost = o.getDouble("totalCost"),
                                    returnedAmount = o.optDouble("returnedAmount", 0.0),
                                    customerId = mappedCustId,
                                    customerName = o.optString("customerName", ""),
                                    customerPhone = o.optString("customerPhone", ""),
                                    deliveryAddress = o.optString("deliveryAddress", ""),
                                    courierId = mappedCourierId,
                                    courierName = o.optString("courierName", ""),
                                    deliveryStatus = o.optString("deliveryStatus", existing.deliveryStatus),
                                    isCourierSettled = o.optBoolean("isCourierSettled", existing.isCourierSettled),
                                    notes = o.optString("notes", ""),
                                    updatedAt = rUpdated,
                                    syncStatus = SyncStatus.SYNCED
                                )
                            )
                            ordersUpdatedFromRemote.add(existing.id)
                            pulled++
                        } else if (existing.syncStatus == SyncStatus.PENDING && existing.updatedAt > rUpdated && rUpdated > 0L) {
                            conflicts++
                        }
                    }
                }
            }

            root.optJSONArray("orderItems")?.let { arr ->
                val grouped = mutableMapOf<Long, MutableList<SaleOrderItemEntity>>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val localOrderId = orderIdMap[o.optLong("orderId", 0L)] ?: o.optLong("orderId", 0L)
                    if (localOrderId in ordersUpdatedFromRemote) {
                        val localProdId = prodIdMap[o.optLong("productId", 0L)] ?: o.optLong("productId", 0L)
                        grouped.getOrPut(localOrderId) { mutableListOf() }.add(
                            SaleOrderItemEntity(
                                orderId = localOrderId,
                                productId = localProdId,
                                productNameEn = o.getString("productNameEn"),
                                productNameAr = o.getString("productNameAr"),
                                barcode = o.optString("barcode", ""),
                                unitType = o.optString("unitType", "PIECE"),
                                quantity = o.getDouble("quantity"),
                                returnedQuantity = o.optDouble("returnedQuantity", 0.0),
                                unitPrice = o.getDouble("unitPrice"),
                                unitCost = o.getDouble("unitCost"),
                                lineTotal = o.getDouble("lineTotal")
                            )
                        )
                    }
                }
                grouped.forEach { (ordId, items) ->
                    saleDao.deleteItemsByOrderId(ordId)
                    saleDao.insertItems(items)
                }
            }

            // 8. Returns
            val localReturns = saleDao.getAllReturnsOnce()
            root.optJSONArray("returns")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rSyncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() }
                    val rUpdated = o.optLong("updatedAt", now)
                    val existing = localReturns.firstOrNull { it.syncId == rSyncId }
                    if (existing == null) {
                        val localOrderId = orderIdMap[o.optLong("orderId", 0L)] ?: o.optLong("orderId", 0L)
                        val localProdId = prodIdMap[o.optLong("productId", 0L)] ?: o.optLong("productId", 0L)
                        saleDao.insertReturn(
                            SaleReturnEntity(
                                syncId = rSyncId,
                                orderId = localOrderId,
                                invoiceNumber = o.getString("invoiceNumber"),
                                productId = localProdId,
                                productNameEn = o.getString("productNameEn"),
                                productNameAr = o.getString("productNameAr"),
                                returnedQty = o.getDouble("returnedQty"),
                                refundAmount = o.getDouble("refundAmount"),
                                restoredCost = o.getDouble("restoredCost"),
                                reason = o.optString("reason", ""),
                                createdAt = o.optLong("createdAt", now),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        pulled++
                    }
                }
            }

            // 9. Purchases + Items
            val purchIdMap = mutableMapOf<Long, Long>()
            val purchasesUpdatedFromRemote = mutableSetOf<Long>()
            val localPurchases = purchaseDao.getAllInvoicesOnce()
            root.optJSONArray("purchases")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rId = o.optLong("id", 0L)
                    val rSyncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() }
                    val rInv = o.getString("invoiceNumber")
                    val rUpdated = o.optLong("updatedAt", now)
                    val existing = localPurchases.firstOrNull { it.syncId == rSyncId || it.invoiceNumber == rInv }
                    if (existing == null) {
                        val newId = purchaseDao.insertInvoice(
                            PurchaseInvoiceEntity(
                                syncId = rSyncId,
                                invoiceNumber = rInv,
                                supplierName = o.getString("supplierName"),
                                totalAmount = o.getDouble("totalAmount"),
                                notes = o.optString("notes", ""),
                                createdAt = o.optLong("createdAt", now),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        if (rId > 0L) purchIdMap[rId] = newId
                        purchasesUpdatedFromRemote.add(newId)
                        pulled++
                    } else {
                        if (rId > 0L) purchIdMap[rId] = existing.id
                    }
                }
            }
            root.optJSONArray("purchaseItems")?.let { arr ->
                val grouped = mutableMapOf<Long, MutableList<PurchaseItemEntity>>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val localPurchId = purchIdMap[o.optLong("purchaseId", 0L)] ?: o.optLong("purchaseId", 0L)
                    if (localPurchId in purchasesUpdatedFromRemote) {
                        val localProdId = prodIdMap[o.optLong("productId", 0L)] ?: o.optLong("productId", 0L)
                        grouped.getOrPut(localPurchId) { mutableListOf() }.add(
                            PurchaseItemEntity(
                                purchaseId = localPurchId,
                                productId = localProdId,
                                productNameEn = o.getString("productNameEn"),
                                productNameAr = o.getString("productNameAr"),
                                barcode = o.optString("barcode", ""),
                                quantity = o.getDouble("quantity"),
                                unitCost = o.getDouble("unitCost"),
                                lineTotal = o.getDouble("lineTotal")
                            )
                        )
                    }
                }
                grouped.forEach { (pId, items) ->
                    purchaseDao.deleteItemsByPurchaseId(pId)
                    purchaseDao.insertItems(items)
                }
            }

            // 10. Spoilage
            val localSpoilage = spoilageDao.getAllOnce()
            root.optJSONArray("spoilage")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rSyncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() }
                    val rUpdated = o.optLong("updatedAt", now)
                    val existing = localSpoilage.firstOrNull { it.syncId == rSyncId }
                    if (existing == null) {
                        val localProdId = prodIdMap[o.optLong("productId", 0L)] ?: o.optLong("productId", 0L)
                        spoilageDao.insert(
                            SpoilageLogEntity(
                                syncId = rSyncId,
                                productId = localProdId,
                                productNameEn = o.getString("productNameEn"),
                                productNameAr = o.getString("productNameAr"),
                                departmentNameEn = o.optString("departmentNameEn", ""),
                                departmentNameAr = o.optString("departmentNameAr", ""),
                                quantity = o.getDouble("quantity"),
                                unitCost = o.getDouble("unitCost"),
                                lossValue = o.getDouble("lossValue"),
                                reason = o.optString("reason", ""),
                                createdAt = o.optLong("createdAt", now),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        pulled++
                    }
                }
            }

            // 11. Expenses
            val localExpenses = expenseDao.getAllOnce()
            root.optJSONArray("expenses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rSyncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() }
                    val rUpdated = o.optLong("updatedAt", now)
                    val existing = localExpenses.firstOrNull { it.syncId == rSyncId }
                    if (existing == null) {
                        expenseDao.insert(
                            ExpenseEntity(
                                syncId = rSyncId,
                                category = o.getString("category"),
                                title = o.getString("title"),
                                amount = o.getDouble("amount"),
                                notes = o.optString("notes", ""),
                                createdAt = o.optLong("createdAt", now),
                                updatedAt = rUpdated,
                                syncStatus = SyncStatus.SYNCED
                            )
                        )
                        pulled++
                    }
                }
            }
        }

        val summary = "↑$pushed ↓$pulled ⚡$conflicts"
        if (markLocalSynced) {
            val status = if (conflicts > 0) "CONFLICT_RESOLVED" else "SUCCESS"
            markAllLocalPendingAsSynced(status, conflicts, summary)
        }
        return SyncMergeResult(
            recordsPushed = pushed,
            recordsPulled = pulled,
            conflictsResolved = conflicts,
            summary = summary
        )
    }

    suspend fun importFullBackupJson(jsonText: String) {
        val root = JSONObject(jsonText)
        db.withTransaction {
            val now = System.currentTimeMillis()
            saleDao.deleteAllReturns()
            saleDao.deleteAllOrderItems()
            saleDao.deleteAllOrders()
            purchaseDao.deleteAllItems()
            purchaseDao.deleteAllInvoices()
            spoilageDao.deleteAll()
            expenseDao.deleteAll()
            productDao.deleteAll()
            departmentDao.deleteAll()
            customerDao.deleteAll()
            employeeDao.deleteAll()
            presetShiftDao.deleteAll()

            val existingSettings = settingsDao.getSettingsOnce()
            root.optJSONObject("settings")?.let { s ->
                settingsDao.upsert(
                    StoreSettingsEntity(
                        id = 1,
                        storeNameEn = s.optString("storeNameEn", "FreshBasket Supermarket"),
                        storeNameAr = s.optString("storeNameAr", "سوبر ماركت سلة الطازج"),
                        branchNameEn = s.optString("branchNameEn", "Main Branch"),
                        branchNameAr = s.optString("branchNameAr", "الفرع الرئيسي"),
                        taglineEn = s.optString("taglineEn", "Fresh Quality & Everyday Value"),
                        taglineAr = s.optString("taglineAr", "جودة طازجة وأسعار يومية مميزة"),
                        currencyEn = s.optString("currencyEn", "AED"),
                        currencyAr = s.optString("currencyAr", "د.إ"),
                        languageCode = s.optString("languageCode", "en"),
                        isDarkTheme = s.optBoolean("isDarkTheme", false),
                        defaultDeliveryFee = s.optDouble("defaultDeliveryFee", 10.0),
                        receiptFooterEn = s.optString("receiptFooterEn", "Thank you for shopping with us!"),
                        receiptFooterAr = s.optString("receiptFooterAr", "شكراً لتسوقكم معنا!"),
                        webSyncUrl = existingSettings?.webSyncUrl ?: "",
                        webSyncToken = existingSettings?.webSyncToken ?: "",
                        storeSyncId = s.optString("storeSyncId", existingSettings?.storeSyncId ?: "store-main-01"),
                        autoSyncEnabled = s.optBoolean("autoSyncEnabled", existingSettings?.autoSyncEnabled ?: true),
                        lastSyncAt = now,
                        lastSyncStatus = "SUCCESS",
                        updatedAt = s.optLong("updatedAt", now),
                        syncStatus = SyncStatus.SYNCED
                    )
                )
            }

            val presetArr = root.optJSONArray("presetShifts")
            if (presetArr != null && presetArr.length() > 0) {
                val list = (0 until presetArr.length()).map { idx ->
                    val o = presetArr.getJSONObject(idx)
                    PresetShiftEntity(
                        id = o.optLong("id", 0L),
                        syncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() },
                        canonicalShift = o.getString("canonicalShift"),
                        labelAr = o.optString("labelAr", ""),
                        isDayOff = o.optBoolean("isDayOff", false),
                        sortOrder = o.optInt("sortOrder", idx + 1),
                        updatedAt = o.optLong("updatedAt", now),
                        syncStatus = SyncStatus.SYNCED
                    )
                }
                presetShiftDao.insertAll(list)
            } else {
                presetShiftDao.insertAll(SeedData.defaultPresetShifts().map { it.copy(syncStatus = SyncStatus.SYNCED) })
            }

            root.optJSONArray("departments")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    DepartmentEntity(
                        id = o.getLong("id"),
                        syncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() },
                        code = o.getString("code"),
                        nameEn = o.getString("nameEn"),
                        nameAr = o.getString("nameAr"),
                        iconKey = o.optString("iconKey", "category"),
                        colorHex = o.optLong("colorHex", 0xFF0F766EL),
                        sortOrder = o.optInt("sortOrder", idx),
                        updatedAt = o.optLong("updatedAt", now),
                        syncStatus = SyncStatus.SYNCED
                    )
                }
                departmentDao.insertAll(list)
            }

            root.optJSONArray("products")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    ProductEntity(
                        id = o.getLong("id"),
                        syncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() },
                        departmentId = o.getLong("departmentId"),
                        nameEn = o.getString("nameEn"),
                        nameAr = o.getString("nameAr"),
                        barcode = o.getString("barcode"),
                        unitType = o.optString("unitType", "PIECE"),
                        purchasePrice = o.getDouble("purchasePrice"),
                        sellingPrice = o.getDouble("sellingPrice"),
                        wholesalePrice = if (o.isNull("wholesalePrice")) null else o.getDouble("wholesalePrice"),
                        stockQty = o.getDouble("stockQty"),
                        lowStockThreshold = o.optDouble("lowStockThreshold", 5.0),
                        expiryDateMillis = if (o.isNull("expiryDateMillis")) null else o.getLong("expiryDateMillis"),
                        updatedAt = o.optLong("updatedAt", now),
                        syncStatus = SyncStatus.SYNCED
                    )
                }
                productDao.insertAll(list)
            }

            root.optJSONArray("customers")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    CustomerEntity(
                        id = o.getLong("id"),
                        syncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() },
                        name = o.getString("name"),
                        phone = o.optString("phone", ""),
                        address = o.optString("address", ""),
                        creditBalance = o.optDouble("creditBalance", 0.0),
                        createdAt = o.optLong("createdAt", now),
                        updatedAt = o.optLong("updatedAt", now),
                        syncStatus = SyncStatus.SYNCED
                    )
                }
                customerDao.insertAll(list)
            }

            root.optJSONArray("orders")?.let { arr ->
                for (idx in 0 until arr.length()) {
                    val o = arr.getJSONObject(idx)
                    saleDao.insertOrder(
                        SaleOrderEntity(
                            id = o.getLong("id"),
                            syncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() },
                            invoiceNumber = o.getString("invoiceNumber"),
                            orderType = o.getString("orderType"),
                            paymentMethod = o.getString("paymentMethod"),
                            subtotal = o.getDouble("subtotal"),
                            discountAmount = o.optDouble("discountAmount", 0.0),
                            deliveryFee = o.optDouble("deliveryFee", 0.0),
                            grandTotal = o.getDouble("grandTotal"),
                            totalCost = o.getDouble("totalCost"),
                            returnedAmount = o.optDouble("returnedAmount", 0.0),
                            customerId = if (o.isNull("customerId")) null else o.getLong("customerId"),
                            customerName = o.optString("customerName", ""),
                            customerPhone = o.optString("customerPhone", ""),
                            deliveryAddress = o.optString("deliveryAddress", ""),
                            courierId = if (o.isNull("courierId")) null else o.getLong("courierId"),
                            courierName = o.optString("courierName", ""),
                            deliveryStatus = o.optString("deliveryStatus", "COMPLETED"),
                            isCourierSettled = o.optBoolean("isCourierSettled", false),
                            notes = o.optString("notes", ""),
                            createdAt = o.optLong("createdAt", now),
                            updatedAt = o.optLong("updatedAt", now),
                            syncStatus = SyncStatus.SYNCED
                        )
                    )
                }
            }

            root.optJSONArray("orderItems")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    SaleOrderItemEntity(
                        id = o.getLong("id"),
                        orderId = o.getLong("orderId"),
                        productId = o.getLong("productId"),
                        productNameEn = o.getString("productNameEn"),
                        productNameAr = o.getString("productNameAr"),
                        barcode = o.optString("barcode", ""),
                        unitType = o.optString("unitType", "PIECE"),
                        quantity = o.getDouble("quantity"),
                        returnedQuantity = o.optDouble("returnedQuantity", 0.0),
                        unitPrice = o.getDouble("unitPrice"),
                        unitCost = o.getDouble("unitCost"),
                        lineTotal = o.getDouble("lineTotal")
                    )
                }
                saleDao.insertItems(list)
            }

            root.optJSONArray("returns")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    SaleReturnEntity(
                        id = o.getLong("id"),
                        syncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() },
                        orderId = o.getLong("orderId"),
                        invoiceNumber = o.getString("invoiceNumber"),
                        productId = o.getLong("productId"),
                        productNameEn = o.getString("productNameEn"),
                        productNameAr = o.getString("productNameAr"),
                        returnedQty = o.getDouble("returnedQty"),
                        refundAmount = o.getDouble("refundAmount"),
                        restoredCost = o.getDouble("restoredCost"),
                        reason = o.optString("reason", ""),
                        createdAt = o.optLong("createdAt", now),
                        updatedAt = o.optLong("updatedAt", now),
                        syncStatus = SyncStatus.SYNCED
                    )
                }
                saleDao.insertReturns(list)
            }

            root.optJSONArray("purchases")?.let { arr ->
                for (idx in 0 until arr.length()) {
                    val o = arr.getJSONObject(idx)
                    purchaseDao.insertInvoice(
                        PurchaseInvoiceEntity(
                            id = o.getLong("id"),
                            syncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() },
                            invoiceNumber = o.getString("invoiceNumber"),
                            supplierName = o.getString("supplierName"),
                            totalAmount = o.getDouble("totalAmount"),
                            notes = o.optString("notes", ""),
                            createdAt = o.optLong("createdAt", now),
                            updatedAt = o.optLong("updatedAt", now),
                            syncStatus = SyncStatus.SYNCED
                        )
                    )
                }
            }

            root.optJSONArray("purchaseItems")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    PurchaseItemEntity(
                        id = o.getLong("id"),
                        purchaseId = o.getLong("purchaseId"),
                        productId = o.getLong("productId"),
                        productNameEn = o.getString("productNameEn"),
                        productNameAr = o.getString("productNameAr"),
                        barcode = o.optString("barcode", ""),
                        quantity = o.getDouble("quantity"),
                        unitCost = o.getDouble("unitCost"),
                        lineTotal = o.getDouble("lineTotal")
                    )
                }
                purchaseDao.insertItems(list)
            }

            root.optJSONArray("spoilage")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    SpoilageLogEntity(
                        id = o.getLong("id"),
                        syncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() },
                        productId = o.getLong("productId"),
                        productNameEn = o.getString("productNameEn"),
                        productNameAr = o.getString("productNameAr"),
                        departmentNameEn = o.optString("departmentNameEn", ""),
                        departmentNameAr = o.optString("departmentNameAr", ""),
                        quantity = o.getDouble("quantity"),
                        unitCost = o.getDouble("unitCost"),
                        lossValue = o.getDouble("lossValue"),
                        reason = o.optString("reason", ""),
                        createdAt = o.optLong("createdAt", now),
                        updatedAt = o.optLong("updatedAt", now),
                        syncStatus = SyncStatus.SYNCED
                    )
                }
                spoilageDao.insertAll(list)
            }

            root.optJSONArray("expenses")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    ExpenseEntity(
                        id = o.getLong("id"),
                        syncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() },
                        category = o.getString("category"),
                        title = o.getString("title"),
                        amount = o.getDouble("amount"),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", now),
                        updatedAt = o.optLong("updatedAt", now),
                        syncStatus = SyncStatus.SYNCED
                    )
                }
                expenseDao.insertAll(list)
            }

            root.optJSONArray("employees")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    EmployeeEntity(
                        id = o.getLong("id"),
                        syncId = o.optString("syncId", "").ifBlank { UUID.randomUUID().toString() },
                        nameEn = o.getString("nameEn"),
                        nameAr = o.getString("nameAr"),
                        role = o.optString("role", "STAFF"),
                        phone = o.optString("phone", ""),
                        isCourier = o.optBoolean("isCourier", false),
                        regularShift = o.getString("regularShift"),
                        satShift = o.getString("satShift"),
                        sunShift = o.getString("sunShift"),
                        monShift = o.getString("monShift"),
                        tueShift = o.getString("tueShift"),
                        wedShift = o.getString("wedShift"),
                        thuShift = o.getString("thuShift"),
                        friShift = o.getString("friShift"),
                        satModified = o.optBoolean("satModified", false),
                        sunModified = o.optBoolean("sunModified", false),
                        monModified = o.optBoolean("monModified", false),
                        tueModified = o.optBoolean("tueModified", false),
                        wedModified = o.optBoolean("wedModified", false),
                        thuModified = o.optBoolean("thuModified", false),
                        friModified = o.optBoolean("friModified", false),
                        baseSalary = o.optDouble("baseSalary", 3000.0),
                        advances = o.optDouble("advances", 0.0),
                        bonuses = o.optDouble("bonuses", 0.0),
                        deductions = o.optDouble("deductions", 0.0),
                        lastPaidAt = if (o.isNull("lastPaidAt")) null else o.getLong("lastPaidAt"),
                        sortOrder = o.optInt("sortOrder", idx),
                        updatedAt = o.optLong("updatedAt", now),
                        syncStatus = SyncStatus.SYNCED
                    )
                }
                employeeDao.insertAll(list)
            }
        }
    }

    suspend fun exportInventoryAndSalesCsv(): String {
        val products = productDao.getAllOnce()
        val depts = departmentDao.getAllOnce().associateBy { it.id }
        val orders = saleDao.getAllOrdersOnce()
        val sb = StringBuilder()
        sb.appendLine("=== PRODUCTS INVENTORY ===")
        sb.appendLine("ID,Barcode,Name_EN,Name_AR,Department_EN,Department_AR,Unit,Cost,Price,Stock,LowThreshold")
        products.forEach { p ->
            val d = depts[p.departmentId]
            sb.appendLine("${p.id},\"${p.barcode}\",\"${p.nameEn}\",\"${p.nameAr}\",\"${d?.nameEn ?: ""}\",\"${d?.nameAr ?: ""}\",${p.unitType},${p.purchasePrice},${p.sellingPrice},${p.stockQty},${p.lowStockThreshold}")
        }
        sb.appendLine()
        sb.appendLine("=== SALES & DELIVERY ORDERS ===")
        sb.appendLine("Invoice,Type,Payment,Subtotal,Discount,DeliveryFee,GrandTotal,Returned,Status,Customer,Courier")
        orders.forEach { o ->
            sb.appendLine("\"${o.invoiceNumber}\",${o.orderType},${o.paymentMethod},${o.subtotal},${o.discountAmount},${o.deliveryFee},${o.grandTotal},${o.returnedAmount},${o.deliveryStatus},\"${o.customerName}\",\"${o.courierName}\"")
        }
        return sb.toString()
    }
}
