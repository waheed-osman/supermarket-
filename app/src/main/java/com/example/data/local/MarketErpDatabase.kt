package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.CustomerDao
import com.example.data.local.dao.DepartmentDao
import com.example.data.local.dao.EmployeeDao
import com.example.data.local.dao.ExpenseDao
import com.example.data.local.dao.PresetShiftDao
import com.example.data.local.dao.ProductDao
import com.example.data.local.dao.PurchaseDao
import com.example.data.local.dao.SaleDao
import com.example.data.local.dao.SpoilageDao
import com.example.data.local.dao.StoreSettingsDao
import com.example.data.local.dao.SyncLogDao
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

@Database(
    entities = [
        StoreSettingsEntity::class,
        DepartmentEntity::class,
        ProductEntity::class,
        CustomerEntity::class,
        SaleOrderEntity::class,
        SaleOrderItemEntity::class,
        SaleReturnEntity::class,
        PurchaseInvoiceEntity::class,
        PurchaseItemEntity::class,
        SpoilageLogEntity::class,
        ExpenseEntity::class,
        EmployeeEntity::class,
        PresetShiftEntity::class,
        SyncLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MarketErpDatabase : RoomDatabase() {
    abstract fun storeSettingsDao(): StoreSettingsDao
    abstract fun departmentDao(): DepartmentDao
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun saleDao(): SaleDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun spoilageDao(): SpoilageDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun presetShiftDao(): PresetShiftDao
    abstract fun syncLogDao(): SyncLogDao

    companion object {
        @Volatile
        private var INSTANCE: MarketErpDatabase? = null

        fun getInstance(context: Context): MarketErpDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MarketErpDatabase::class.java,
                    "market_erp_offline.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
