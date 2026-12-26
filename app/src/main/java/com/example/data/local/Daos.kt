package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:identifier) OR LOWER(email) = LOWER(:identifier) LIMIT 1")
    suspend fun findByIdentifier(identifier: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity)

    @Update
    suspend fun update(user: UserEntity)

    @Query("UPDATE users SET failed_attempts = :attempts, locked_until = :lockedUntil, updated_at = :updatedAt WHERE id = :userId")
    suspend fun updateLockout(userId: String, attempts: Int, lockedUntil: Long, updatedAt: Long)

    @Query("UPDATE users SET pin_hash = :pinHash, pin_salt = :pinSalt, updated_at = :updatedAt WHERE id = :userId")
    suspend fun updatePin(userId: String, pinHash: String?, pinSalt: String?, updatedAt: Long)

    @Query("UPDATE users SET password_hash = :hash, password_salt = :salt, failed_attempts = 0, locked_until = 0, reset_otp_hash = NULL, reset_otp_salt = NULL, reset_otp_expires_at = 0, reset_otp_attempts = 0, updated_at = :updatedAt WHERE id = :userId")
    suspend fun updatePassword(userId: String, hash: String, salt: String, updatedAt: Long)

    @Query("UPDATE users SET email = :email, updated_at = :updatedAt WHERE id = :userId")
    suspend fun updateEmail(userId: String, email: String?, updatedAt: Long)

    @Query("UPDATE users SET reset_otp_hash = :hash, reset_otp_salt = :salt, reset_otp_expires_at = :expiresAt, reset_otp_attempts = 0, updated_at = :updatedAt WHERE id = :userId")
    suspend fun updateResetOtp(userId: String, hash: String, salt: String, expiresAt: Long, updatedAt: Long)

    @Query("UPDATE users SET reset_otp_attempts = :attempts, updated_at = :updatedAt WHERE id = :userId")
    suspend fun updateResetOtpAttempts(userId: String, attempts: Int, updatedAt: Long)

    @Query("SELECT * FROM users ORDER BY created_at ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("UPDATE users SET access_status = :status, is_active = :isActive, approved_by = :approvedBy, approved_at = :approvedAt, updated_at = :updatedAt WHERE id = :userId")
    suspend fun updateAccessStatus(
        userId: String,
        status: String,
        isActive: Boolean,
        approvedBy: String?,
        approvedAt: Long,
        updatedAt: Long
    )

    @Query("UPDATE users SET role = :role, updated_at = :updatedAt WHERE id = :userId")
    suspend fun updateRole(userId: String, role: String, updatedAt: Long)

    @Query("UPDATE users SET last_login_at = :lastLoginAt, updated_at = :updatedAt WHERE id = :userId")
    suspend fun updateLastLogin(userId: String, lastLoginAt: Long, updatedAt: Long)
}

@Dao
interface ShopDao {
    @Query("SELECT * FROM shops WHERE shop_id = :shopId LIMIT 1")
    fun observeById(shopId: String): Flow<ShopEntity?>

    @Query("SELECT * FROM shops WHERE shop_id = :shopId LIMIT 1")
    suspend fun getById(shopId: String): ShopEntity?

    @Query("""
        SELECT s.* FROM shops s
        INNER JOIN shop_members m ON s.shop_id = m.shop_id
        WHERE m.user_id = :userId
        ORDER BY s.created_at ASC
    """)
    fun observeShopsForUser(userId: String): Flow<List<ShopEntity>>

    @Query("""
        SELECT s.* FROM shops s
        INNER JOIN shop_members m ON s.shop_id = m.shop_id
        WHERE m.user_id = :userId
        ORDER BY s.created_at ASC
    """)
    suspend fun getShopsForUser(userId: String): List<ShopEntity>

    @Query("SELECT * FROM shops ORDER BY created_at DESC")
    fun observeAllShops(): Flow<List<ShopEntity>>

