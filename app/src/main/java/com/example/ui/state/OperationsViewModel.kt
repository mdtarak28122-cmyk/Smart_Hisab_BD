package com.example.ui.state

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.core.pdf.ReceiptFormat
import com.example.core.pdf.ReceiptPdfGenerator
import com.example.core.pdf.ReceiptPrintHelper
import com.example.core.pdf.ShareHelper
import com.example.core.util.DateTimeUtil
import com.example.core.util.ShopPresetCatalog
import com.example.data.local.AccountEntity
import com.example.data.local.AccountTransactionEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntity
import com.example.data.local.ReceiptEntity
import com.example.data.local.ReturnEntity
import com.example.data.local.SaleEntity
import com.example.data.local.ShopEntity
import com.example.data.local.SupplierEntity
import com.example.data.repository.DraftPaymentSplit
import com.example.data.repository.DraftSaleItem
import com.example.data.repository.ProductFormData
import com.example.data.repository.ProfitLossReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class AiMessage(val isUser: Boolean, val text: String, val timestamp: Long = DateTimeUtil.nowEpochMillis())

@OptIn(ExperimentalCoroutinesApi::class)
class OperationsViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val inventoryRepo = container.inventoryRepository
    private val salesRepo = container.salesRepository
    private val supplierRepo = container.purchaseSupplierRepository
    private val financeRepo = container.financeRepository
    private val aiRepo = container.aiRepository

    private val _activeShop = MutableStateFlow<ShopEntity?>(null)
    private val _actorUserId = MutableStateFlow<String?>(null)

    fun bindContext(shop: ShopEntity?, userId: String?) {
        if (_activeShop.value?.shopId != shop?.shopId || _activeShop.value?.updatedAt != shop?.updatedAt) {
            _activeShop.value = shop
        }
        if (_actorUserId.value != userId) {
            _actorUserId.value = userId
        }
        if (shop != null) refreshProfitLoss()
    }

    val products: StateFlow<List<ProductEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else inventoryRepo.observeProducts(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockProducts: StateFlow<List<ProductEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else inventoryRepo.observeLowStock(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sales: StateFlow<List<SaleEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else salesRepo.observeSales(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val receipts: StateFlow<List<ReceiptEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else salesRepo.observeReceipts(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<PaymentEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else salesRepo.observePayments(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val returns: StateFlow<List<ReturnEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else salesRepo.observeReturns(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suppliers: StateFlow<List<SupplierEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else supplierRepo.observeSuppliers(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchases: StateFlow<List<PurchaseEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else supplierRepo.observePurchases(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else financeRepo.observeExpenses(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incomes: StateFlow<List<IncomeEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else financeRepo.observeIncomes(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accountTransactions: StateFlow<List<AccountTransactionEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else financeRepo.observeAccountTransactions(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val employees: StateFlow<List<EmployeeEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else financeRepo.observeEmployees(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = _activeShop.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else financeRepo.observeNotifications(s.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _profitLoss = MutableStateFlow(ProfitLossReport())
    val profitLoss: StateFlow<ProfitLossReport> = _profitLoss.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AiMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiMessage>> = _aiMessages.asStateFlow()

    fun refreshProfitLoss() {
        val s = _activeShop.value ?: return
        viewModelScope.launch {
            _profitLoss.value = financeRepo.computeProfitLoss(s.shopId)
        }
    }

    // Inventory
    fun saveProduct(form: ProductFormData, existing: ProductEntity?, onDone: (Result<ProductEntity>) -> Unit) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = inventoryRepo.saveProduct(s.shopId, uid, form, existing)
            refreshProfitLoss()
            onDone(res)
        }
    }

    fun adjustStock(product: ProductEntity, deltaMilli: Long, type: String, note: String, onDone: (Result<Unit>) -> Unit) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = inventoryRepo.adjustStock(s.shopId, uid, product, deltaMilli, type, note)
            refreshProfitLoss()
            onDone(res)
        }
    }

    fun archiveProduct(product: ProductEntity, onDone: (Result<Unit>) -> Unit) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = inventoryRepo.archiveProduct(s.shopId, uid, product)
            refreshProfitLoss()
            onDone(res)
        }
    }

    // Sales & Receipts
    fun createSale(
        customer: CustomerEntity?,
        items: List<DraftSaleItem>,
        discountPaisa: Long,
        chargesPaisa: Long,
        payments: List<DraftPaymentSplit>,
        notes: String,
        onDone: (Result<ReceiptEntity>) -> Unit
    ) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = salesRepo.createSaleAtomic(s, uid, customer, items, discountPaisa, chargesPaisa, payments, notes)
            refreshProfitLoss()
            onDone(res)
        }
    }

    fun receiveDuePayment(
        customer: CustomerEntity,
        amountPaisa: Long,
        method: String,
        note: String,
        onDone: (Result<ReceiptEntity>) -> Unit
    ) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = salesRepo.receiveDuePaymentAtomic(s, uid, customer, amountPaisa, method, note)
            refreshProfitLoss()
            onDone(res)
        }
    }

    fun cancelSale(saleId: String, reason: String, onDone: (Result<Unit>) -> Unit) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = salesRepo.cancelSaleWithReversal(s, uid, saleId, reason)
            refreshProfitLoss()
            onDone(res)
        }
    }

    fun findReceiptForSale(saleId: String, onFound: (ReceiptEntity?) -> Unit) {
        val s = _activeShop.value ?: return
        viewModelScope.launch { onFound(salesRepo.getReceiptBySaleId(s.shopId, saleId)) }
    }

    fun findReceiptForPayment(paymentId: String, onFound: (ReceiptEntity?) -> Unit) {
        val s = _activeShop.value ?: return
        viewModelScope.launch { onFound(salesRepo.getReceiptByPaymentId(s.shopId, paymentId)) }
    }

    fun exportReceiptPdf(
        context: Context,
        receipt: ReceiptEntity,
        format: ReceiptFormat,
        isBengali: Boolean,
        targetUri: Uri?,
        shareAfter: Boolean,
        printAfter: Boolean = false,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val tempFile = File(ShareHelper.getExportCacheDir(context), "${receipt.receiptNumber}_${format.name}.pdf")
                withContext(Dispatchers.IO) {
                    ReceiptPdfGenerator.generateReceiptPdf(context, receipt, format, isBengali, tempFile)
                    if (targetUri != null) {
                        context.contentResolver.openOutputStream(targetUri)?.use { out ->
                            tempFile.inputStream().use { it.copyTo(out) }
                        } ?: error("Cannot write PDF")
                    }
                }
                if (shareAfter) {
                    ShareHelper.shareFile(context, tempFile, "application/pdf", receipt.receiptNumber)
                }
                if (printAfter) {
                    ReceiptPrintHelper.printPdfFile(context, receipt.receiptNumber, tempFile, format)
                }
            }
            onDone(res)
        }
    }

    fun loadTarekComputerPresetServices(onDone: (Result<Int>) -> Unit) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = runCatching {
                val existingNames = products.value.map { it.name.trim().lowercase() }.toSet()
                val forms = ShopPresetCatalog.toProductForms(ShopPresetCatalog.tarekComputerBdServices)
                    .filter { it.name.trim().lowercase() !in existingNames }
                var added = 0
                for (form in forms) {
                    val saved = inventoryRepo.saveProduct(s.shopId, uid, form, null)
                    if (saved.isSuccess) added++
                }
                added
            }
            onDone(res)
        }
    }

    fun exportCustomerStatementPdf(
        context: Context,
        customer: CustomerEntity,
        startMillis: Long,
        endMillis: Long,
        targetUri: Uri?,
        shareAfter: Boolean,
        onDone: (Result<Unit>) -> Unit
    ) {
        val s = _activeShop.value ?: return
        viewModelScope.launch {
            val res = runCatching {
                val data = salesRepo.buildCustomerStatement(s, customer, startMillis, endMillis)
                val tempFile = File(ShareHelper.getExportCacheDir(context), "Statement_${customer.customerCode}.pdf")
                withContext(Dispatchers.IO) {
                    ReceiptPdfGenerator.generateCustomerStatementPdf(data, tempFile)
                    if (targetUri != null) {
                        context.contentResolver.openOutputStream(targetUri)?.use { out ->
                            tempFile.inputStream().use { it.copyTo(out) }
                        } ?: error("Cannot write statement PDF")
                    }
                }
                if (shareAfter) {
                    ShareHelper.shareFile(context, tempFile, "application/pdf", "Statement ${customer.customerCode}")
                }
            }
            onDone(res)
        }
    }

    fun exportSalesCsv(context: Context, targetUri: Uri, onDone: (Result<Int>) -> Unit) {
        val s = _activeShop.value ?: return
        viewModelScope.launch {
            val res = runCatching {
                val rows = sales.value
                val sb = StringBuilder("Receipt,Date,Status,Subtotal(BDT),Discount(BDT),Charges(BDT),GrandTotal(BDT),Paid(BDT),Due(BDT)\n")
                rows.forEach { sale ->
                    sb.append("${sale.receiptNumber},${sale.saleDate},${sale.status},")
                    sb.append("${sale.subtotalPaisa / 100.0},${sale.discountPaisa / 100.0},${sale.chargesPaisa / 100.0},")
                    sb.append("${sale.grandTotalPaisa / 100.0},${sale.paidPaisa / 100.0},${sale.duePaisa / 100.0}\n")
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(sb.toString().toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot write CSV")
                }
                rows.size
            }
            onDone(res)
        }
    }

    // Suppliers & Purchases
    fun addSupplier(name: String, phone: String, address: String, notes: String, onDone: (Result<SupplierEntity>) -> Unit) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch { onDone(supplierRepo.addSupplier(s.shopId, uid, name, phone, address, notes)) }
    }

    fun recordPurchase(
        supplier: SupplierEntity?,
        productId: String?,
        productName: String,
        qtyMilli: Long,
        unitPricePaisa: Long,
        paidPaisa: Long,
        method: String,
        onDone: (Result<PurchaseEntity>) -> Unit
    ) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = supplierRepo.recordPurchase(s, uid, supplier, productId, productName, qtyMilli, unitPricePaisa, paidPaisa, method)
            refreshProfitLoss()
            onDone(res)
        }
    }

    fun paySupplier(supplier: SupplierEntity, amountPaisa: Long, method: String, note: String, onDone: (Result<Unit>) -> Unit) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = supplierRepo.paySupplier(s, uid, supplier, amountPaisa, method, note)
            refreshProfitLoss()
            onDone(res)
        }
    }

    // Finance
    fun addExpense(
        category: String,
        amountPaisa: Long,
        method: String,
        desc: String,
        photoPath: String?,
        entryDateIso: String = DateTimeUtil.todayDateIso(),
        onDone: (Result<Unit>) -> Unit
    ) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = financeRepo.addExpense(s.shopId, uid, category, amountPaisa, method, desc, photoPath, entryDateIso)
            refreshProfitLoss()
            onDone(res)
        }
    }

    fun addIncome(
        category: String,
        amountPaisa: Long,
        method: String,
        desc: String,
        entryDateIso: String = DateTimeUtil.todayDateIso(),
        onDone: (Result<Unit>) -> Unit
    ) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            val res = financeRepo.addIncome(s.shopId, uid, category, amountPaisa, method, desc, entryDateIso)
            refreshProfitLoss()
            onDone(res)
        }
    }

    fun exportMonthlyReportPdf(
        context: Context,
        year: Int,
        month1Based: Int,
        targetUri: Uri?,
        shareAfter: Boolean,
        onDone: (Result<Unit>) -> Unit
    ) {
        val s = _activeShop.value ?: return
        viewModelScope.launch {
            val res = runCatching {
                val data = financeRepo.buildMonthlyReport(s, year, month1Based)
                val prefix = DateTimeUtil.yearMonthPrefix(year, month1Based)
                val tempFile = File(ShareHelper.getExportCacheDir(context), "Monthly_Report_$prefix.pdf")
                withContext(Dispatchers.IO) {
                    ReceiptPdfGenerator.generateMonthlyReportPdf(data, tempFile)
                    if (targetUri != null) {
                        context.contentResolver.openOutputStream(targetUri)?.use { out ->
                            tempFile.inputStream().use { it.copyTo(out) }
                        } ?: error("Cannot write monthly report PDF")
                    }
                }
                if (shareAfter) {
                    ShareHelper.shareFile(context, tempFile, "application/pdf", "Monthly Report $prefix")
                }
            }
            onDone(res)
        }
    }

    fun transfer(from: AccountEntity, to: AccountEntity, amountPaisa: Long, note: String, onDone: (Result<Unit>) -> Unit) {
        val s = _activeShop.value ?: return
        val uid = _actorUserId.value ?: return
        viewModelScope.launch {
            onDone(financeRepo.transferBetweenAccounts(s.shopId, uid, from, to, amountPaisa, note))
        }
    }

    fun addEmployee(name: String, phone: String, role: String, onDone: (Result<Unit>) -> Unit) {
        val s = _activeShop.value ?: return
        viewModelScope.launch { onDone(financeRepo.addEmployee(s.shopId, name, phone, role)) }
    }

    fun setEmployeeActive(id: String, active: Boolean) {
        val s = _activeShop.value ?: return
        viewModelScope.launch { financeRepo.setEmployeeActive(s.shopId, id, active) }
    }

    fun markNotificationRead(id: String) {
        val s = _activeShop.value ?: return
        viewModelScope.launch { financeRepo.markNotificationRead(s.shopId, id) }
    }

    // AI Assistant (Local DB backed)
    fun askAssistant(question: String, isBengali: Boolean) {
        val s = _activeShop.value ?: return
        val clean = question.trim()
        if (clean.isEmpty()) return
        _aiMessages.value = _aiMessages.value + AiMessage(isUser = true, text = clean)
        viewModelScope.launch {
            val reply = aiRepo.askAccountingQuestion(s.shopId, s.currencySymbol, clean, isBengali)
            _aiMessages.value = _aiMessages.value + AiMessage(isUser = false, text = reply)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = OperationsViewModel(container) as T
    }
}
