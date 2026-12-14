package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "store_settings")
data class StoreSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val storeNameEn: String = "FreshBasket Supermarket",
    val storeNameAr: String = "سوبر ماركت سلة الطازج",
    val branchNameEn: String = "Main Branch",
    val branchNameAr: String = "الفرع الرئيسي",
    val taglineEn: String = "Fresh Quality & Everyday Value",
    val taglineAr: String = "جودة طازجة وأسعار يومية مميزة",
    val currencyEn: String = "EGP",
    val currencyAr: String = "ج.م",
    val languageCode: String = "en",
    val isDarkTheme: Boolean = false,
    val defaultDeliveryFee: Double = 25.0,
    val receiptFooterEn: String = "Thank you for shopping with us!",
    val receiptFooterAr: String = "شكراً لتسوقكم معنا!"
)

@Entity(tableName = "departments")
data class DepartmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val nameEn: String,
    val nameAr: String,
    val iconKey: String = "category",
    val colorHex: Long = 0xFF0F766EL,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = DepartmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["departmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("departmentId"), Index("barcode")]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val departmentId: Long,
    val nameEn: String,
    val nameAr: String,
    val barcode: String,
    val unitType: String = "PIECE", // "PIECE" or "KG"
    val purchasePrice: Double,
    val sellingPrice: Double,
    val wholesalePrice: Double? = null,
    val stockQty: Double,
    val lowStockThreshold: Double = 5.0,
    val expiryDateMillis: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val creditBalance: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sale_orders", indices = [Index("invoiceNumber"), Index("createdAt")])
data class SaleOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val orderType: String, // "POS" or "DELIVERY"
    val paymentMethod: String, // "CASH", "CREDIT", "WALLET"
    val subtotal: Double,
    val discountAmount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val grandTotal: Double,
    val totalCost: Double,
    val returnedAmount: Double = 0.0,
    val customerId: Long? = null,
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val courierId: Long? = null,
    val courierName: String = "",
    val deliveryStatus: String = "COMPLETED", // "COMPLETED", "PREPARING", "OUT_FOR_DELIVERY", "DELIVERED_COLLECTED", "CANCELLED"
    val isCourierSettled: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sale_order_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderId"), Index("productId")]
)
data class SaleOrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val productId: Long,
    val productNameEn: String,
    val productNameAr: String,
    val barcode: String,
    val unitType: String,
    val quantity: Double,
    val returnedQuantity: Double = 0.0,
    val unitPrice: Double,
    val unitCost: Double,
    val lineTotal: Double
)

@Entity(tableName = "sale_returns", indices = [Index("orderId")])
data class SaleReturnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val invoiceNumber: String,
    val productId: Long,
    val productNameEn: String,
    val productNameAr: String,
    val returnedQty: Double,
    val refundAmount: Double,
    val restoredCost: Double,
    val reason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "purchase_invoices")
data class PurchaseInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val supplierName: String,
    val totalAmount: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "purchase_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseInvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("purchaseId")]
)
data class PurchaseItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val purchaseId: Long,
    val productId: Long,
    val productNameEn: String,
    val productNameAr: String,
    val barcode: String,
    val quantity: Double,
    val unitCost: Double,
    val lineTotal: Double
)

@Entity(tableName = "spoilage_logs")
data class SpoilageLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val productNameEn: String,
    val productNameAr: String,
    val departmentNameEn: String,
    val departmentNameAr: String,
    val quantity: Double,
    val unitCost: Double,
    val lossValue: Double,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "ELECTRICITY", "PACKAGING", "MAINTENANCE", "SALARIES", "RENT", "OTHER"
    val title: String,
    val amount: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameEn: String,
    val nameAr: String,
    val role: String = "STAFF", // "CASHIER", "COURIER", "STAFF", "MANAGER"
    val phone: String = "",
    val isCourier: Boolean = false,
    val regularShift: String, // Canonical English e.g. "8:00 PM to 7:00 AM"
    val satShift: String,
    val sunShift: String,
    val monShift: String,
    val tueShift: String,
    val wedShift: String,
    val thuShift: String,
    val friShift: String,
    val satModified: Boolean = false,
    val sunModified: Boolean = false,
    val monModified: Boolean = false,
    val tueModified: Boolean = false,
    val wedModified: Boolean = false,
    val thuModified: Boolean = false,
    val friModified: Boolean = false,
    val baseSalary: Double = 6000.0,
    val advances: Double = 0.0,
    val bonuses: Double = 0.0,
    val deductions: Double = 0.0,
    val lastPaidAt: Long? = null,
    val sortOrder: Int = 0
)
