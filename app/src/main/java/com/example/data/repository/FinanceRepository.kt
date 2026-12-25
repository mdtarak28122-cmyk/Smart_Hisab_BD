package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.pdf.MonthlyReportData
import com.example.core.util.DateTimeUtil
import com.example.data.local.AccountDao
import com.example.data.local.AccountEntity
import com.example.data.local.AccountTransactionEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.FinanceDao
import com.example.data.local.IncomeEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ProductDao
import com.example.data.local.SalesDao
import com.example.data.local.ShopEntity
import com.example.data.local.SmartHisabDatabase
import com.example.data.local.StatsAndAuditDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

data class ProfitLossReport(
    val totalSalesPaisa: Long = 0L,
    val totalCollectionPaisa: Long = 0L,
    val outstandingReceivablesPaisa: Long = 0L,
    val otherIncomePaisa: Long = 0L,
    val cogsPaisa: Long = 0L,
    val grossProfitPaisa: Long = 0L,
    val operatingExpensesPaisa: Long = 0L,
    val netProfitPaisa: Long = 0L,
    val inventoryValuationPaisa: Long = 0L
)

class FinanceRepository(
    private val db: SmartHisabDatabase,
    private val financeDao: FinanceDao,
    private val accountDao: AccountDao,
    private val salesDao: SalesDao,
    private val productDao: ProductDao,
    private val auditDao: StatsAndAuditDao
) {
    fun observeExpenses(shopId: String): Flow<List<ExpenseEntity>> = financeDao.observeExpenses(shopId)
    fun observeIncomes(shopId: String): Flow<List<IncomeEntity>> = financeDao.observeIncomes(shopId)
    fun observeAccountTransactions(shopId: String): Flow<List<AccountTransactionEntity>> =
        financeDao.observeAccountTransactions(shopId)
    fun observeEmployees(shopId: String): Flow<List<EmployeeEntity>> = financeDao.observeEmployees(shopId)
    fun observeNotifications(shopId: String): Flow<List<NotificationEntity>> = financeDao.observeNotifications(shopId)

    suspend fun addExpense(
        shopId: String,
        actorUserId: String,
        category: String,
        amountPaisa: Long,
        method: String,
        description: String,
        receiptImagePath: String? = null,
        entryDateIso: String = DateTimeUtil.todayDateIso()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(amountPaisa > 0L) { "Amount must be greater than zero" }
            val now = DateTimeUtil.nowEpochMillis()
            val id = UUID.randomUUID().toString()
            db.withTransaction {
                financeDao.insertExpense(
                    ExpenseEntity(
                        id = id,
                        shopId = shopId,
                        category = category,
                        amountPaisa = amountPaisa,
                        method = method,
                        description = description.trim().takeIf { it.isNotEmpty() },
                        receiptImagePath = receiptImagePath,
                        expenseDate = entryDateIso.ifBlank { DateTimeUtil.todayDateIso() },
                        createdAt = now
                    )
                )
                val acct = financeDao.getFirstAccountByType(shopId, method)
                    ?: financeDao.getFirstAccountByType(shopId, "CASH")
                if (acct != null) {
                    val newBal = acct.balancePaisa - amountPaisa
                    accountDao.updateBalance(shopId, acct.id, newBal, now)
                    accountDao.insertAccountTransaction(
                        AccountTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shopId,
                            accountId = acct.id,
                            txnType = "EXPENSE",
                            amountPaisa = -amountPaisa,
                            balanceAfterPaisa = newBal,
                            note = "$category ${description.trim()}".trim(),
                            createdAt = now
                        )
                    )
                }
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        actorUserId = actorUserId,
                        action = "ADD_EXPENSE",
                        entityType = "EXPENSE",
                        entityId = id,
                        summary = "$category ($method)",
                        createdAt = now
                    )
                )
            }
        }
    }

    suspend fun addIncome(
        shopId: String,
        actorUserId: String,
        category: String,
        amountPaisa: Long,
        method: String,
        description: String,
        entryDateIso: String = DateTimeUtil.todayDateIso()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(amountPaisa > 0L) { "Amount must be greater than zero" }
            val now = DateTimeUtil.nowEpochMillis()
            val id = UUID.randomUUID().toString()
            db.withTransaction {
                financeDao.insertIncome(
                    IncomeEntity(
                        id = id,
                        shopId = shopId,
                        category = category,
                        amountPaisa = amountPaisa,
                        method = method,
                        description = description.trim().takeIf { it.isNotEmpty() },
                        incomeDate = entryDateIso.ifBlank { DateTimeUtil.todayDateIso() },
                        createdAt = now
                    )
                )
                val acct = financeDao.getFirstAccountByType(shopId, method)
                    ?: financeDao.getFirstAccountByType(shopId, "CASH")
                if (acct != null) {
                    val newBal = acct.balancePaisa + amountPaisa
                    accountDao.updateBalance(shopId, acct.id, newBal, now)
                    accountDao.insertAccountTransaction(
                        AccountTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shopId,
                            accountId = acct.id,
                            txnType = "DEPOSIT",
                            amountPaisa = amountPaisa,
                            balanceAfterPaisa = newBal,
                            note = "$category ${description.trim()}".trim(),
                            createdAt = now
                        )
                    )
                }
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        actorUserId = actorUserId,
                        action = "ADD_INCOME",
                        entityType = "INCOME",
                        entityId = id,
                        summary = "$category ($method)",
                        createdAt = now
                    )
                )
            }
        }
    }

    suspend fun transferBetweenAccounts(
        shopId: String,
        actorUserId: String,
        from: AccountEntity,
        to: AccountEntity,
        amountPaisa: Long,
        note: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(from.id != to.id) { "Select two different accounts" }
            require(amountPaisa > 0L) { "Amount must be greater than zero" }
            val now = DateTimeUtil.nowEpochMillis()
            db.withTransaction {
                val fromNew = from.balancePaisa - amountPaisa
                val toNew = to.balancePaisa + amountPaisa
                accountDao.updateBalance(shopId, from.id, fromNew, now)
                accountDao.updateBalance(shopId, to.id, toNew, now)
                accountDao.insertAccountTransaction(
                    AccountTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        accountId = from.id,
                        txnType = "TRANSFER_OUT",
                        amountPaisa = -amountPaisa,
                        balanceAfterPaisa = fromNew,
                        note = "Transfer to ${to.name} ${note.trim()}".trim(),
                        createdAt = now
                    )
                )
                accountDao.insertAccountTransaction(
                    AccountTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        accountId = to.id,
                        txnType = "TRANSFER_IN",
                        amountPaisa = amountPaisa,
                        balanceAfterPaisa = toNew,
                        note = "Transfer from ${from.name} ${note.trim()}".trim(),
                        createdAt = now
                    )
                )
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        actorUserId = actorUserId,
                        action = "ACCOUNT_TRANSFER",
                        entityType = "ACCOUNT",
                        summary = "Transfer: ${from.accountType} -> ${to.accountType}",
                        createdAt = now
                    )
                )
            }
        }
    }

    suspend fun computeProfitLoss(shopId: String): ProfitLossReport = withContext(Dispatchers.IO) {
        val activeSales = salesDao.getAllSalesOnce(shopId).filter { it.status == "ACTIVE" }
        val activeSaleIds = activeSales.map { it.id }.toSet()
        val saleItems = salesDao.getAllSaleItemsOnce(shopId).filter { it.saleId in activeSaleIds }
        val productsById = productDao.getProductsOnce(shopId).associateBy { it.id }
        val expenses = financeDao.getAllExpensesOnce(shopId)
        val incomes = financeDao.getAllIncomesOnce(shopId)

        val totalSales = activeSales.sumOf { it.grandTotalPaisa }
        val totalCollection = activeSales.sumOf { it.paidPaisa }
        val receivables = activeSales.sumOf { it.duePaisa }
        val otherIncome = incomes.sumOf { it.amountPaisa }
        val cogs = saleItems.sumOf { item ->
            val p = item.productId?.let { productsById[it] }
            if (p != null) (item.qtyMilli * p.purchasePricePaisa) / 1000L else 0L
        }
        val grossProfit = totalSales - cogs
        val opEx = expenses.sumOf { it.amountPaisa }
        val netProfit = grossProfit + otherIncome - opEx
        val invVal = productsById.values.sumOf { (it.stockQtyMilli.coerceAtLeast(0L) * it.purchasePricePaisa) / 1000L }

        ProfitLossReport(
            totalSalesPaisa = totalSales,
            totalCollectionPaisa = totalCollection,
            outstandingReceivablesPaisa = receivables,
            otherIncomePaisa = otherIncome,
            cogsPaisa = cogs,
            grossProfitPaisa = grossProfit,
            operatingExpensesPaisa = opEx,
            netProfitPaisa = netProfit,
            inventoryValuationPaisa = invVal
        )
    }

    suspend fun buildMonthlyReport(
        shop: ShopEntity,
        year: Int,
        month1Based: Int
    ): MonthlyReportData = withContext(Dispatchers.IO) {
        val prefix = DateTimeUtil.yearMonthPrefix(year, month1Based)
        val incomes = financeDao.getIncomesByMonthPrefix(shop.shopId, prefix)
        val expenses = financeDao.getExpensesByMonthPrefix(shop.shopId, prefix)
        val sales = salesDao.getSalesByMonthPrefix(shop.shopId, prefix).filter { it.status == "ACTIVE" }
        val payments = salesDao.getAllPaymentsOnce(shop.shopId).filter { p ->
            p.paymentType == "DUE_COLLECTION" && DateTimeUtil.formatDateIso(p.createdAt).startsWith(prefix)
        }

        val totalIncome = incomes.sumOf { it.amountPaisa }
        val totalExpense = expenses.sumOf { it.amountPaisa }
        MonthlyReportData(
            shopName = shop.shopName,
            shopCode = shop.shopCode,
            shopAddress = shop.address,
            shopPhone = shop.primaryPhone,
            ownerEmail = shop.ownerEmail ?: shop.email,
            year = year,
            month1Based = month1Based,
            totalIncomePaisa = totalIncome,
            totalExpensePaisa = totalExpense,
            netIncomePaisa = totalIncome - totalExpense,
            totalSalesPaisa = sales.sumOf { it.grandTotalPaisa },
            salesPaidPaisa = sales.sumOf { it.paidPaisa },
            salesDuePaisa = sales.sumOf { it.duePaisa },
            dueCollectedPaisa = payments.sumOf { it.amountPaisa },
            incomes = incomes,
            expenses = expenses,
            currencySymbol = shop.currencySymbol
        )
    }

    suspend fun addEmployee(
        shopId: String,
        name: String,
        phone: String,
        role: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(name.isNotBlank()) { "Employee name required" }
            financeDao.insertEmployee(
                EmployeeEntity(
                    id = UUID.randomUUID().toString(),
                    shopId = shopId,
                    name = name.trim(),
                    phone = phone.trim().takeIf { it.isNotEmpty() },
                    role = role,
                    permissionsJson = when (role) {
                        "MANAGER" -> """{"sales":true,"reports":true,"delete":false}"""
                        "ACCOUNTANT" -> """{"sales":false,"reports":true,"delete":false}"""
                        else -> """{"sales":true,"reports":false,"delete":false}"""
                    }
                )
            )
        }
    }

    suspend fun setEmployeeActive(shopId: String, id: String, active: Boolean) = withContext(Dispatchers.IO) {
        financeDao.setEmployeeActive(shopId, id, active)
    }

    suspend fun markNotificationRead(shopId: String, id: String) = withContext(Dispatchers.IO) {
        financeDao.markNotificationRead(shopId, id)
    }
}
