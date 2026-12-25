package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ShopEntity::class,
        ShopMemberEntity::class,
        CustomerEntity::class,
        ProductEntity::class,
        CategoryEntity::class,
        SupplierEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        PaymentEntity::class,
        PurchaseEntity::class,
        PurchaseItemEntity::class,
        ExpenseEntity::class,
        IncomeEntity::class,
        AccountEntity::class,
        AccountTransactionEntity::class,
        InventoryMovementEntity::class,
        ReceiptEntity::class,
        ReturnEntity::class,
        EmployeeEntity::class,
        NotificationEntity::class,
        AuditLogEntity::class,
        BackupRecordEntity::class,
        AppSettingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SmartHisabDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun shopDao(): ShopDao
    abstract fun customerDao(): CustomerDao
    abstract fun accountDao(): AccountDao
    abstract fun statsAndAuditDao(): StatsAndAuditDao
    abstract fun productDao(): ProductDao
    abstract fun supplierDao(): SupplierDao
    abstract fun salesDao(): SalesDao
    abstract fun financeDao(): FinanceDao

    companion object {
        const val DB_NAME = "smart_hisab_bd.db"

        val ALL_24_TABLE_NAMES = listOf(
            "users", "shops", "shop_members", "customers", "products", "categories",
            "suppliers", "sales", "sale_items", "payments", "purchases", "purchase_items",
            "expenses", "incomes", "accounts", "account_transactions", "inventory_movements",
            "receipts", "returns", "employees", "notifications", "audit_logs",
            "backup_records", "app_settings"
        )

        @Volatile
        private var INSTANCE: SmartHisabDatabase? = null

        fun getInstance(context: Context): SmartHisabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartHisabDatabase::class.java,
                    DB_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}
