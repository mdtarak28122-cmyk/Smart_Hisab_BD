package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.pdf.CustomerStatementData
import com.example.core.pdf.StatementLine
import com.example.core.util.DateTimeUtil
import com.example.data.local.AccountDao
import com.example.data.local.AccountTransactionEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerDao
import com.example.data.local.CustomerEntity
import com.example.data.local.FinanceDao
import com.example.data.local.InventoryMovementEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.ProductDao
import com.example.data.local.ReceiptEntity
import com.example.data.local.ReturnEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SaleItemEntity
import com.example.data.local.SalesDao
import com.example.data.local.ShopEntity
import com.example.data.local.SmartHisabDatabase
import com.example.data.local.StatsAndAuditDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class DraftSaleItem(
    val localId: String = UUID.randomUUID().toString(),
    val productId: String? = null,
    val productName: String,
    val qtyMilli: Long = 1000L,
    val unit: String = "PCS",
    val unitPricePaisa: Long = 0L,
    val discountPaisa: Long = 0L,
    val description: String = ""
) {
    val lineTotalPaisa: Long
        get() = (((qtyMilli * unitPricePaisa) + 500L) / 1000L - discountPaisa).coerceAtLeast(0L)
}

data class DraftPaymentSplit(
    val localId: String = UUID.randomUUID().toString(),
    val method: String, // CASH, BKASH, NAGAD, ROCKET, BANK, CARD, OTHER
    val amountPaisa: Long
)

