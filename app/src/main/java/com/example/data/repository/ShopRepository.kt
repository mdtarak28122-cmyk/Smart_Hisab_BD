package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.util.DateTimeUtil
import com.example.data.local.AccountDao
import com.example.data.local.AccountEntity
import com.example.data.local.AccountTransactionEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.ShopDao
import com.example.data.local.ShopEntity
import com.example.data.local.ShopMemberEntity
import com.example.data.local.SmartHisabDatabase
import com.example.data.local.StatsAndAuditDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

data class ShopSnapshot(
    val shopId: String,
    val shopCode: String,
    val shopName: String,
    val logoPath: String?,
    val ownerName: String?,
    val primaryPhone: String?,
    val altPhone: String?,
    val address: String?,
    val email: String?,
    val signaturePath: String?,
    val footerMessage: String?,
    val currencySymbol: String,
    val capturedAt: Long
)

data class ShopFormData(
    val shopName: String,
    val logoPath: String? = null,
    val ownerName: String? = null,
    val primaryPhone: String? = null,
    val altPhone: String? = null,
    val address: String? = null,
    val email: String? = null,
    val ownerPhotoPath: String? = null,
    val signaturePath: String? = null,
    val category: String = "GROCERY",
    val customCategoryLabel: String? = null,
    val receiptTemplate: String = "MODERN",
    val termsAndConditions: String? = null,
    val footerMessage: String? = null,
    val businessDescription: String? = null
)

