package com.example.data.local

import androidx.room.withTransaction
import com.example.data.local.dao.PurchaseInvoiceWithItems
import com.example.data.local.dao.SaleOrderWithItems
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DepartmentEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.PurchaseInvoiceEntity
import com.example.data.local.entity.PurchaseItemEntity
import com.example.data.local.entity.SaleOrderEntity
import com.example.data.local.entity.SaleOrderItemEntity
import com.example.data.local.entity.SaleReturnEntity
import com.example.data.local.entity.SpoilageLogEntity
import com.example.data.local.entity.StoreSettingsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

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

    suspend fun ensureSeededIfEmpty() {
        db.withTransaction {
            if (settingsDao.getSettingsOnce() == null) {
                settingsDao.upsert(SeedData.defaultSettings())
            }
            if (departmentDao.getAllOnce().isEmpty()) {
                val depts = SeedData.defaultDepartments()
                val insertedIds = departmentDao.insertAll(depts)
                val idMap = depts.mapIndexed { idx, dept -> dept.code to insertedIds[idx] }.toMap()
                val seedProducts = SeedData.defaultProducts(idMap)
                productDao.insertAll(seedProducts)
            }
            if (employeeDao.getAllOnce().isEmpty()) {
                employeeDao.insertAll(SeedData.defaultEmployees())
            }
            if (customerDao.getAllOnce().isEmpty()) {
                customerDao.insertAll(SeedData.defaultCustomers())
            }
            if (saleDao.getAllOrdersOnce().isEmpty()) {
                val allProducts = productDao.getAllOnce()
                val allEmployees = employeeDao.getAllOnce()
                val allCustomers = customerDao.getAllOnce()
                SeedData.sampleOrders(allProducts, allEmployees, allCustomers).forEach { (order, items) ->
                    val id = saleDao.insertOrder(order)
                    saleDao.insertItems(items.map { it.copy(orderId = id) })
                }
                if (expenseDao.getAllOnce().isEmpty()) {
                    expenseDao.insertAll(SeedData.sampleExpenses())
                }
                if (spoilageDao.getAllOnce().isEmpty()) {
                    spoilageDao.insertAll(SeedData.sampleSpoilage(allProducts))
                }
                if (purchaseDao.getAllInvoicesOnce().isEmpty()) {
                    SeedData.samplePurchase(allProducts)?.let { (inv, items) ->
                        val pId = purchaseDao.insertInvoice(inv)
                        purchaseDao.insertItems(items.map { it.copy(purchaseId = pId) })
                    }
                }
            }
        }
    }

    suspend fun saveSettings(settings: StoreSettingsEntity) {
        settingsDao.upsert(settings)
    }

    suspend fun toggleLanguage() {
        val current = settingsDao.getSettingsOnce() ?: SeedData.defaultSettings()
        val nextLang = if (current.languageCode == "ar") "en" else "ar"
        settingsDao.upsert(current.copy(languageCode = nextLang))
    }

    suspend fun toggleDarkTheme() {
        val current = settingsDao.getSettingsOnce() ?: SeedData.defaultSettings()
        settingsDao.upsert(current.copy(isDarkTheme = !current.isDarkTheme))
    }

    suspend fun saveDepartment(department: DepartmentEntity) {
        if (department.id == 0L) departmentDao.insert(department) else departmentDao.update(department)
    }

    suspend fun deleteDepartment(department: DepartmentEntity) {
        departmentDao.delete(department)
    }

    suspend fun saveProduct(product: ProductEntity) {
        if (product.id == 0L) productDao.insert(product) else productDao.update(product)
    }

    suspend fun deleteProduct(product: ProductEntity) {
        productDao.delete(product)
    }

    suspend fun saveCustomer(customer: CustomerEntity): Long {
        return if (customer.id == 0L) customerDao.insert(customer) else {
            customerDao.update(customer)
            customer.id
        }
    }

    suspend fun settleCustomerCredit(customerId: Long, paymentAmount: Double) {
        if (paymentAmount <= 0.0) return
        customerDao.adjustCreditBalance(customerId, -paymentAmount)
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
                        createdAt = now
                    )
                )
            }

            if (paymentMethod == "CREDIT" && resolvedCustomerId != null) {
                customerDao.adjustCreditBalance(resolvedCustomerId, grandTotal)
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
                createdAt = now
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
            saleDao.addReturnedAmountToOrder(order.id, refundAmount)
            productDao.adjustStock(item.productId, actualQty, now)

            if (order.paymentMethod == "CREDIT" && order.customerId != null) {
                customerDao.adjustCreditBalance(order.customerId, -refundAmount)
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
                    createdAt = now
                )
            )
        }
    }

    suspend fun updateDeliveryStatus(orderId: Long, newStatus: String) {
        db.withTransaction {
            val existing = saleDao.getOrderWithItems(orderId) ?: return@withTransaction
            val oldStatus = existing.order.deliveryStatus
            if (oldStatus == newStatus) return@withTransaction

            // If cancelling a non-cancelled delivery order, restore stock
            if (newStatus == "CANCELLED" && oldStatus != "CANCELLED") {
                existing.items.forEach { item ->
                    val remainingQty = (item.quantity - item.returnedQuantity).coerceAtLeast(0.0)
                    if (remainingQty > 0) {
                        productDao.adjustStock(item.productId, remainingQty)
                    }
                }
                if (existing.order.paymentMethod == "CREDIT" && existing.order.customerId != null) {
                    customerDao.adjustCreditBalance(existing.order.customerId, -existing.order.grandTotal)
                }
            }
            saleDao.updateDeliveryStatus(orderId, newStatus)
        }
    }

    suspend fun settleCourierCustody(courierId: Long) {
        saleDao.settleCourierOrders(courierId)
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
                    createdAt = now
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
                    createdAt = now
                )
            )
        }
    }

    suspend fun addExpense(category: String, title: String, amount: Double, notes: String) {
        if (amount <= 0.0) return
        expenseDao.insert(
            ExpenseEntity(
                category = category,
                title = title.trim(),
                amount = amount,
                notes = notes.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.delete(expense)
    }

    suspend fun saveEmployee(employee: EmployeeEntity) {
        if (employee.id == 0L) employeeDao.insert(employee) else employeeDao.update(employee)
    }

    suspend fun deleteEmployee(employee: EmployeeEntity) {
        employeeDao.delete(employee)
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
                        createdAt = now
                    )
                )
            }
            employeeDao.update(
                employee.copy(
                    advances = 0.0,
                    bonuses = 0.0,
                    deductions = 0.0,
                    lastPaidAt = now
                )
            )
        }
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

        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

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
        })

        root.put("departments", JSONArray().apply {
            depts.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("code", d.code)
                    put("nameEn", d.nameEn)
                    put("nameAr", d.nameAr)
                    put("iconKey", d.iconKey)
                    put("colorHex", d.colorHex)
                    put("sortOrder", d.sortOrder)
                })
            }
        })

        root.put("products", JSONArray().apply {
            products.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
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
                })
            }
        })

        root.put("customers", JSONArray().apply {
            customers.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("address", c.address)
                    put("creditBalance", c.creditBalance)
                    put("createdAt", c.createdAt)
                })
            }
        })

        root.put("orders", JSONArray().apply {
            orders.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id)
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
                })
            }
        })

        root.put("purchases", JSONArray().apply {
            purchases.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("invoiceNumber", p.invoiceNumber)
                    put("supplierName", p.supplierName)
                    put("totalAmount", p.totalAmount)
                    put("notes", p.notes)
                    put("createdAt", p.createdAt)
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
                })
            }
        })

        root.put("expenses", JSONArray().apply {
            expenses.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("category", e.category)
                    put("title", e.title)
                    put("amount", e.amount)
                    put("notes", e.notes)
                    put("createdAt", e.createdAt)
                })
            }
        })

        root.put("employees", JSONArray().apply {
            employees.forEach { emp ->
                put(JSONObject().apply {
                    put("id", emp.id)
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
                })
            }
        })

        return root.toString(2)
    }

    suspend fun importFullBackupJson(jsonText: String) {
        val root = JSONObject(jsonText)
        db.withTransaction {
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
                        receiptFooterAr = s.optString("receiptFooterAr", "شكراً لتسوقكم معنا!")
                    )
                )
            }

            root.optJSONArray("departments")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    DepartmentEntity(
                        id = o.getLong("id"),
                        code = o.getString("code"),
                        nameEn = o.getString("nameEn"),
                        nameAr = o.getString("nameAr"),
                        iconKey = o.optString("iconKey", "category"),
                        colorHex = o.optLong("colorHex", 0xFF0F766EL),
                        sortOrder = o.optInt("sortOrder", idx)
                    )
                }
                departmentDao.insertAll(list)
            }

            root.optJSONArray("products")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    ProductEntity(
                        id = o.getLong("id"),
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
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                }
                productDao.insertAll(list)
            }

            root.optJSONArray("customers")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    CustomerEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        phone = o.optString("phone", ""),
                        address = o.optString("address", ""),
                        creditBalance = o.optDouble("creditBalance", 0.0),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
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
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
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
                        orderId = o.getLong("orderId"),
                        invoiceNumber = o.getString("invoiceNumber"),
                        productId = o.getLong("productId"),
                        productNameEn = o.getString("productNameEn"),
                        productNameAr = o.getString("productNameAr"),
                        returnedQty = o.getDouble("returnedQty"),
                        refundAmount = o.getDouble("refundAmount"),
                        restoredCost = o.getDouble("restoredCost"),
                        reason = o.optString("reason", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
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
                            invoiceNumber = o.getString("invoiceNumber"),
                            supplierName = o.getString("supplierName"),
                            totalAmount = o.getDouble("totalAmount"),
                            notes = o.optString("notes", ""),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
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
                        productId = o.getLong("productId"),
                        productNameEn = o.getString("productNameEn"),
                        productNameAr = o.getString("productNameAr"),
                        departmentNameEn = o.optString("departmentNameEn", ""),
                        departmentNameAr = o.optString("departmentNameAr", ""),
                        quantity = o.getDouble("quantity"),
                        unitCost = o.getDouble("unitCost"),
                        lossValue = o.getDouble("lossValue"),
                        reason = o.optString("reason", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                spoilageDao.insertAll(list)
            }

            root.optJSONArray("expenses")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    ExpenseEntity(
                        id = o.getLong("id"),
                        category = o.getString("category"),
                        title = o.getString("title"),
                        amount = o.getDouble("amount"),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                expenseDao.insertAll(list)
            }

            root.optJSONArray("employees")?.let { arr ->
                val list = (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    EmployeeEntity(
                        id = o.getLong("id"),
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
                        baseSalary = o.optDouble("baseSalary", 6000.0),
                        advances = o.optDouble("advances", 0.0),
                        bonuses = o.optDouble("bonuses", 0.0),
                        deductions = o.optDouble("deductions", 0.0),
                        lastPaidAt = if (o.isNull("lastPaidAt")) null else o.getLong("lastPaidAt"),
                        sortOrder = o.optInt("sortOrder", idx)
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