class SalesRepository(
    private val db: SmartHisabDatabase,
    private val salesDao: SalesDao,
    private val productDao: ProductDao,
    private val customerDao: CustomerDao,
    private val accountDao: AccountDao,
    private val financeDao: FinanceDao,
    private val auditDao: StatsAndAuditDao
) {
    fun observeSales(shopId: String): Flow<List<SaleEntity>> = salesDao.observeSales(shopId)
    fun observeReceipts(shopId: String): Flow<List<ReceiptEntity>> = salesDao.observeReceipts(shopId)
    fun observePayments(shopId: String): Flow<List<PaymentEntity>> = salesDao.observePayments(shopId)
    fun observeReturns(shopId: String): Flow<List<ReturnEntity>> = salesDao.observeReturns(shopId)
    fun observeSalesForCustomer(shopId: String, customerId: String): Flow<List<SaleEntity>> =
        salesDao.observeSalesForCustomer(shopId, customerId)
    fun observePaymentsForCustomer(shopId: String, customerId: String): Flow<List<PaymentEntity>> =
        salesDao.observePaymentsForCustomer(shopId, customerId)

    suspend fun getReceiptBySaleId(shopId: String, saleId: String): ReceiptEntity? =
        withContext(Dispatchers.IO) { salesDao.getReceiptBySaleId(shopId, saleId) }

    suspend fun getReceiptByPaymentId(shopId: String, paymentId: String): ReceiptEntity? =
        withContext(Dispatchers.IO) { salesDao.getReceiptByPaymentId(shopId, paymentId) }

    suspend fun createSaleAtomic(
        shop: ShopEntity,
        actorUserId: String,
        customer: CustomerEntity?,
        items: List<DraftSaleItem>,
        overallDiscountPaisa: Long,
        chargesPaisa: Long,
        payments: List<DraftPaymentSplit>,
        notes: String
    ): Result<ReceiptEntity> = withContext(Dispatchers.IO) {
        runCatching {
            require(items.isNotEmpty()) { "Add at least one item" }
            val subtotal = items.sumOf { it.lineTotalPaisa }
            val grandTotal = (subtotal - overallDiscountPaisa + chargesPaisa).coerceAtLeast(0L)
            val tenderedTotal = payments.sumOf { it.amountPaisa }.coerceAtLeast(0L)
            val appliedPaidTotal = tenderedTotal.coerceAtMost(grandTotal)
            val changeReturn = (tenderedTotal - grandTotal).coerceAtLeast(0L)
            val due = (grandTotal - appliedPaidTotal).coerceAtLeast(0L)
            if (due > 0L) {
                require(customer != null) { "Select a customer for due/credit sales" }
            }
            val paymentStatus = when {
                due == 0L -> "PAID"
                appliedPaidTotal > 0L -> "PARTIALLY_PAID"
                else -> "UNPAID"
            }

            val now = DateTimeUtil.nowEpochMillis()
            val saleId = UUID.randomUUID().toString()
            var createdReceipt: ReceiptEntity? = null

            db.withTransaction {
                val seq = salesDao.countSales(shop.shopId) + 1
                val year = DateTimeUtil.todayDateIso().take(4)
                val receiptNumber = "REC-$year-${seq.toString().padStart(4, '0')}"

                val sale = SaleEntity(
                    id = saleId,
                    shopId = shop.shopId,
                    receiptNumber = receiptNumber,
                    customerId = customer?.id,
                    subtotalPaisa = subtotal,
                    discountPaisa = overallDiscountPaisa,
                    chargesPaisa = chargesPaisa,
                    grandTotalPaisa = grandTotal,
                    paidPaisa = appliedPaidTotal,
                    duePaisa = due,
                    paymentStatus = paymentStatus,
                    status = "ACTIVE",
                    notes = notes.trim().takeIf { it.isNotEmpty() },
                    saleDate = DateTimeUtil.todayDateIso(),
                    createdAt = now,
                    updatedAt = now
                )
                salesDao.insertSale(sale)

                val itemEntities = items.map { d ->
                    SaleItemEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shop.shopId,
                        saleId = saleId,
                        productId = d.productId,
                        productName = d.productName.trim(),
                        qtyMilli = d.qtyMilli,
                        unit = d.unit,
                        unitPricePaisa = d.unitPricePaisa,
                        discountPaisa = d.discountPaisa,
                        totalPaisa = d.lineTotalPaisa,
                        description = d.description.trim().takeIf { it.isNotEmpty() }
                    )
                }
                salesDao.insertSaleItems(itemEntities)

                // Inventory deduction when enabled & linked to saved physical product (skip SERVICE items)
                if (shop.inventoryEnabled) {
                    items.forEach { d ->
                        val pid = d.productId ?: return@forEach
                        val prod = productDao.getById(shop.shopId, pid)
                        if (prod != null && prod.categoryId == "SERVICE") return@forEach
                        productDao.adjustStock(shop.shopId, pid, -d.qtyMilli, now)
                        productDao.insertMovement(
                            InventoryMovementEntity(
                                id = UUID.randomUUID().toString(),
                                shopId = shop.shopId,
                                productId = pid,
                                movementType = "OUT",
                                qtyMilli = -d.qtyMilli,
                                refId = saleId,
                                note = receiptNumber,
                                createdAt = now
                            )
                        )
                    }
                }

                // Multi-payment splits + account credits (applied amount only, net of change returned)
                val paymentJsonArray = JSONArray()
                var remainingToApply = grandTotal
                payments.filter { it.amountPaisa > 0L }.forEach { split ->
                    val netApplied = split.amountPaisa.coerceAtMost(remainingToApply).coerceAtLeast(0L)
                    remainingToApply -= netApplied
                    val acctType = when (split.method) {
                        "CARD" -> "BANK"
                        "OTHER" -> "CASH"
                        else -> split.method
                    }
                    val account = financeDao.getFirstAccountByType(shop.shopId, acctType)
                        ?: financeDao.getFirstAccountByType(shop.shopId, "CASH")
                    if (netApplied > 0L) {
                        salesDao.insertPayment(
                            PaymentEntity(
                                id = UUID.randomUUID().toString(),
                                shopId = shop.shopId,
                                customerId = customer?.id,
                                saleId = saleId,
                                accountId = account?.id,
                                amountPaisa = netApplied,
                                method = split.method,
                                paymentType = "SALE",
                                note = receiptNumber,
                                createdAt = now
                            )
                        )
                        if (account != null) {
                            val newBal = account.balancePaisa + netApplied
                            accountDao.updateBalance(shop.shopId, account.id, newBal, now)
                            accountDao.insertAccountTransaction(
                                AccountTransactionEntity(
                                    id = UUID.randomUUID().toString(),
                                    shopId = shop.shopId,
                                    accountId = account.id,
                                    txnType = "SALE",
                                    amountPaisa = netApplied,
                                    balanceAfterPaisa = newBal,
                                    note = receiptNumber,
                                    createdAt = now
                                )
                            )
                        }
                    }
                    paymentJsonArray.put(JSONObject().apply {
                        put("method", split.method)
                        put("amountPaisa", split.amountPaisa)
                    })
                }

                // Update customer totals atomically
                if (customer != null) {
                    salesDao.updateCustomerBalances(
                        shopId = shop.shopId,
                        customerId = customer.id,
                        purchaseDelta = grandTotal,
                        paidDelta = appliedPaidTotal,
                        dueDelta = due,
                        txnDelta = 1,
                        lastTxnAt = now,
                        updatedAt = now
                    )
                    if (due > 0L) {
                        financeDao.insertNotification(
                            NotificationEntity(
                                id = UUID.randomUUID().toString(),
                                shopId = shop.shopId,
                                title = "Due Added: ${customer.name ?: customer.customerCode}",
                                message = "$receiptNumber • Remaining due recorded",
                                type = "DUE_REMINDER",
                                createdAt = now
                            )
                        )
                    }
                }

                // Immutable Receipt Snapshot
                val shopSnapshot = buildShopSnapshotJson(shop)
                val customerSnapshot = JSONObject().apply {
                    put("id", customer?.id ?: "")
                    put("customerCode", customer?.customerCode ?: "WALK-IN")
                    put("name", customer?.name ?: "Walk-in Customer")
                    put("mobile", customer?.mobileNumber ?: "")
                }.toString()
                val payload = JSONObject().apply {
                    put("type", "SALE")
                    put("receiptNumber", receiptNumber)
                    put("subtotalPaisa", subtotal)
                    put("discountPaisa", overallDiscountPaisa)
                    put("chargesPaisa", chargesPaisa)
                    put("grandTotalPaisa", grandTotal)
                    put("tenderedPaisa", tenderedTotal)
                    put("paidPaisa", appliedPaidTotal)
                    put("changeReturnPaisa", changeReturn)
                    put("duePaisa", due)
                    put("paymentStatus", paymentStatus)
                    put("notes", notes.trim())
                    put("payments", paymentJsonArray)
                    put("items", JSONArray().apply {
                        itemEntities.forEach { itEntity ->
                            put(JSONObject().apply {
                                put("productName", itEntity.productName)
                                put("qtyMilli", itEntity.qtyMilli)
                                put("unit", itEntity.unit)
                                put("unitPricePaisa", itEntity.unitPricePaisa)
                                put("totalPaisa", itEntity.totalPaisa)
                                put("description", itEntity.description ?: "")
                            })
                        }
                    })
                }.toString()

                val receipt = ReceiptEntity(
                    id = UUID.randomUUID().toString(),
                    shopId = shop.shopId,
                    receiptNumber = receiptNumber,
                    saleId = saleId,
                    shopSnapshotJson = shopSnapshot,
                    customerSnapshotJson = customerSnapshot,
                    payloadJson = payload,
                    format = "A4",
                    createdAt = now
                )
                salesDao.insertReceipt(receipt)
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shop.shopId,
                        actorUserId = actorUserId,
                        action = "CREATE_SALE",
                        entityType = "SALE",
                        entityId = saleId,
                        summary = "$receiptNumber ($paymentStatus)",
                        createdAt = now
                    )
                )
                createdReceipt = receipt
            }
            createdReceipt!!
        }
    }

    suspend fun receiveDuePaymentAtomic(
        shop: ShopEntity,
        actorUserId: String,
        customer: CustomerEntity,
        amountPaisa: Long,
        method: String,
        note: String
    ): Result<ReceiptEntity> = withContext(Dispatchers.IO) {
        runCatching {
            require(amountPaisa > 0L) { "Amount must be greater than zero" }
            val now = DateTimeUtil.nowEpochMillis()
            val paymentId = UUID.randomUUID().toString()
            var createdReceipt: ReceiptEntity? = null

            db.withTransaction {
                val freshCustomer = customerDao.getById(shop.shopId, customer.id) ?: customer
                val remainingDue = (freshCustomer.currentDuePaisa - amountPaisa).coerceAtLeast(0L)
                val acctType = if (method == "CARD") "BANK" else if (method == "OTHER") "CASH" else method
                val account = financeDao.getFirstAccountByType(shop.shopId, acctType)
                    ?: financeDao.getFirstAccountByType(shop.shopId, "CASH")

                val seq = salesDao.countSales(shop.shopId) + 1
                val receiptNumber = "PAY-${DateTimeUtil.todayDateIso().take(4)}-${UUID.randomUUID().toString().take(4).uppercase()}-$seq"

                salesDao.insertPayment(
                    PaymentEntity(
                        id = paymentId,
                        shopId = shop.shopId,
                        customerId = freshCustomer.id,
                        accountId = account?.id,
                        amountPaisa = amountPaisa,
                        method = method,
                        paymentType = "DUE_COLLECTION",
                        note = note.trim().ifEmpty { receiptNumber },
                        createdAt = now
                    )
                )

                // Never treat due collection as a new sale (purchaseDelta = 0)
                salesDao.updateCustomerBalances(
                    shopId = shop.shopId,
                    customerId = freshCustomer.id,
                    purchaseDelta = 0L,
                    paidDelta = amountPaisa,
                    dueDelta = -amountPaisa,
                    txnDelta = 1,
                    lastTxnAt = now,
                    updatedAt = now
                )

                if (account != null) {
                    val newBal = account.balancePaisa + amountPaisa
                    accountDao.updateBalance(shop.shopId, account.id, newBal, now)
                    accountDao.insertAccountTransaction(
                        AccountTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shop.shopId,
                            accountId = account.id,
                            txnType = "SALE",
                            amountPaisa = amountPaisa,
                            balanceAfterPaisa = newBal,
                            note = "Due payment: ${freshCustomer.customerCode}",
                            createdAt = now
                        )
                    )
                }

                val payload = JSONObject().apply {
                    put("type", "PAYMENT")
                    put("receiptNumber", receiptNumber)
                    put("amountPaisa", amountPaisa)
                    put("method", method)
                    put("remainingDuePaisa", remainingDue)
                    put("paymentStatus", if (remainingDue == 0L) "PAID" else "PARTIALLY_PAID")
                }.toString()

                val receipt = ReceiptEntity(
                    id = UUID.randomUUID().toString(),
                    shopId = shop.shopId,
                    receiptNumber = receiptNumber,
                    paymentId = paymentId,
                    shopSnapshotJson = buildShopSnapshotJson(shop),
                    customerSnapshotJson = JSONObject().apply {
                        put("id", freshCustomer.id)
                        put("customerCode", freshCustomer.customerCode)
                        put("name", freshCustomer.name ?: freshCustomer.customerCode)
                        put("mobile", freshCustomer.mobileNumber ?: "")
                    }.toString(),
                    payloadJson = payload,
                    format = "A5",
                    createdAt = now
                )
                salesDao.insertReceipt(receipt)
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shop.shopId,
                        actorUserId = actorUserId,
                        action = "DUE_COLLECTION",
                        entityType = "PAYMENT",
                        entityId = paymentId,
                        summary = "Collected due from ${freshCustomer.customerCode} via $method",
                        createdAt = now
                    )
                )
                createdReceipt = receipt
            }
            createdReceipt!!
        }
    }

    suspend fun cancelSaleWithReversal(
        shop: ShopEntity,
        actorUserId: String,
        saleId: String,
        reason: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanReason = reason.trim().ifEmpty { "Sale cancelled by admin" }
            val now = DateTimeUtil.nowEpochMillis()
            db.withTransaction {
                val sale = salesDao.getSaleById(shop.shopId, saleId) ?: error("Sale not found")
                require(sale.status == "ACTIVE") { "Sale is already reversed" }
                val items = salesDao.getItemsForSale(shop.shopId, saleId)
                val payments = salesDao.getPaymentsForSale(shop.shopId, saleId)

                salesDao.updateSaleStatus(shop.shopId, saleId, "CANCELLED", now)

                if (shop.inventoryEnabled) {
                    items.forEach { item ->
                        val pid = item.productId ?: return@forEach
                        productDao.adjustStock(shop.shopId, pid, item.qtyMilli, now)
                        productDao.insertMovement(
                            InventoryMovementEntity(
                                id = UUID.randomUUID().toString(),
                                shopId = shop.shopId,
                                productId = pid,
                                movementType = "RETURN",
                                qtyMilli = item.qtyMilli,
                                refId = saleId,
                                note = "Cancelled ${sale.receiptNumber}",
                                createdAt = now
                            )
                        )
                    }
                }

                payments.forEach { p ->
                    val acctId = p.accountId ?: return@forEach
                    val acct = financeDao.getAccountById(shop.shopId, acctId) ?: return@forEach
                    val newBal = acct.balancePaisa - p.amountPaisa
                    accountDao.updateBalance(shop.shopId, acctId, newBal, now)
                    accountDao.insertAccountTransaction(
                        AccountTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shop.shopId,
                            accountId = acctId,
                            txnType = "ADJUST",
                            amountPaisa = -p.amountPaisa,
                            balanceAfterPaisa = newBal,
                            note = "Reversal ${sale.receiptNumber}",
                            createdAt = now
                        )
                    )
                }

                sale.customerId?.let { cid ->
                    salesDao.updateCustomerBalances(
                        shopId = shop.shopId,
                        customerId = cid,
                        purchaseDelta = -sale.grandTotalPaisa,
                        paidDelta = -sale.paidPaisa,
                        dueDelta = -sale.duePaisa,
                        txnDelta = 0,
                        lastTxnAt = now,
                        updatedAt = now
                    )
                }

                salesDao.insertReturn(
                    ReturnEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shop.shopId,
                        saleId = saleId,
                        returnType = "FULL_SALE",
                        amountPaisa = sale.grandTotalPaisa,
                        reason = cleanReason,
                        approvedBy = actorUserId,
                        createdAt = now
                    )
                )

                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shop.shopId,
                        actorUserId = actorUserId,
                        action = "CANCEL_SALE",
                        entityType = "SALE",
                        entityId = saleId,
                        summary = "${sale.receiptNumber} reversed: $cleanReason",
                        createdAt = now
                    )
                )
            }
        }
    }

    suspend fun buildCustomerStatement(
        shop: ShopEntity,
        customer: CustomerEntity,
        startMillis: Long,
        endMillis: Long
    ): CustomerStatementData = withContext(Dispatchers.IO) {
        val beforeSales = salesDao.getSalesForCustomerBefore(shop.shopId, customer.id, startMillis)
        val beforePays = salesDao.getPaymentsForCustomerBefore(shop.shopId, customer.id, startMillis)
        val openingDue = beforeSales.sumOf { it.grandTotalPaisa } - beforePays.sumOf { it.amountPaisa }

        val rangeSales = salesDao.getSalesForCustomerInRange(shop.shopId, customer.id, startMillis, endMillis)
            .filter { it.status == "ACTIVE" }
        val rangePays = salesDao.getPaymentsForCustomerInRange(shop.shopId, customer.id, startMillis, endMillis)

        data class Event(val ts: Long, val ref: String, val desc: String, val purchase: Long, val payment: Long, val method: String)
        val events = mutableListOf<Event>()
        rangeSales.forEach { s ->
            events.add(Event(s.createdAt, s.receiptNumber, "Sale", s.grandTotalPaisa, 0L, s.paymentStatus))
        }
        rangePays.forEach { p ->
            events.add(Event(p.createdAt, p.note ?: p.paymentType, if (p.paymentType == "DUE_COLLECTION") "Due Payment" else "Sale Payment", 0L, p.amountPaisa, p.method))
        }
        events.sortBy { it.ts }

        var running = openingDue
        val lines = events.map { ev ->
            running += (ev.purchase - ev.payment)
            StatementLine(ev.ts, ev.ref, ev.desc, ev.purchase, ev.payment, ev.method, running)
        }
        val totalPurchases = rangeSales.sumOf { it.grandTotalPaisa }
        val totalPayments = rangePays.sumOf { it.amountPaisa }

        CustomerStatementData(
            shopName = shop.shopName,
            shopCode = shop.shopCode,
            shopLogoPath = shop.logoPath,
            shopAddress = shop.address,
            shopPhone = shop.primaryPhone,
            customer = customer,
            startDateMillis = startMillis,
            endDateMillis = endMillis,
            openingDuePaisa = openingDue,
            totalPurchasesPaisa = totalPurchases,
            totalPaymentsPaisa = totalPayments,
            closingDuePaisa = openingDue + totalPurchases - totalPayments,
            lines = lines,
            currencySymbol = shop.currencySymbol
        )
    }

    private fun buildShopSnapshotJson(shop: ShopEntity): String = JSONObject().apply {
        put("shopId", shop.shopId)
        put("shopCode", shop.shopCode)
        put("shopName", shop.shopName)
        put("logoPath", shop.logoPath ?: "")
        put("ownerName", shop.ownerName ?: "")
        put("primaryPhone", shop.primaryPhone ?: "")
        put("altPhone", shop.altPhone ?: "")
        put("address", shop.address ?: "")
        put("email", shop.email ?: "")
        put("category", shop.category)
        put("customCategoryLabel", shop.customCategoryLabel ?: "")
        put("receiptTemplate", shop.receiptTemplate)
        put("termsAndConditions", shop.termsAndConditions ?: "")
        put("footerMessage", shop.footerMessage ?: "Thank you, please visit again!")
        put("currencySymbol", shop.currencySymbol)
    }.toString()
}
