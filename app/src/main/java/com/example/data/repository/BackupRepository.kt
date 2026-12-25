package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.core.util.DateTimeUtil
import com.example.data.local.AccountDao
import com.example.data.local.AuditLogEntity
import com.example.data.local.BackupRecordEntity
import com.example.data.local.CustomerDao
import com.example.data.local.ShopDao
import com.example.data.local.SmartHisabDatabase
import com.example.data.local.StatsAndAuditDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class BackupRepository(
    private val shopDao: ShopDao,
    private val customerDao: CustomerDao,
    private val accountDao: AccountDao,
    private val statsDao: StatsAndAuditDao
) {
    fun observeBackups(shopId: String): Flow<List<BackupRecordEntity>> = statsDao.observeBackups(shopId)

    suspend fun getAppTableCount(): Int = withContext(Dispatchers.IO) {
        statsDao.countAppTables().coerceAtLeast(SmartHisabDatabase.ALL_24_TABLE_NAMES.size)
    }

    suspend fun exportShopBackupJson(
        context: Context,
        shopId: String,
        actorUserId: String,
        targetUri: Uri,
        accountEmail: String? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val shop = shopDao.getById(shopId) ?: error("Active shop not found")
            val customers = customerDao.getCustomersOnce(shopId)
            val accounts = accountDao.getAccountsOnce(shopId)

            val root = JSONObject().apply {
                put("app", "Smart Hisab BD")
                put("schemaVersion", 2)
                put("accountEmail", accountEmail ?: shop.ownerEmail ?: shop.email ?: JSONObject.NULL)
                put("timezone", DateTimeUtil.DHAKA_TIMEZONE_ID)
                put("exportedAt", DateTimeUtil.nowEpochMillis())
                put("tablesDefined", JSONArray(SmartHisabDatabase.ALL_24_TABLE_NAMES))
                put("shop", JSONObject().apply {
                    put("shopId", shop.shopId)
                    put("shopCode", shop.shopCode)
                    put("shopName", shop.shopName)
                    put("ownerName", shop.ownerName ?: JSONObject.NULL)
                    put("ownerEmail", shop.ownerEmail ?: accountEmail ?: JSONObject.NULL)
                    put("primaryPhone", shop.primaryPhone ?: JSONObject.NULL)
                    put("altPhone", shop.altPhone ?: JSONObject.NULL)
                    put("address", shop.address ?: JSONObject.NULL)
                    put("email", shop.email ?: JSONObject.NULL)
                    put("category", shop.category)
                    put("footerMessage", shop.footerMessage ?: JSONObject.NULL)
                    put("currency", shop.currency)
                })
                put("customers", JSONArray().apply {
                    customers.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("customerCode", c.customerCode)
                            put("name", c.name ?: JSONObject.NULL)
                            put("mobileNumber", c.mobileNumber ?: JSONObject.NULL)
                            put("nidNumber", c.nidNumber ?: JSONObject.NULL)
                            put("address", c.address ?: JSONObject.NULL)
                            put("notes", c.notes ?: JSONObject.NULL)
                            put("totalPurchasesPaisa", c.totalPurchasesPaisa)
                            put("totalPaidPaisa", c.totalPaidPaisa)
                            put("currentDuePaisa", c.currentDuePaisa)
                        })
                    }
                })
                put("accounts", JSONArray().apply {
                    accounts.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("name", a.name)
                            put("accountType", a.accountType)
                            put("balancePaisa", a.balancePaisa)
                        })
                    }
                })
            }

            val outputStream = context.contentResolver.openOutputStream(targetUri)
                ?: error("Cannot write backup file")
            outputStream.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
                out.flush()
            }

            val recordCount = 1 + customers.size + accounts.size
            val now = DateTimeUtil.nowEpochMillis()
            statsDao.insertBackup(
                BackupRecordEntity(
                    id = UUID.randomUUID().toString(),
                    shopId = shopId,
                    backupType = "MANUAL_JSON",
                    recordCount = recordCount,
                    fileUri = targetUri.toString(),
                    status = "COMPLETED",
                    createdAt = now
                )
            )
            statsDao.insertAuditLog(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    shopId = shopId,
                    actorUserId = actorUserId,
                    action = "BACKUP_EXPORT",
                    entityType = "BACKUP",
                    summary = "Exported JSON backup ($recordCount records)",
                    createdAt = now
                )
            )
            recordCount
        }
    }
}
