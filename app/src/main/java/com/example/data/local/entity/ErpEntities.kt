package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

object SyncStatus {
    const val SYNCED = "SYNCED"
    const val PENDING = "PENDING"
    const val CONFLICT = "CONFLICT"
}

@Entity(tableName = "store_settings")
data class StoreSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val storeNameEn: String = "FreshBasket Supermarket",
    val storeNameAr: String = "سوبر ماركت سلة الطازج",
    val branchNameEn: String = "Main Branch",
    val branchNameAr: String = "الفرع الرئيسي",
    val taglineEn: String = "Fresh Quality & Everyday Value",
    val taglineAr: String = "جودة طازجة وأسعار يومية مميزة",
    val currencyEn: String = "AED",
    val currencyAr: String = "د.إ",
    val languageCode: String = "en",
    val isDarkTheme: Boolean = false,
    val defaultDeliveryFee: Double = 10.0,
    val receiptFooterEn: String = "Thank you for shopping with us!",
    val receiptFooterAr: String = "شكراً لتسوقكم معنا!",
    // Web ERP Sync Configuration & Metadata
    val webSyncUrl: String = "",
    val webSyncToken: String = "",
    val storeSyncId: String = "store-main-01",
    val autoSyncEnabled: Boolean = true,
    val lastSyncAt: Long? = null,
    val lastSyncStatus: String = "IDLE",
    val lastSyncConflictCount: Int = 0,
    val lastSyncSummary: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "departments", indices = [Index("syncId")])
data class DepartmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
    val code: String,
    val nameEn: String,
    val nameAr: String,
    val iconKey: String = "category",
    val colorHex: Long = 0xFF0F766EL,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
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
    indices = [Index("departmentId"), Index("barcode"), Index("syncId")]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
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
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "customers", indices = [Index("syncId")])
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String = "",
    val address: String = "",
    val creditBalance: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "sale_orders", indices = [Index("invoiceNumber"), Index("createdAt"), Index("syncId")])
data class SaleOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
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
    val deliveryStatus: String = "COMPLETED",
    val isCourierSettled: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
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

@Entity(tableName = "sale_returns", indices = [Index("orderId"), Index("syncId")])
data class SaleReturnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
    val orderId: Long,
    val invoiceNumber: String,
    val productId: Long,
    val productNameEn: String,
    val productNameAr: String,
    val returnedQty: Double,
    val refundAmount: Double,
    val restoredCost: Double,
    val reason: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "purchase_invoices", indices = [Index("syncId")])
data class PurchaseInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
    val invoiceNumber: String,
    val supplierName: String,
    val totalAmount: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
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

@Entity(tableName = "spoilage_logs", indices = [Index("syncId")])
data class SpoilageLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
    val productId: Long,
    val productNameEn: String,
    val productNameAr: String,
    val departmentNameEn: String,
    val departmentNameAr: String,
    val quantity: Double,
    val unitCost: Double,
    val lossValue: Double,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "expenses", indices = [Index("syncId")])
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
    val category: String,
    val title: String,
    val amount: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "employees", indices = [Index("syncId")])
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
    val nameEn: String,
    val nameAr: String,
    val role: String = "STAFF",
    val phone: String = "",
    val isCourier: Boolean = false,
    val regularShift: String,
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
    val baseSalary: Double = 3000.0,
    val advances: Double = 0.0,
    val bonuses: Double = 0.0,
    val deductions: Double = 0.0,
    val lastPaidAt: Long? = null,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "preset_shifts", indices = [Index("syncId"), Index("canonicalShift")])
data class PresetShiftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = UUID.randomUUID().toString(),
    val canonicalShift: String,
    val labelAr: String = "",
    val isDayOff: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val direction: String, // "MANUAL_SYNC", "AUTO_SYNC", "JSON_EXPORT", "JSON_IMPORT"
    val status: String, // "SUCCESS", "OFFLINE_QUEUED", "CONFLICT_RESOLVED", "ERROR"
    val recordsPushed: Int = 0,
    val recordsPulled: Int = 0,
    val conflictsResolved: Int = 0,
    val message: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
