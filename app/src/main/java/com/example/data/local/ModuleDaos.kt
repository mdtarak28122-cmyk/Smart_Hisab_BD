package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE shop_id = :shopId AND is_archived = 0 ORDER BY name ASC")
    fun observeProducts(shopId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE shop_id = :shopId AND is_archived = 0 ORDER BY name ASC")
    suspend fun getProductsOnce(shopId: String): List<ProductEntity>

    @Query("SELECT * FROM products WHERE shop_id = :shopId AND id = :id LIMIT 1")
    suspend fun getById(shopId: String, id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE shop_id = :shopId AND is_archived = 0 AND stock_qty_milli <= min_stock_alert_milli ORDER BY stock_qty_milli ASC")
    fun observeLowStockProducts(shopId: String): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity)

    @Update
    suspend fun update(product: ProductEntity)

    @Query("UPDATE products SET stock_qty_milli = stock_qty_milli + :deltaMilli, updated_at = :updatedAt WHERE shop_id = :shopId AND id = :productId")
    suspend fun adjustStock(shopId: String, productId: String, deltaMilli: Long, updatedAt: Long)

    @Query("UPDATE products SET is_archived = 1, updated_at = :updatedAt WHERE shop_id = :shopId AND id = :productId")
    suspend fun archive(shopId: String, productId: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMovement(movement: InventoryMovementEntity)

    @Query("SELECT * FROM inventory_movements WHERE shop_id = :shopId AND product_id = :productId ORDER BY created_at DESC LIMIT 40")
    fun observeMovements(shopId: String, productId: String): Flow<List<InventoryMovementEntity>>
}

@Dao
interface SupplierDao {
    @Query("SELECT * FROM suppliers WHERE shop_id = :shopId ORDER BY payable_paisa DESC, name ASC")
    fun observeSuppliers(shopId: String): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE shop_id = :shopId AND id = :id LIMIT 1")
    suspend fun getById(shopId: String, id: String): SupplierEntity?

    @Query("SELECT COUNT(*) FROM suppliers WHERE shop_id = :shopId")
    suspend fun countSuppliers(shopId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(supplier: SupplierEntity)

    @Update
    suspend fun update(supplier: SupplierEntity)

    @Query("UPDATE suppliers SET payable_paisa = payable_paisa + :deltaPaisa, updated_at = :updatedAt WHERE shop_id = :shopId AND id = :supplierId")
    suspend fun adjustPayable(shopId: String, supplierId: String, deltaPaisa: Long, updatedAt: Long)

    @Query("SELECT * FROM purchases WHERE shop_id = :shopId ORDER BY created_at DESC LIMIT 100")
    fun observePurchases(shopId: String): Flow<List<PurchaseEntity>>

    @Query("SELECT COUNT(*) FROM purchases WHERE shop_id = :shopId")
    suspend fun countPurchases(shopId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPurchase(purchase: PurchaseEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPurchaseItems(items: List<PurchaseItemEntity>)
}

@Dao
interface SalesDao {
    @Query("SELECT * FROM sales WHERE shop_id = :shopId ORDER BY created_at DESC")
    fun observeSales(shopId: String): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE shop_id = :shopId AND sale_date LIKE :yearMonthPrefix || '%' ORDER BY sale_date DESC, created_at DESC")
    suspend fun getSalesByMonthPrefix(shopId: String, yearMonthPrefix: String): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE shop_id = :shopId ORDER BY created_at DESC")
    suspend fun getAllSalesOnce(shopId: String): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE shop_id = :shopId AND customer_id = :customerId ORDER BY created_at DESC")
    fun observeSalesForCustomer(shopId: String, customerId: String): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE shop_id = :shopId AND customer_id = :customerId AND created_at BETWEEN :startMillis AND :endMillis ORDER BY created_at ASC")
    suspend fun getSalesForCustomerInRange(shopId: String, customerId: String, startMillis: Long, endMillis: Long): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE shop_id = :shopId AND customer_id = :customerId AND created_at < :startMillis AND status = 'ACTIVE'")
    suspend fun getSalesForCustomerBefore(shopId: String, customerId: String, startMillis: Long): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE shop_id = :shopId AND id = :saleId LIMIT 1")
    suspend fun getSaleById(shopId: String, saleId: String): SaleEntity?

    @Query("SELECT * FROM sale_items WHERE shop_id = :shopId AND sale_id = :saleId")
    suspend fun getItemsForSale(shopId: String, saleId: String): List<SaleItemEntity>

    @Query("SELECT * FROM sale_items WHERE shop_id = :shopId")
    suspend fun getAllSaleItemsOnce(shopId: String): List<SaleItemEntity>

    @Query("SELECT COUNT(*) FROM sales WHERE shop_id = :shopId")
    suspend fun countSales(shopId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSale(sale: SaleEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Query("UPDATE sales SET status = :status, updated_at = :updatedAt WHERE shop_id = :shopId AND id = :saleId")
    suspend fun updateSaleStatus(shopId: String, saleId: String, status: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReceipt(receipt: ReceiptEntity)

    @Query("SELECT * FROM receipts WHERE shop_id = :shopId AND sale_id = :saleId LIMIT 1")
    suspend fun getReceiptBySaleId(shopId: String, saleId: String): ReceiptEntity?

    @Query("SELECT * FROM receipts WHERE shop_id = :shopId AND payment_id = :paymentId LIMIT 1")
    suspend fun getReceiptByPaymentId(shopId: String, paymentId: String): ReceiptEntity?

    @Query("SELECT * FROM receipts WHERE shop_id = :shopId ORDER BY created_at DESC LIMIT 100")
    fun observeReceipts(shopId: String): Flow<List<ReceiptEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity)

    @Query("SELECT * FROM payments WHERE shop_id = :shopId ORDER BY created_at DESC")
    fun observePayments(shopId: String): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE shop_id = :shopId ORDER BY created_at DESC")
    suspend fun getAllPaymentsOnce(shopId: String): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE shop_id = :shopId AND customer_id = :customerId ORDER BY created_at DESC")
    fun observePaymentsForCustomer(shopId: String, customerId: String): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE shop_id = :shopId AND customer_id = :customerId AND created_at BETWEEN :startMillis AND :endMillis ORDER BY created_at ASC")
    suspend fun getPaymentsForCustomerInRange(shopId: String, customerId: String, startMillis: Long, endMillis: Long): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE shop_id = :shopId AND customer_id = :customerId AND created_at < :startMillis")
    suspend fun getPaymentsForCustomerBefore(shopId: String, customerId: String, startMillis: Long): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE shop_id = :shopId AND sale_id = :saleId")
    suspend fun getPaymentsForSale(shopId: String, saleId: String): List<PaymentEntity>

    @Query("UPDATE customers SET total_purchases_paisa = total_purchases_paisa + :purchaseDelta, total_paid_paisa = total_paid_paisa + :paidDelta, current_due_paisa = current_due_paisa + :dueDelta, transaction_count = transaction_count + :txnDelta, last_transaction_at = :lastTxnAt, updated_at = :updatedAt WHERE shop_id = :shopId AND id = :customerId")
    suspend fun updateCustomerBalances(
        shopId: String,
        customerId: String,
        purchaseDelta: Long,
        paidDelta: Long,
        dueDelta: Long,
        txnDelta: Int,
        lastTxnAt: Long,
        updatedAt: Long
    )

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReturn(returnEntity: ReturnEntity)

    @Query("SELECT * FROM returns WHERE shop_id = :shopId ORDER BY created_at DESC LIMIT 100")
    fun observeReturns(shopId: String): Flow<List<ReturnEntity>>
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM expenses WHERE shop_id = :shopId ORDER BY expense_date DESC, created_at DESC")
    fun observeExpenses(shopId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE shop_id = :shopId AND expense_date LIKE :yearMonthPrefix || '%' ORDER BY expense_date DESC, created_at DESC")
    suspend fun getExpensesByMonthPrefix(shopId: String, yearMonthPrefix: String): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE shop_id = :shopId ORDER BY expense_date DESC, created_at DESC")
    suspend fun getAllExpensesOnce(shopId: String): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Query("SELECT * FROM incomes WHERE shop_id = :shopId ORDER BY income_date DESC, created_at DESC")
    fun observeIncomes(shopId: String): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM incomes WHERE shop_id = :shopId AND income_date LIKE :yearMonthPrefix || '%' ORDER BY income_date DESC, created_at DESC")
    suspend fun getIncomesByMonthPrefix(shopId: String, yearMonthPrefix: String): List<IncomeEntity>

    @Query("SELECT * FROM incomes WHERE shop_id = :shopId ORDER BY income_date DESC, created_at DESC")
    suspend fun getAllIncomesOnce(shopId: String): List<IncomeEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertIncome(income: IncomeEntity)

    @Query("SELECT * FROM account_transactions WHERE shop_id = :shopId ORDER BY created_at DESC LIMIT 150")
    fun observeAccountTransactions(shopId: String): Flow<List<AccountTransactionEntity>>

    @Query("SELECT * FROM accounts WHERE shop_id = :shopId AND id = :accountId LIMIT 1")
    suspend fun getAccountById(shopId: String, accountId: String): AccountEntity?

    @Query("SELECT * FROM accounts WHERE shop_id = :shopId AND account_type = :type LIMIT 1")
    suspend fun getFirstAccountByType(shopId: String, type: String): AccountEntity?

    @Query("SELECT * FROM employees WHERE shop_id = :shopId ORDER BY created_at DESC")
    fun observeEmployees(shopId: String): Flow<List<EmployeeEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEmployee(employee: EmployeeEntity)

    @Query("UPDATE employees SET is_active = :active WHERE shop_id = :shopId AND id = :id")
    suspend fun setEmployeeActive(shopId: String, id: String, active: Boolean)

    @Query("SELECT * FROM notifications WHERE shop_id = :shopId ORDER BY created_at DESC LIMIT 100")
    fun observeNotifications(shopId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET is_read = 1 WHERE shop_id = :shopId AND id = :id")
    suspend fun markNotificationRead(shopId: String, id: String)

    @Query("SELECT * FROM categories WHERE shop_id = :shopId ORDER BY name ASC")
    fun observeCategories(shopId: String): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: CategoryEntity)
}
