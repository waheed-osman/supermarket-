package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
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

data class SaleOrderWithItems(
    @Embedded val order: SaleOrderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val items: List<SaleOrderItemEntity>
)

data class PurchaseInvoiceWithItems(
    @Embedded val invoice: PurchaseInvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "purchaseId"
    )
    val items: List<PurchaseItemEntity>
)

@Dao
interface StoreSettingsDao {
    @Query("SELECT * FROM store_settings WHERE id = 1")
    fun observeSettings(): Flow<StoreSettingsEntity?>

    @Query("SELECT * FROM store_settings WHERE id = 1")
    suspend fun getSettingsOnce(): StoreSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: StoreSettingsEntity)
}

@Dao
interface DepartmentDao {
    @Query("SELECT * FROM departments ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<DepartmentEntity>>

    @Query("SELECT * FROM departments ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllOnce(): List<DepartmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(department: DepartmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(departments: List<DepartmentEntity>): List<Long>

    @Update
    suspend fun update(department: DepartmentEntity)

    @Delete
    suspend fun delete(department: DepartmentEntity)

    @Query("DELETE FROM departments")
    suspend fun deleteAll()
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY nameEn ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllOnce(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getByBarcode(barcode: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query("UPDATE products SET stockQty = MAX(0.0, stockQty + :delta), updatedAt = :now WHERE id = :productId")
    suspend fun adjustStock(productId: Long, delta: Double, now: Long = System.currentTimeMillis())

    @Query("UPDATE products SET stockQty = stockQty + :delta, purchasePrice = :newCost, updatedAt = :now WHERE id = :productId")
    suspend fun receiveStockWithCost(productId: Long, delta: Double, newCost: Double, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY name ASC")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY id ASC")
    suspend fun getAllOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<CustomerEntity>)

    @Update
    suspend fun update(customer: CustomerEntity)

    @Query("UPDATE customers SET creditBalance = MAX(0.0, creditBalance + :delta) WHERE id = :customerId")
    suspend fun adjustCreditBalance(customerId: Long, delta: Double)

    @Query("DELETE FROM customers")
    suspend fun deleteAll()
}

@Dao
interface SaleDao {
    @Transaction
    @Query("SELECT * FROM sale_orders ORDER BY createdAt DESC")
    fun observeAllOrdersWithItems(): Flow<List<SaleOrderWithItems>>

    @Transaction
    @Query("SELECT * FROM sale_orders WHERE id = :orderId")
    suspend fun getOrderWithItems(orderId: Long): SaleOrderWithItems?

    @Query("SELECT * FROM sale_orders ORDER BY createdAt DESC")
    suspend fun getAllOrdersOnce(): List<SaleOrderEntity>

    @Query("SELECT * FROM sale_order_items")
    suspend fun getAllOrderItemsOnce(): List<SaleOrderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: SaleOrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<SaleOrderItemEntity>)

    @Update
    suspend fun updateOrder(order: SaleOrderEntity)

    @Query("UPDATE sale_orders SET deliveryStatus = :status WHERE id = :orderId")
    suspend fun updateDeliveryStatus(orderId: Long, status: String)

    @Query("UPDATE sale_orders SET isCourierSettled = 1 WHERE courierId = :courierId AND deliveryStatus = 'DELIVERED_COLLECTED' AND paymentMethod = 'CASH' AND isCourierSettled = 0")
    suspend fun settleCourierOrders(courierId: Long)

    @Query("UPDATE sale_order_items SET returnedQuantity = returnedQuantity + :qty WHERE id = :itemId")
    suspend fun addReturnedQtyToItem(itemId: Long, qty: Double)

    @Query("UPDATE sale_orders SET returnedAmount = returnedAmount + :refund WHERE id = :orderId")
    suspend fun addReturnedAmountToOrder(orderId: Long, refund: Double)

    @Query("SELECT * FROM sale_returns ORDER BY createdAt DESC")
    fun observeAllReturns(): Flow<List<SaleReturnEntity>>

    @Query("SELECT * FROM sale_returns ORDER BY createdAt DESC")
    suspend fun getAllReturnsOnce(): List<SaleReturnEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturn(saleReturn: SaleReturnEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturns(returns: List<SaleReturnEntity>)

    @Query("DELETE FROM sale_returns")
    suspend fun deleteAllReturns()

    @Query("DELETE FROM sale_order_items")
    suspend fun deleteAllOrderItems()

    @Query("DELETE FROM sale_orders")
    suspend fun deleteAllOrders()
}

@Dao
interface PurchaseDao {
    @Transaction
    @Query("SELECT * FROM purchase_invoices ORDER BY createdAt DESC")
    fun observeAllWithItems(): Flow<List<PurchaseInvoiceWithItems>>

    @Query("SELECT * FROM purchase_invoices ORDER BY createdAt DESC")
    suspend fun getAllInvoicesOnce(): List<PurchaseInvoiceEntity>

    @Query("SELECT * FROM purchase_items")
    suspend fun getAllItemsOnce(): List<PurchaseItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: PurchaseInvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<PurchaseItemEntity>)

    @Query("DELETE FROM purchase_items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM purchase_invoices")
    suspend fun deleteAllInvoices()
}

@Dao
interface SpoilageDao {
    @Query("SELECT * FROM spoilage_logs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SpoilageLogEntity>>

    @Query("SELECT * FROM spoilage_logs ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<SpoilageLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: SpoilageLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<SpoilageLogEntity>)

    @Delete
    suspend fun delete(log: SpoilageLogEntity)

    @Query("DELETE FROM spoilage_logs")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllOnce(): List<EmployeeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(employee: EmployeeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(employees: List<EmployeeEntity>)

    @Update
    suspend fun update(employee: EmployeeEntity)

    @Delete
    suspend fun delete(employee: EmployeeEntity)

    @Query("DELETE FROM employees")
    suspend fun deleteAll()
}
