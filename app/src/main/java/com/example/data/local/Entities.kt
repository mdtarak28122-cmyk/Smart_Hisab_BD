package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.util.DateTimeUtil

object UserRole {
    const val SUPER_ADMIN = "SUPER_ADMIN"
    const val SHOP_ADMIN = "SHOP_ADMIN"
}

object AccountStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val SUSPENDED = "SUSPENDED"
    const val REVOKED = "REVOKED"
}

object ShopAccessStatus {
    const val ACTIVE = "ACTIVE"
    const val PENDING = "PENDING"
    const val SUSPENDED = "SUSPENDED"
    const val BLOCKED = "BLOCKED"
}

object SyncStatus {
    const val LOCAL_ONLY = "LOCAL_ONLY"
    const val PENDING = "PENDING"
    const val SYNCED = "SYNCED"
    const val FAILED = "FAILED"
}

// 1. users
@Entity(
    tableName = "users",
    indices = [
        Index(value = ["username"], unique = true),
        Index(value = ["email"])
    ]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val email: String? = null,
    @ColumnInfo(name = "full_name") val fullName: String,
    val role: String = UserRole.SHOP_ADMIN,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    @ColumnInfo(name = "password_salt") val passwordSalt: String,
    @ColumnInfo(name = "recovery_code_hash") val recoveryCodeHash: String,
    @ColumnInfo(name = "recovery_code_salt") val recoveryCodeSalt: String,
    @ColumnInfo(name = "pin_hash") val pinHash: String? = null,
    @ColumnInfo(name = "pin_salt") val pinSalt: String? = null,
    @ColumnInfo(name = "reset_otp_hash") val resetOtpHash: String? = null,
    @ColumnInfo(name = "reset_otp_salt") val resetOtpSalt: String? = null,
    @ColumnInfo(name = "reset_otp_expires_at") val resetOtpExpiresAt: Long = 0L,
    @ColumnInfo(name = "reset_otp_attempts") val resetOtpAttempts: Int = 0,
    @ColumnInfo(name = "failed_attempts") val failedAttempts: Int = 0,
    @ColumnInfo(name = "locked_until") val lockedUntil: Long = 0L,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "access_status") val accessStatus: String = AccountStatus.APPROVED,
    @ColumnInfo(name = "approved_by") val approvedBy: String? = null,
    @ColumnInfo(name = "approved_at") val approvedAt: Long = 0L,
    @ColumnInfo(name = "last_login_at") val lastLoginAt: Long = 0L,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 2. shops
@Entity(
    tableName = "shops",
    indices = [Index(value = ["owner_user_id"]), Index(value = ["shop_code"], unique = true)]
)
data class ShopEntity(
    @PrimaryKey @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "shop_code") val shopCode: String,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: String,
    @ColumnInfo(name = "shop_name") val shopName: String,
    @ColumnInfo(name = "logo_path") val logoPath: String? = null,
    @ColumnInfo(name = "owner_name") val ownerName: String? = null,
    @ColumnInfo(name = "primary_phone") val primaryPhone: String? = null,
    @ColumnInfo(name = "alt_phone") val altPhone: String? = null,
    val address: String? = null,
    val email: String? = null,
    @ColumnInfo(name = "owner_email") val ownerEmail: String? = null,
    @ColumnInfo(name = "owner_photo_path") val ownerPhotoPath: String? = null,
    @ColumnInfo(name = "signature_path") val signaturePath: String? = null,
    val category: String = "GROCERY",
    @ColumnInfo(name = "custom_category_label") val customCategoryLabel: String? = null,
    @ColumnInfo(name = "receipt_template") val receiptTemplate: String = "MODERN",
    @ColumnInfo(name = "terms_and_conditions") val termsAndConditions: String? = null,
    @ColumnInfo(name = "access_status") val accessStatus: String = ShopAccessStatus.ACTIVE,
    @ColumnInfo(name = "max_products_limit") val maxProductsLimit: Int = 5000,
    @ColumnInfo(name = "allow_custom_receipt") val allowCustomReceipt: Boolean = true,
    @ColumnInfo(name = "footer_message") val footerMessage: String? = null,
    @ColumnInfo(name = "business_description") val businessDescription: String? = null,
    val currency: String = "BDT",
    @ColumnInfo(name = "currency_symbol") val currencySymbol: String = "৳",
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "inventory_enabled") val inventoryEnabled: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 3. shop_members
@Entity(
    tableName = "shop_members",
    foreignKeys = [
        ForeignKey(entity = ShopEntity::class, parentColumns = ["shop_id"], childColumns = ["shop_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["user_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["shop_id", "user_id"], unique = true),
        Index(value = ["user_id"])
    ]
)
data class ShopMemberEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "user_id") val userId: String,
    val role: String = "OWNER",
    @ColumnInfo(name = "can_delete") val canDelete: Boolean = true,
    @ColumnInfo(name = "can_view_reports") val canViewReports: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 4. customers (all profile fields optional, >=1 non-empty enforced by repository)