class ShopRepository(
    private val db: SmartHisabDatabase,
    private val shopDao: ShopDao,
    private val accountDao: AccountDao,
    private val auditDao: StatsAndAuditDao
) {
    fun observeShopsForUser(userId: String): Flow<List<ShopEntity>> = shopDao.observeShopsForUser(userId)

    fun observeAllShops(): Flow<List<ShopEntity>> = shopDao.observeAllShops()

    fun observeShopById(shopId: String): Flow<ShopEntity?> = shopDao.observeById(shopId)

    fun observeAccounts(shopId: String): Flow<List<AccountEntity>> = accountDao.observeAccounts(shopId)

    suspend fun getShopsForUser(userId: String): List<ShopEntity> = withContext(Dispatchers.IO) {
        shopDao.getShopsForUser(userId)
    }

    suspend fun createShop(ownerUserId: String, form: ShopFormData, ownerEmail: String? = null): Result<ShopEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanName = form.shopName.trim()
                require(cleanName.isNotEmpty()) { "Shop name is required" }

                val now = DateTimeUtil.nowEpochMillis()
                val shopId = UUID.randomUUID().toString()
                val nextNum = shopDao.countAllShops() + 1001
                val shopCode = "SHP-$nextNum"
                val cleanOwnerEmail = ownerEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

                val shop = ShopEntity(
                    shopId = shopId,
                    shopCode = shopCode,
                    ownerUserId = ownerUserId,
                    shopName = cleanName,
                    logoPath = form.logoPath?.takeIf { it.isNotBlank() },
                    ownerName = form.ownerName?.trim()?.takeIf { it.isNotEmpty() },
                    primaryPhone = form.primaryPhone?.trim()?.takeIf { it.isNotEmpty() },
                    altPhone = form.altPhone?.trim()?.takeIf { it.isNotEmpty() },
                    address = form.address?.trim()?.takeIf { it.isNotEmpty() },
                    email = form.email?.trim()?.takeIf { it.isNotEmpty() } ?: cleanOwnerEmail,
                    ownerEmail = cleanOwnerEmail,
                    ownerPhotoPath = form.ownerPhotoPath?.takeIf { it.isNotBlank() },
                    signaturePath = form.signaturePath?.takeIf { it.isNotBlank() },
                    category = form.category,
                    customCategoryLabel = form.customCategoryLabel?.trim()?.takeIf { it.isNotEmpty() },
                    receiptTemplate = form.receiptTemplate.ifBlank { "MODERN" },
                    termsAndConditions = form.termsAndConditions?.trim()?.takeIf { it.isNotEmpty() },
                    footerMessage = form.footerMessage?.trim()?.takeIf { it.isNotEmpty() },
                    businessDescription = form.businessDescription?.trim()?.takeIf { it.isNotEmpty() },
                    createdAt = now,
                    updatedAt = now
                )

                val defaultAccounts = listOf(
                    AccountEntity(UUID.randomUUID().toString(), shopId, "Cash / নগদ", "CASH", 0L, isDefault = true, createdAt = now, updatedAt = now),
                    AccountEntity(UUID.randomUUID().toString(), shopId, "Bank / ব্যাংক", "BANK", 0L, createdAt = now, updatedAt = now),
                    AccountEntity(UUID.randomUUID().toString(), shopId, "bKash / বিকাশ", "BKASH", 0L, createdAt = now, updatedAt = now),
                    AccountEntity(UUID.randomUUID().toString(), shopId, "Nagad / নগদ এমএফএস", "NAGAD", 0L, createdAt = now, updatedAt = now),
                    AccountEntity(UUID.randomUUID().toString(), shopId, "Rocket / রকেট", "ROCKET", 0L, createdAt = now, updatedAt = now)
                )

                db.withTransaction {
                    shopDao.insertShop(shop)
                    shopDao.insertMember(
                        ShopMemberEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shopId,
                            userId = ownerUserId,
                            role = "OWNER",
                            createdAt = now
                        )
                    )
                    accountDao.insertAll(defaultAccounts)
                    auditDao.insertAuditLog(
                        AuditLogEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shopId,
                            actorUserId = ownerUserId,
                            action = "CREATE_SHOP",
                            entityType = "SHOP",
                            entityId = shopId,
                            summary = "Shop created: ${shop.shopName} (${shop.shopCode})",
                            createdAt = now
                        )
                    )
                }
                shop
            }
        }

    suspend fun updateShop(
        actorUserId: String,
        existing: ShopEntity,
        form: ShopFormData,
        ownerEmail: String? = null
    ): Result<ShopEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = form.shopName.trim()
            require(cleanName.isNotEmpty()) { "Shop name is required" }

            val now = DateTimeUtil.nowEpochMillis()
            val cleanOwnerEmail = ownerEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: existing.ownerEmail
            val updated = existing.copy(
                shopName = cleanName,
                logoPath = form.logoPath,
                ownerName = form.ownerName?.trim()?.takeIf { it.isNotEmpty() },
                primaryPhone = form.primaryPhone?.trim()?.takeIf { it.isNotEmpty() },
                altPhone = form.altPhone?.trim()?.takeIf { it.isNotEmpty() },
                address = form.address?.trim()?.takeIf { it.isNotEmpty() },
                email = form.email?.trim()?.takeIf { it.isNotEmpty() } ?: cleanOwnerEmail,
                ownerEmail = cleanOwnerEmail,
                ownerPhotoPath = form.ownerPhotoPath,
                signaturePath = form.signaturePath,
                category = form.category,
                customCategoryLabel = form.customCategoryLabel?.trim()?.takeIf { it.isNotEmpty() },
                receiptTemplate = if (existing.allowCustomReceipt) form.receiptTemplate.ifBlank { existing.receiptTemplate } else existing.receiptTemplate,
                termsAndConditions = form.termsAndConditions?.trim()?.takeIf { it.isNotEmpty() },
                footerMessage = form.footerMessage?.trim()?.takeIf { it.isNotEmpty() },
                businessDescription = form.businessDescription?.trim()?.takeIf { it.isNotEmpty() },
                updatedAt = now
            )

            db.withTransaction {
                shopDao.updateShop(updated)
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = updated.shopId,
                        actorUserId = actorUserId,
                        action = "UPDATE_SHOP",
                        entityType = "SHOP",
                        entityId = updated.shopId,
                        summary = "Shop profile updated: ${updated.shopName}",
                        createdAt = now
                    )
                )
            }
            updated
        }
    }

    suspend fun updateShopPermissions(
        actorUserId: String,
        shopId: String,
        status: String,
        allowCustomReceipt: Boolean,
        maxProductsLimit: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = DateTimeUtil.nowEpochMillis()
            val safeLimit = maxProductsLimit.coerceIn(10, 100_000)
            db.withTransaction {
                shopDao.updateShopPermissions(shopId, status, allowCustomReceipt, safeLimit, now)
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        actorUserId = actorUserId,
                        action = "SUPER_ADMIN_SHOP_POLICY",
                        entityType = "SHOP",
                        entityId = shopId,
                        summary = "Access=$status, CustomReceipt=$allowCustomReceipt, MaxProducts=$safeLimit",
                        createdAt = now
                    )
                )
            }
        }
    }

    suspend fun adjustAccountBalance(
        actorUserId: String,
        shopId: String,
        account: AccountEntity,
        newBalancePaisa: Long,
        note: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = DateTimeUtil.nowEpochMillis()
            val diff = newBalancePaisa - account.balancePaisa
            db.withTransaction {
                accountDao.updateBalance(shopId, account.id, newBalancePaisa, now)
                accountDao.insertAccountTransaction(
                    AccountTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        accountId = account.id,
                        txnType = "ADJUST",
                        amountPaisa = diff,
                        balanceAfterPaisa = newBalancePaisa,
                        note = note.trim().ifEmpty { "Opening / manual adjustment" },
                        createdAt = now
                    )
                )
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        actorUserId = actorUserId,
                        action = "ACCOUNT_ADJUST",
                        entityType = "ACCOUNT",
                        entityId = account.id,
                        summary = "${account.name} adjusted",
                        createdAt = now
                    )
                )
            }
        }
    }

    fun captureSnapshot(shop: ShopEntity): ShopSnapshot = ShopSnapshot(
        shopId = shop.shopId,
        shopCode = shop.shopCode,
        shopName = shop.shopName,
        logoPath = shop.logoPath,
        ownerName = shop.ownerName,
        primaryPhone = shop.primaryPhone,
        altPhone = shop.altPhone,
        address = shop.address,
        email = shop.email,
        signaturePath = shop.signaturePath,
        footerMessage = shop.footerMessage,
        currencySymbol = shop.currencySymbol,
        capturedAt = DateTimeUtil.nowEpochMillis()
    )
}
