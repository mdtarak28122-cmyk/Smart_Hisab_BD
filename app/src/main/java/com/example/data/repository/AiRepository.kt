package com.example.data.repository

import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.data.local.AccountDao
import com.example.data.local.CustomerDao
import com.example.data.local.FinanceDao
import com.example.data.local.ProductDao
import com.example.data.local.SalesDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Interface for the Smart Accounting Assistant.
 * Because Firebase setup was declined, the implementation below answers strictly from
 * real local Room database calculations without inventing any figures.
 */
interface AiRepository {
    val isCloudAiConnected: Boolean
    suspend fun askAccountingQuestion(shopId: String, currencySymbol: String, question: String, isBengali: Boolean): String
}

class LocalDbAccountingAssistant(
    private val salesDao: SalesDao,
    private val customerDao: CustomerDao,
    private val productDao: ProductDao,
    private val financeDao: FinanceDao,
    private val accountDao: AccountDao,
    private val financeRepo: FinanceRepository
) : AiRepository {
    override val isCloudAiConnected: Boolean = false

    override suspend fun askAccountingQuestion(
        shopId: String,
        currencySymbol: String,
        question: String,
        isBengali: Boolean
    ): String = withContext(Dispatchers.IO) {
        val q = question.lowercase()
        val today = DateTimeUtil.todayDateIso()
        val activeSales = salesDao.getAllSalesOnce(shopId).filter { it.status == "ACTIVE" }
        val todaySales = activeSales.filter { it.saleDate == today }.sumOf { it.grandTotalPaisa }
        val todayExp = financeDao.getAllExpensesOnce(shopId).filter { it.expenseDate == today }.sumOf { it.amountPaisa }
        val accounts = accountDao.getAccountsOnce(shopId)
        val cashBal = accounts.filter { it.accountType == "CASH" }.sumOf { it.balancePaisa }
        val customersWithDue = customerDao.getCustomersOnce(shopId).filter { it.currentDuePaisa > 0L }
            .sortedByDescending { it.currentDuePaisa }
        val lowStock = productDao.getProductsOnce(shopId).filter { it.stockQtyMilli <= it.minStockAlertMilli }
        val pnl = financeRepo.computeProfitLoss(shopId)

        val fmt = { paisa: Long -> MoneyUtil.formatBdt(paisa, isBengali, currencySymbol) }

        val answer = when {
            q.contains("খরচ") || q.contains("expense") -> {
                if (isBengali) "আজকের মোট খরচ: ${fmt(todayExp)}\nমোট অপারেটিং খরচ: ${fmt(pnl.operatingExpensesPaisa)}"
                else "Today's expenses: ${fmt(todayExp)}\nTotal operating expenses: ${fmt(pnl.operatingExpensesPaisa)}"
            }
            q.contains("বাকি") || q.contains("due") -> {
                val totalDue = customersWithDue.sumOf { it.currentDuePaisa }
                val lines = customersWithDue.take(5).joinToString("\n") {
                    "• ${it.name ?: it.mobileNumber ?: it.customerCode}: ${fmt(it.currentDuePaisa)}"
                }.ifEmpty { if (isBengali) "কোনো বাকি নেই।" else "No outstanding dues." }
                if (isBengali) "মোট কাস্টমার বাকি: ${fmt(totalDue)}\nশীর্ষ বাকি:\n$lines"
                else "Total customer due: ${fmt(totalDue)}\nTop dues:\n$lines"
            }
            q.contains("স্টক") || q.contains("stock") || q.contains("পণ্য") -> {
                val lines = lowStock.take(6).joinToString("\n") {
                    "• ${it.name}: ${it.stockQtyMilli / 1000.0} ${it.unit}"
                }.ifEmpty { if (isBengali) "কোনো পণ্যের স্টক কম নেই।" else "No low-stock products right now." }
                if (isBengali) "লো-স্টক পণ্য (${lowStock.size} টি):\n$lines"
                else "Low-stock products (${lowStock.size}):\n$lines"
            }
            q.contains("লাভ") || q.contains("profit") -> {
                if (isBengali) "মোট বিক্রি: ${fmt(pnl.totalSalesPaisa)}\nগ্রস লাভ: ${fmt(pnl.grossProfitPaisa)}\nনিট লাভ: ${fmt(pnl.netProfitPaisa)}"
                else "Total Sales: ${fmt(pnl.totalSalesPaisa)}\nGross Profit: ${fmt(pnl.grossProfitPaisa)}\nNet Profit: ${fmt(pnl.netProfitPaisa)}"
            }
            q.contains("হাতে") || q.contains("নগদ") || q.contains("cash") || q.contains("balance") -> {
                if (isBengali) "বর্তমান নগদ ব্যালেন্স: ${fmt(cashBal)}"
                else "Current Cash Balance: ${fmt(cashBal)}"
            }
            q.contains("বিক্রি") || q.contains("sale") -> {
                if (isBengali) "আজকের বিক্রি: ${fmt(todaySales)}\nসর্বমোট বিক্রি: ${fmt(pnl.totalSalesPaisa)}"
                else "Today's sales: ${fmt(todaySales)}\nAll-time sales: ${fmt(pnl.totalSalesPaisa)}"
            }
            else -> {
                if (isBengali) {
                    "আজকের সারসংক্ষেপ (লোকাল ডেটাবেস):\n" +
                        "• আজকের বিক্রি: ${fmt(todaySales)}\n" +
                        "• আজকের খরচ: ${fmt(todayExp)}\n" +
                        "• নগদ ব্যালেন্স: ${fmt(cashBal)}\n" +
                        "• মোট বাকি: ${fmt(customersWithDue.sumOf { it.currentDuePaisa })}\n" +
                        "• নিট লাভ: ${fmt(pnl.netProfitPaisa)}\n" +
                        "• লো-স্টক পণ্য: ${DateTimeUtil.localizeDigits(lowStock.size.toString(), true)} টি"
                } else {
                    "Today's Summary (Local DB):\n" +
                        "• Today's Sales: ${fmt(todaySales)}\n" +
                        "• Today's Expenses: ${fmt(todayExp)}\n" +
                        "• Cash Balance: ${fmt(cashBal)}\n" +
                        "• Customer Due: ${fmt(customersWithDue.sumOf { it.currentDuePaisa })}\n" +
                        "• Net Profit: ${fmt(pnl.netProfitPaisa)}\n" +
                        "• Low-Stock Items: ${lowStock.size}"
                }
            }
        }
        val notice = if (isBengali) {
            "\n\n(লোকাল ডেটাবেস উত্তর — ক্লাউড Gemini AI চালু করতে Firebase সেটআপ প্রয়োজন।)"
        } else {
            "\n\n(Local database summary — enable Firebase for cloud Gemini AI.)"
        }
        answer + notice
    }
}