@Entity(
    tableName = "customers",
    foreignKeys = [
        ForeignKey(entity = ShopEntity::class, parentColumns = ["shop_id"], childColumns = ["shop_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["shop_id"]),
        Index(value = ["shop_id", "customer_code"], unique = true),
        Index(value = ["shop_id", "mobile_number"]),
        Index(value = ["shop_id", "nid_number"]),
        Index(value = ["shop_id", "name"])
    ]
)
data class CustomerEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "customer_code") val customerCode: String,
    val name: String? = null,
    @ColumnInfo(name = "mobile_number") val mobileNumber: String? = null,
    @ColumnInfo(name = "nid_number") val nidNumber: String? = null,
    @ColumnInfo(name = "photo_path") val photoPath: String? = null,
    val address: String? = null,
    val notes: String? = null,
    @ColumnInfo(name = "total_purchases_paisa") val totalPurchasesPaisa: Long = 0L,
    @ColumnInfo(name = "total_paid_paisa") val totalPaidPaisa: Long = 0L,
    @ColumnInfo(name = "current_due_paisa") val currentDuePaisa: Long = 0L,
    @ColumnInfo(name = "transaction_count") val transactionCount: Int = 0,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean = false,
    @ColumnInfo(name = "last_transaction_at") val lastTransactionAt: Long? = null,
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 15. accounts (Cash, Bank, bKash, Nagad, Rocket, Other)
@Entity(
    tableName = "accounts",
    foreignKeys = [
        ForeignKey(entity = ShopEntity::class, parentColumns = ["shop_id"], childColumns = ["shop_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["shop_id"])]
)
data class AccountEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    val name: String,
    @ColumnInfo(name = "account_type") val accountType: String, // CASH, BANK, BKASH, NAGAD, ROCKET, OTHER
    @ColumnInfo(name = "balance_paisa") val balancePaisa: Long = 0L,
    @ColumnInfo(name = "account_number") val accountNumber: String? = null,
    @ColumnInfo(name = "is_default") val isDefault: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = DateTimeUtil.nowEpochMillis(),
    @ColumnInfo(name = "sync_status") val syncStatus: String = SyncStatus.LOCAL_ONLY
)

// 22. audit_logs
@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["shop_id"]), Index(value = ["actor_user_id"]), Index(value = ["created_at"])]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String? = null,
    @ColumnInfo(name = "actor_user_id") val actorUserId: String,
    val action: String,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "entity_id") val entityId: String? = null,
    val summary: String,
    val timezone: String = DateTimeUtil.DHAKA_TIMEZONE_ID,
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis()
)

// 23. backup_records
@Entity(
    tableName = "backup_records",
    indices = [Index(value = ["shop_id"]), Index(value = ["created_at"])]
)
data class BackupRecordEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "backup_type") val backupType: String, // MANUAL_JSON, CLOUD
    @ColumnInfo(name = "record_count") val recordCount: Int = 0,
    @ColumnInfo(name = "file_uri") val fileUri: String? = null,
    val status: String = "COMPLETED",
    @ColumnInfo(name = "created_at") val createdAt: Long = DateTimeUtil.nowEpochMillis()
)

// 24. app_settings
@Entity(
    tableName = "app_settings",
    indices = [Index(value = ["shop_id", "setting_key"], unique = true)]
)
data class AppSettingEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "shop_id") val shopId: String,
    @ColumnInfo(name = "setting_key") val settingKey: String,
    @ColumnInfo(name = "setting_value") val settingValue: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = DateTimeUtil.nowEpochMillis()
)