    @Query("SELECT COUNT(*) FROM shops")
    suspend fun countAllShops(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertShop(shop: ShopEntity)

    @Update
    suspend fun updateShop(shop: ShopEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: ShopMemberEntity)

    @Query("SELECT COUNT(*) FROM shop_members WHERE shop_id = :shopId")
    suspend fun countMembers(shopId: String): Int

    @Query("UPDATE shops SET access_status = :status, allow_custom_receipt = :allowCustomReceipt, max_products_limit = :maxProductsLimit, updated_at = :updatedAt WHERE shop_id = :shopId")
    suspend fun updateShopPermissions(
        shopId: String,
        status: String,
        allowCustomReceipt: Boolean,
        maxProductsLimit: Int,
        updatedAt: Long
    )
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE shop_id = :shopId AND is_archived = 0 ORDER BY updated_at DESC")
    fun observeCustomers(shopId: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE shop_id = :shopId AND is_archived = 0 ORDER BY updated_at DESC")
    suspend fun getCustomersOnce(shopId: String): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE shop_id = :shopId AND id = :customerId LIMIT 1")
    fun observeById(shopId: String, customerId: String): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE shop_id = :shopId AND id = :customerId LIMIT 1")
    suspend fun getById(shopId: String, customerId: String): CustomerEntity?

    @Query("SELECT COUNT(*) FROM customers WHERE shop_id = :shopId AND is_archived = 0")
    fun observeCount(shopId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM customers WHERE shop_id = :shopId")
    suspend fun countTotalIncludingArchived(shopId: String): Int

    @Query("SELECT COALESCE(SUM(current_due_paisa), 0) FROM customers WHERE shop_id = :shopId AND is_archived = 0")
    fun observeTotalDue(shopId: String): Flow<Long>

    @Query("""
        SELECT * FROM customers
        WHERE shop_id = :shopId AND is_archived = 0
        AND mobile_number = :mobile
        AND (:excludeId IS NULL OR id != :excludeId)
        LIMIT 1
    """)
    suspend fun findByMobile(shopId: String, mobile: String, excludeId: String?): CustomerEntity?

    @Query("""
        SELECT * FROM customers
        WHERE shop_id = :shopId AND is_archived = 0
        AND nid_number = :nid
        AND (:excludeId IS NULL OR id != :excludeId)
        LIMIT 1
    """)
    suspend fun findByNid(shopId: String, nid: String, excludeId: String?): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(customer: CustomerEntity)

    @Update
    suspend fun update(customer: CustomerEntity)

    @Query("UPDATE customers SET is_archived = 1, updated_at = :updatedAt WHERE shop_id = :shopId AND id = :customerId")
    suspend fun archive(shopId: String, customerId: String, updatedAt: Long)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE shop_id = :shopId ORDER BY is_default DESC, created_at ASC")
    fun observeAccounts(shopId: String): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE shop_id = :shopId ORDER BY created_at ASC")
    suspend fun getAccountsOnce(shopId: String): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(accounts: List<AccountEntity>)

    @Query("UPDATE accounts SET balance_paisa = :balancePaisa, updated_at = :updatedAt WHERE shop_id = :shopId AND id = :accountId")
    suspend fun updateBalance(shopId: String, accountId: String, balancePaisa: Long, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccountTransaction(txn: AccountTransactionEntity)
}

@Dao
interface StatsAndAuditDao {
    @Query("SELECT COUNT(*) FROM products WHERE shop_id = :shopId AND is_archived = 0")
    fun observeProductCount(shopId: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(grand_total_paisa), 0) FROM sales WHERE shop_id = :shopId AND status = 'ACTIVE'")
    fun observeTotalSales(shopId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(paid_paisa), 0) FROM sales WHERE shop_id = :shopId AND status = 'ACTIVE'")
    fun observeTotalCollection(shopId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(grand_total_paisa), 0) FROM sales WHERE shop_id = :shopId AND status = 'ACTIVE' AND sale_date = :dateIso")
    fun observeTodaySales(shopId: String, dateIso: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amount_paisa), 0) FROM expenses WHERE shop_id = :shopId AND expense_date = :dateIso")
    fun observeTodayExpenses(shopId: String, dateIso: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(payable_paisa), 0) FROM suppliers WHERE shop_id = :shopId")
    fun observeTotalPayable(shopId: String): Flow<Long>

    @Query("SELECT * FROM audit_logs WHERE shop_id = :shopId OR shop_id IS NULL ORDER BY created_at DESC LIMIT 80")
    fun observeAuditLogs(shopId: String): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 200")
    fun observeAllAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM backup_records WHERE shop_id = :shopId ORDER BY created_at DESC LIMIT 20")
    fun observeBackups(shopId: String): Flow<List<BackupRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBackup(record: BackupRecordEntity)

    @Query("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' AND name NOT LIKE 'room_%'")
    suspend fun countAppTables(): Int
}
