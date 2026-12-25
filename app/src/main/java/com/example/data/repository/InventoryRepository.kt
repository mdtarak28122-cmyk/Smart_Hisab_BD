package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.util.DateTimeUtil
import com.example.data.local.AuditLogEntity
import com.example.data.local.InventoryMovementEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ProductDao
import com.example.data.local.ProductEntity
import com.example.data.local.SmartHisabDatabase
import com.example.data.local.StatsAndAuditDao
import com.example.data.local.FinanceDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

data class ProductFormData(
    val name: String,
    val productCode: String = "",
    val barcode: String = "",
    val category: String = "",
    val purchasePricePaisa: Long = 0L,
    val sellingPricePaisa: Long = 0L,
    val stockQtyMilli: Long = 0L,
    val unit: String = "PCS",
    val minStockAlertMilli: Long = 5000L,
    val imagePath: String? = null
)

class InventoryRepository(
    private val db: SmartHisabDatabase,
    private val productDao: ProductDao,
    private val financeDao: FinanceDao,
    private val auditDao: StatsAndAuditDao
) {
    fun observeProducts(shopId: String): Flow<List<ProductEntity>> = productDao.observeProducts(shopId)

    fun observeLowStock(shopId: String): Flow<List<ProductEntity>> = productDao.observeLowStockProducts(shopId)

    suspend fun saveProduct(
        shopId: String,
        actorUserId: String,
        form: ProductFormData,
        existing: ProductEntity? = null
    ): Result<ProductEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = form.name.trim()
            require(cleanName.isNotEmpty()) { "Product name is required" }
            val now = DateTimeUtil.nowEpochMillis()
            val entity = if (existing == null) {
                ProductEntity(
                    id = UUID.randomUUID().toString(),
                    shopId = shopId,
                    name = cleanName,
                    productCode = form.productCode.trim().takeIf { it.isNotEmpty() },
                    barcode = form.barcode.trim().takeIf { it.isNotEmpty() },
                    categoryId = form.category.trim().takeIf { it.isNotEmpty() },
                    purchasePricePaisa = form.purchasePricePaisa.coerceAtLeast(0L),
                    sellingPricePaisa = form.sellingPricePaisa.coerceAtLeast(0L),
                    stockQtyMilli = form.stockQtyMilli,
                    unit = form.unit.ifBlank { "PCS" },
                    minStockAlertMilli = form.minStockAlertMilli.coerceAtLeast(0L),
                    imagePath = form.imagePath,
                    createdAt = now,
                    updatedAt = now
                )
            } else {
                existing.copy(
                    name = cleanName,
                    productCode = form.productCode.trim().takeIf { it.isNotEmpty() },
                    barcode = form.barcode.trim().takeIf { it.isNotEmpty() },
                    categoryId = form.category.trim().takeIf { it.isNotEmpty() },
                    purchasePricePaisa = form.purchasePricePaisa.coerceAtLeast(0L),
                    sellingPricePaisa = form.sellingPricePaisa.coerceAtLeast(0L),
                    stockQtyMilli = form.stockQtyMilli,
                    unit = form.unit.ifBlank { "PCS" },
                    minStockAlertMilli = form.minStockAlertMilli.coerceAtLeast(0L),
                    imagePath = form.imagePath,
                    updatedAt = now
                )
            }

            db.withTransaction {
                if (existing == null) {
                    productDao.insert(entity)
                    if (entity.stockQtyMilli > 0L) {
                        productDao.insertMovement(
                            InventoryMovementEntity(
                                id = UUID.randomUUID().toString(),
                                shopId = shopId,
                                productId = entity.id,
                                movementType = "IN",
                                qtyMilli = entity.stockQtyMilli,
                                note = "Initial stock",
                                createdAt = now
                            )
                        )
                    }
                } else {
                    productDao.update(entity)
                }
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        actorUserId = actorUserId,
                        action = if (existing == null) "CREATE_PRODUCT" else "UPDATE_PRODUCT",
                        entityType = "PRODUCT",
                        entityId = entity.id,
                        summary = "${entity.name} (${entity.unit})",
                        createdAt = now
                    )
                )
            }
            entity
        }
    }

    suspend fun adjustStock(
        shopId: String,
        actorUserId: String,
        product: ProductEntity,
        deltaMilli: Long,
        movementType: String,
        note: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = DateTimeUtil.nowEpochMillis()
            db.withTransaction {
                productDao.adjustStock(shopId, product.id, deltaMilli, now)
                productDao.insertMovement(
                    InventoryMovementEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        productId = product.id,
                        movementType = movementType,
                        qtyMilli = deltaMilli,
                        note = note.trim().ifEmpty { movementType },
                        createdAt = now
                    )
                )
                val newQty = product.stockQtyMilli + deltaMilli
                if (newQty <= product.minStockAlertMilli) {
                    financeDao.insertNotification(
                        NotificationEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shopId,
                            title = "Low Stock: ${product.name}",
                            message = "Remaining stock: ${newQty / 1000.0} ${product.unit}",
                            type = "LOW_STOCK",
                            createdAt = now
                        )
                    )
                }
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        actorUserId = actorUserId,
                        action = "STOCK_$movementType",
                        entityType = "PRODUCT",
                        entityId = product.id,
                        summary = "${product.name}: $movementType (${deltaMilli / 1000.0} ${product.unit})",
                        createdAt = now
                    )
                )
            }
        }
    }

    suspend fun archiveProduct(shopId: String, actorUserId: String, product: ProductEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val now = DateTimeUtil.nowEpochMillis()
                db.withTransaction {
                    productDao.archive(shopId, product.id, now)
                    auditDao.insertAuditLog(
                        AuditLogEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shopId,
                            actorUserId = actorUserId,
                            action = "ARCHIVE_PRODUCT",
                            entityType = "PRODUCT",
                            entityId = product.id,
                            summary = "Archived product: ${product.name}",
                            createdAt = now
                        )
                    )
                }
            }
        }
}
