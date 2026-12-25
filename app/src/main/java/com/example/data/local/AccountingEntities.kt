package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.util.DateTimeUtil

// Remaining 16 schema tables so all 24 required Smart Hisab BD tables exist in Room from Day 1,
// isolated by shop_id and using decimal-safe Long paisa monetary columns.

// 5. products
@Entity(
    tableName = "products",
    indices = [Index(value = ["shop_id"]), Index(value = ["shop_id", "barcode"]), Index(value = ["shop_id", "name"])]
)
data class ProductEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    val name: String,
    @ColumnInfo(name = "product_code") val productCode: String? = null,
    val barcode: String? = null,
    @ColumnInfo(name = "category_id") val categoryId: String? = null,
    @ColumnInfo(name = "supplier_id") val supplierId: String? = null,
    @ColumnInfo(name = "purchase_price_paisa") val purchasePricePaisa: Long = 0L,
    @ColumnInfo(name = "selling_price_paisa") val sellingPricePaisa: Long = 0L,
    @ColumnInfo(name = "stock_qty_milli") val stockQtyMilli: Long = 0L,
    val unit: String = "PCS",
    @ColumnInfo(name = "min_stock_alert_milli") val minStockAlertMilli: Long = 0L,
    @ColumnInfo(name = "image_path") val imagePath: String? = null,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 6. categories
@Entity(
    tableName = "categories",
    indices = [Index(value = ["shop_id"])]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    val name: String,
    @ColumnInfo(name = "category_type") val categoryType: String, // PRODUCT, EXPENSE, INCOME
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 7. suppliers
@Entity(
    tableName = "suppliers",
    indices = [Index(value = ["shop_id"]), Index(value = ["shop_id", "supplier_code"], unique = true)]
)
data class SupplierEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "supplier_code") val supplierCode: String,
    val name: String,
    @ColumnInfo(name = "phone_number") val phoneNumber: String? = null,
    val address: String? = null,
    val notes: String? = null,
    @ColumnInfo(name = "payable_paisa") val payablePaisa: Long = 0L,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 8. sales
@Entity(
    tableName = "sales",
    indices = [Index(value = ["shop_id"]), Index(value = ["shop_id", "receipt_number"], unique = true), Index(value = ["shop_id", "customer_id"])]
)
data class SaleEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "receipt_number") val receiptNumber: String,
    @ColumnInfo(name = "customer_id") val customerId: String? = null,
    @ColumnInfo(name = "subtotal_paisa") val subtotalPaisa: Long = 0L,
    @ColumnInfo(name = "discount_paisa") val discountPaisa: Long = 0L,
    @ColumnInfo(name = "charges_paisa") val chargesPaisa: Long = 0L,
    @ColumnInfo(name = "grand_total_paisa") val grandTotalPaisa: Long = 0L,
    @ColumnInfo(name = "paid_paisa") val paidPaisa: Long = 0L,
    @ColumnInfo(name = "due_paisa") val duePaisa: Long = 0L,
    @ColumnInfo(name = "payment_status") val paymentStatus: String = "UNPAID", // PAID, PARTIALLY_PAID, UNPAID
    val status: String = "ACTIVE", // ACTIVE, CANCELLED, RETURNED
    val notes: String? = null,
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "sale_date") val saleDate: String = DateTimeUtil.todayDateIso(),
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 9. sale_items
@Entity(
    tableName = "sale_items",
    indices = [Index(value = ["shop_id"]), Index(value = ["sale_id"])]
)
data class SaleItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "sale_id") val saleId: String,
    @ColumnInfo(name = "product_id") val productId: String? = null,
    @ColumnInfo(name = "product_name") val productName: String,
    @ColumnInfo(name = "qty_milli") val qtyMilli: Long = 1000L,
    val unit: String = "PCS",
    @ColumnInfo(name = "unit_price_paisa") val unitPricePaisa: Long = 0L,
    @ColumnInfo(name = "discount_paisa") val discountPaisa: Long = 0L,
    @ColumnInfo(name = "total_paisa") val totalPaisa: Long = 0L,
    val description: String? = null
)

// 10. payments
@Entity(
    tableName = "payments",
    indices = [Index(value = ["shop_id"]), Index(value = ["customer_id"]), Index(value = ["sale_id"])]
)
data class PaymentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "customer_id") val customerId: String? = null,
    @ColumnInfo(name = "supplier_id") val supplierId: String? = null,
    @ColumnInfo(name = "sale_id") val saleId: String? = null,
    @ColumnInfo(name = "purchase_id") val purchaseId: String? = null,
    @ColumnInfo(name = "account_id") val accountId: String? = null,
    @ColumnInfo(name = "amount_paisa") val amountPaisa: Long = 0L,
    val method: String = "CASH",
    @ColumnInfo(name = "payment_type") val paymentType: String, // SALE, DUE_COLLECTION, SUPPLIER_PAYMENT, REFUND
    val note: String? = null,
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 11. purchases
@Entity(
    tableName = "purchases",
    indices = [Index(value = ["shop_id"]), Index(value = ["supplier_id"])]
)
data class PurchaseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "supplier_id") val supplierId: String? = null,
    @ColumnInfo(name = "receipt_number") val receiptNumber: String,
    @ColumnInfo(name = "total_paisa") val totalPaisa: Long = 0L,
    @ColumnInfo(name = "paid_paisa") val paidPaisa: Long = 0L,
    @ColumnInfo(name = "payable_paisa") val payablePaisa: Long = 0L,
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 12. purchase_items
@Entity(
    tableName = "purchase_items",
    indices = [Index(value = ["shop_id"]), Index(value = ["purchase_id"])]
)
data class PurchaseItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "purchase_id") val purchaseId: String,
    @ColumnInfo(name = "product_id") val productId: String? = null,
    @ColumnInfo(name = "product_name") val productName: String,
    @ColumnInfo(name = "qty_milli") val qtyMilli: Long = 1000L,
    @ColumnInfo(name = "unit_price_paisa") val unitPricePaisa: Long = 0L,
    @ColumnInfo(name = "total_paisa") val totalPaisa: Long = 0L
)

