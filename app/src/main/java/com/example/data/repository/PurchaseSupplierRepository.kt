package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.util.DateTimeUtil
import com.example.data.local.AccountDao
import com.example.data.local.AccountTransactionEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.FinanceDao
import com.example.data.local.InventoryMovementEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.ProductDao
import com.example.data.local.PurchaseEntity
import com.example.data.local.PurchaseItemEntity
import com.example.data.local.SalesDao
import com.example.data.local.ShopEntity
import com.example.data.local.SmartHisabDatabase
import com.example.data.local.StatsAndAuditDao
import com.example.data.local.SupplierDao
import com.example.data.local.SupplierEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class PurchaseSupplierRepository(
    private val db: SmartHisabDatabase,
    private val supplierDao: SupplierDao,
    private val productDao: ProductDao,
    private val salesDao: SalesDao,
    private val accountDao: AccountDao,
    private val financeDao: FinanceDao,
    private val auditDao: StatsAndAuditDao
) {
    fun observeSuppliers(shopId: String): Flow<List<SupplierEntity>> = supplierDao.observeSuppliers(shopId)
    fun observePurchases(shopId: String): Flow<List<PurchaseEntity>> = supplierDao.observePurchases(shopId)

    suspend fun addSupplier(
        shopId: String,
        actorUserId: String,
        name: String,
        phone: String,
        address: String,
        notes: String
    ): Result<SupplierEntity> = withContext(Dispatchers.IO) {
        runCatching {
            require(name.isNotBlank()) { "Supplier name required" }
            val now = DateTimeUtil.nowEpochMillis()
            var saved: SupplierEntity? = null
            db.withTransaction {
                val seq = supplierDao.countSuppliers(shopId) + 1
                val entity = SupplierEntity(
                    id = UUID.randomUUID().toString(),
                    shopId = shopId,
                    supplierCode = "SUP-${seq.toString().padStart(3, '0')}",
                    name = name.trim(),
                    phoneNumber = phone.trim().takeIf { it.isNotEmpty() },
                    address = address.trim().takeIf { it.isNotEmpty() },
                    notes = notes.trim().takeIf { it.isNotEmpty() },
                    createdAt = now,
                    updatedAt = now
                )
                supplierDao.insert(entity)
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        actorUserId = actorUserId,
                        action = "CREATE_SUPPLIER",
                        entityType = "SUPPLIER",
                        entityId = entity.id,
                        summary = "Added supplier: ${entity.name}",
                        createdAt = now
                    )
                )
                saved = entity
            }
            saved!!
        }
    }

    suspend fun recordPurchase(
        shop: ShopEntity,
        actorUserId: String,
        supplier: SupplierEntity?,
        productId: String?,
        productName: String,
        qtyMilli: Long,
        unitPricePaisa: Long,
        paidPaisa: Long,
        method: String
    ): Result<PurchaseEntity> = withContext(Dispatchers.IO) {
        runCatching {
            require(productName.isNotBlank() && qtyMilli > 0L) { "Invalid purchase item" }
            val totalPaisa = (qtyMilli * unitPricePaisa) / 1000L
            val payablePaisa = (totalPaisa - paidPaisa).coerceAtLeast(0L)
            val now = DateTimeUtil.nowEpochMillis()
            var saved: PurchaseEntity? = null

            db.withTransaction {
                val seq = supplierDao.countPurchases(shop.shopId) + 1
                val purNo = "PUR-${DateTimeUtil.todayDateIso().take(4)}-${seq.toString().padStart(4, '0')}"
                val purchase = PurchaseEntity(
                    id = UUID.randomUUID().toString(),
                    shopId = shop.shopId,
                    supplierId = supplier?.id,
                    receiptNumber = purNo,
                    totalPaisa = totalPaisa,
                    paidPaisa = paidPaisa,
                    payablePaisa = payablePaisa,
                    createdAt = now
                )
                supplierDao.insertPurchase(purchase)
                supplierDao.insertPurchaseItems(
                    listOf(
                        PurchaseItemEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shop.shopId,
                            purchaseId = purchase.id,
                            productId = productId,
                            productName = productName.trim(),
                            qtyMilli = qtyMilli,
                            unitPricePaisa = unitPricePaisa,
                            totalPaisa = totalPaisa
                        )
                    )
                )
                if (productId != null && shop.inventoryEnabled) {
                    productDao.adjustStock(shop.shopId, productId, qtyMilli, now)
                    productDao.insertMovement(
                        InventoryMovementEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shop.shopId,
                            productId = productId,
                            movementType = "IN",
                            qtyMilli = qtyMilli,
                            refId = purchase.id,
                            note = purNo,
                            createdAt = now
                        )
                    )
                }
                if (supplier != null && payablePaisa > 0L) {
                    supplierDao.adjustPayable(shop.shopId, supplier.id, payablePaisa, now)
                }
                if (paidPaisa > 0L) {
                    val acct = financeDao.getFirstAccountByType(shop.shopId, method)
                        ?: financeDao.getFirstAccountByType(shop.shopId, "CASH")
                    if (acct != null) {
                        val newBal = acct.balancePaisa - paidPaisa
                        accountDao.updateBalance(shop.shopId, acct.id, newBal, now)
                        accountDao.insertAccountTransaction(
                            AccountTransactionEntity(
                                id = UUID.randomUUID().toString(),
                                shopId = shop.shopId,
                                accountId = acct.id,
                                txnType = "EXPENSE",
                                amountPaisa = -paidPaisa,
                                balanceAfterPaisa = newBal,
                                note = purNo,
                                createdAt = now
                            )
                        )
                    }
                    salesDao.insertPayment(
                        PaymentEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shop.shopId,
                            supplierId = supplier?.id,
                            purchaseId = purchase.id,
                            accountId = acct?.id,
                            amountPaisa = paidPaisa,
                            method = method,
                            paymentType = "SUPPLIER_PAYMENT",
                            note = purNo,
                            createdAt = now
                        )
                    )
                }
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shop.shopId,
                        actorUserId = actorUserId,
                        action = "CREATE_PURCHASE",
                        entityType = "PURCHASE",
                        entityId = purchase.id,
                        summary = "$purNo: $productName",
                        createdAt = now
                    )
                )
                saved = purchase
            }
            saved!!
        }
    }

    suspend fun paySupplier(
        shop: ShopEntity,
        actorUserId: String,
        supplier: SupplierEntity,
        amountPaisa: Long,
        method: String,
        note: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(amountPaisa > 0L) { "Amount must be positive" }
            val now = DateTimeUtil.nowEpochMillis()
            db.withTransaction {
                supplierDao.adjustPayable(shop.shopId, supplier.id, -amountPaisa, now)
                val acct = financeDao.getFirstAccountByType(shop.shopId, method)
                    ?: financeDao.getFirstAccountByType(shop.shopId, "CASH")
                if (acct != null) {
                    val newBal = acct.balancePaisa - amountPaisa
                    accountDao.updateBalance(shop.shopId, acct.id, newBal, now)
                    accountDao.insertAccountTransaction(
                        AccountTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shop.shopId,
                            accountId = acct.id,
                            txnType = "EXPENSE",
                            amountPaisa = -amountPaisa,
                            balanceAfterPaisa = newBal,
                            note = "Supplier payment: ${supplier.name}",
                            createdAt = now
                        )
                    )
                }
                salesDao.insertPayment(
                    PaymentEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shop.shopId,
                        supplierId = supplier.id,
                        accountId = acct?.id,
                        amountPaisa = amountPaisa,
                        method = method,
                        paymentType = "SUPPLIER_PAYMENT",
                        note = note.trim().ifEmpty { supplier.supplierCode },
                        createdAt = now
                    )
                )
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shop.shopId,
                        actorUserId = actorUserId,
                        action = "SUPPLIER_PAYMENT",
                        entityType = "SUPPLIER",
                        entityId = supplier.id,
                        summary = "Paid ${supplier.name} via $method",
                        createdAt = now
                    )
                )
            }
        }
    }
}
