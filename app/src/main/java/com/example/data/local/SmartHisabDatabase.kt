package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 3,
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

        /**
         * Safe, non-destructive migration from schema v1 -> v2.
         * Preserves all existing users, shops, customers, products, sales, payments, and receipts.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN reset_otp_hash TEXT")
                db.execSQL("ALTER TABLE users ADD COLUMN reset_otp_salt TEXT")
                db.execSQL("ALTER TABLE users ADD COLUMN reset_otp_expires_at INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN reset_otp_attempts INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE shops ADD COLUMN owner_email TEXT")
            }
        }

        /**
         * Safe, non-destructive migration from schema v2 -> v3.
         * Adds dynamic shop receipt templates, terms & conditions, and Super Admin access control fields.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN access_status TEXT NOT NULL DEFAULT 'APPROVED'")
                db.execSQL("ALTER TABLE users ADD COLUMN approved_by TEXT")
                db.execSQL("ALTER TABLE users ADD COLUMN approved_at INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN last_login_at INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE shops ADD COLUMN custom_category_label TEXT")
                db.execSQL("ALTER TABLE shops ADD COLUMN receipt_template TEXT NOT NULL DEFAULT 'MODERN'")
                db.execSQL("ALTER TABLE shops ADD COLUMN terms_and_conditions TEXT")
                db.execSQL("ALTER TABLE shops ADD COLUMN access_status TEXT NOT NULL DEFAULT 'ACTIVE'")
                db.execSQL("ALTER TABLE shops ADD COLUMN max_products_limit INTEGER NOT NULL DEFAULT 5000")
                db.execSQL("ALTER TABLE shops ADD COLUMN allow_custom_receipt INTEGER NOT NULL DEFAULT 1")
            }
        }

        @Volatile
        private var INSTANCE: SmartHisabDatabase? = null

        fun getInstance(context: Context): SmartHisabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartHisabDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