// 13. expenses
@Entity(
    tableName = "expenses",
    indices = [Index(value = ["shop_id"]), Index(value = ["expense_date"])]
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    val category: String,
    @ColumnInfo(name = "amount_paisa") val amountPaisa: Long = 0L,
    val method: String = "CASH",
    val description: String? = null,
    @ColumnInfo(name = "receipt_image_path") val receiptImagePath: String? = null,
    @ColumnInfo(name = "expense_date") val expenseDate: String = DateTimeUtil.todayDateIso(),
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 14. incomes
@Entity(
    tableName = "incomes",
    indices = [Index(value = ["shop_id"]), Index(value = ["income_date"])]
)
data class IncomeEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    val category: String,
    @ColumnInfo(name = "amount_paisa") val amountPaisa: Long = 0L,
    val method: String = "CASH",
    val description: String? = null,
    @ColumnInfo(name = "income_date") val incomeDate: String = DateTimeUtil.todayDateIso(),
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 16. account_transactions
@Entity(
    tableName = "account_transactions",
    indices = [Index(value = ["shop_id"]), Index(value = ["account_id"])]
)
data class AccountTransactionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "account_id") val accountId: String,
    @ColumnInfo(name = "txn_type") val txnType: String, // DEPOSIT, WITHDRAW, TRANSFER_IN, TRANSFER_OUT, SALE, EXPENSE, ADJUST
    @ColumnInfo(name = "amount_paisa") val amountPaisa: Long = 0L,
    @ColumnInfo(name = "balance_after_paisa") val balanceAfterPaisa: Long = 0L,
    val note: String? = null,
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 17. inventory_movements
@Entity(
    tableName = "inventory_movements",
    indices = [Index(value = ["shop_id"]), Index(value = ["product_id"])]
)
data class InventoryMovementEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "product_id") val productId: String,
    @ColumnInfo(name = "movement_type") val movementType: String, // IN, OUT, ADJUST, RETURN
    @ColumnInfo(name = "qty_milli") val qtyMilli: Long = 0L,
    @ColumnInfo(name = "ref_id") val refId: String? = null,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis()
)

// 18. receipts (immutable shop snapshot preserved as JSON)
@Entity(
    tableName = "receipts",
    indices = [Index(value = ["shop_id"]), Index(value = ["shop_id", "receipt_number"], unique = true)]
)
data class ReceiptEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "receipt_number") val receiptNumber: String,
    @ColumnInfo(name = "sale_id") val saleId: String? = null,
    @ColumnInfo(name = "payment_id") val paymentId: String? = null,
    @ColumnInfo(name = "shop_snapshot_json") val shopSnapshotJson: String,
    @ColumnInfo(name = "customer_snapshot_json") val customerSnapshotJson: String,
    @ColumnInfo(name = "payload_json") val payloadJson: String,
    val format: String = "A4", // A4, A5, THERMAL_80, THERMAL_58
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis()
)

// 19. returns
@Entity(
    tableName = "returns",
    indices = [Index(value = ["shop_id"]), Index(value = ["sale_id"])]
)
data class ReturnEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "sale_id") val saleId: String? = null,
    @ColumnInfo(name = "purchase_id") val purchaseId: String? = null,
    @ColumnInfo(name = "return_type") val returnType: String, // FULL_SALE, PARTIAL_SALE, SUPPLIER
    @ColumnInfo(name = "amount_paisa") val amountPaisa: Long = 0L,
    val reason: String,
    @ColumnInfo(name = "approved_by") val approvedBy: String,
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis()
)

// 20. employees
@Entity(
    tableName = "employees",
    indices = [Index(value = ["shop_id"])]
)
data class EmployeeEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    val name: String,
    val phone: String? = null,
    val role: String = "CASHIER", // OWNER, MANAGER, CASHIER, SALESPERSON, ACCOUNTANT
    @ColumnInfo(name = "permissions_json") val permissionsJson: String = "{}",
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis()
)

// 21. notifications
@Entity(
    tableName = "notifications",
    indices = [Index(value = ["shop_id"]), Index(value = ["is_read"])]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    val title: String,
    val message: String,
    val type: String, // DUE_REMINDER, LOW_STOCK, SUMMARY, BACKUP
    @ColumnInfo(name = "is_read") val isRead: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis()
)
