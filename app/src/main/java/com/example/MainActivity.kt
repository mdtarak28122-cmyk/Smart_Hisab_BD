package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.stringsFor
import com.example.core.util.DateTimeUtil
import com.example.data.local.CustomerEntity
import com.example.data.local.ReceiptEntity
import com.example.data.local.ShopEntity
import com.example.ui.components.MainTab
import com.example.ui.components.SmartHisabBottomBar
import com.example.ui.components.SmartHisabNavigationRail
import com.example.ui.screens.AccessRestrictedScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomerFormScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DatabaseOverviewScreen
import com.example.ui.screens.DueManagementScreen
import com.example.ui.screens.IncomeExpenseScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.NewSaleScreen
import com.example.ui.screens.PinUnlockScreen
import com.example.ui.screens.ReceiptPreviewScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopSetupScreen
import com.example.ui.screens.SuperAdminScreen
import com.example.ui.screens.SuppliersScreen
import com.example.ui.screens.ToolTab
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.state.AppViewModel
import com.example.ui.state.OperationsViewModel
import com.example.ui.state.SessionState
import com.example.ui.state.UiMessage
import com.example.ui.theme.SmartHisabTheme

private sealed interface SubScreen {
    data object None : SubScreen
    data class ShopForm(val editing: ShopEntity?) : SubScreen
    data class CustomerForm(val editing: CustomerEntity?) : SubScreen
    data class CustomerDetail(val customerId: String) : SubScreen
    data object NewSale : SubScreen
    data class ReceiptPreview(val receipt: ReceiptEntity) : SubScreen
    data object Inventory : SubScreen
    data object Dues : SubScreen
    data object Suppliers : SubScreen
    data object Finance : SubScreen
    data object Reports : SubScreen
    data object SuperAdmin : SubScreen
    data class Tools(val tab: ToolTab) : SubScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as SmartHisabApp).container
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.Factory(appContainer))
            val opsVm: OperationsViewModel = viewModel(factory = OperationsViewModel.Factory(appContainer))
            SmartHisabRoot(vm, opsVm)
        }
    }
}

@Composable
private fun SmartHisabRoot(vm: AppViewModel, opsVm: OperationsViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val session by vm.sessionState.collectAsStateWithLifecycle()
    val hasAnyUser by vm.hasAnyUser.collectAsStateWithLifecycle()
    val authBusy by vm.authBusy.collectAsStateWithLifecycle()
    val pendingRecoveryCode by vm.pendingRecoveryCode.collectAsStateWithLifecycle()

    val strings = remember(prefs.language) { stringsFor(prefs.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            when (msg) {
                is UiMessage.Toast -> snackbarHostState.showSnackbar(msg.text)
            }
        }
    }

    SmartHisabTheme(themeMode = prefs.themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = session) {
                SessionState.Loading -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        CircularProgressIndicator()
                    }
                }

                SessionState.SignedOut -> {
                    AuthScreen(
                        strings = strings,
                        hasAnyUser = hasAnyUser,
                        isBusy = authBusy,
                        onToggleLanguage = vm::toggleLanguage,
                        onLogin = vm::login,
                        onRegister = vm::register,
                        onResetPassword = vm::resetPassword,
                        onRequestEmailResetOtp = vm::requestEmailResetOtp,
                        onResetPasswordWithEmailOtp = vm::resetPasswordWithEmailOtp
                    )
                }

                is SessionState.AccessRestricted -> {
                    AccessRestrictedScreen(
                        user = state.user,
                        status = state.status,
                        isShopBlocked = state.isShopBlocked,
                        isBengali = strings.isBengali,
                        onLogout = vm::logout
                    )
                }

                is SessionState.PinLocked -> {
                    PinUnlockScreen(
                        user = state.user,
                        strings = strings,
                        biometricEnabled = prefs.biometricEnabled,
                        onUnlockWithPin = vm::unlockWithPin,
                        onBiometricSuccess = vm::unlockViaBiometric,
                        onLogoutToPassword = vm::logout
                    )
                }

                is SessionState.NeedsShopSetup -> {
                    ShopSetupScreen(
                        strings = strings,
                        existingShop = null,
                        defaultOwnerName = state.user.fullName,
                        isFirstTimeSetup = true,
                        onToggleLanguage = vm::toggleLanguage,
                        onBack = null,
                        onSave = { form, onDone ->
                            vm.saveShop(form, existingShop = null) { res ->
                                if (res.isSuccess) vm.showMessage(strings.saveSuccess)
                                onDone(res)
                            }
                        }
                    )
                }

                is SessionState.Ready -> {
                    MainWorkspace(
                        vm = vm,
                        opsVm = opsVm,
                        state = state,
                        strings = strings,
                        snackbarHostState = snackbarHostState
                    )
                }
            }

            // One-time Recovery Code Modal shown right after registration
            if (pendingRecoveryCode != null) {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text(strings.recoveryCode, style = MaterialTheme.typography.titleLarge) },
                    text = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.recoveryCodeNotice,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = pendingRecoveryCode!!,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(16.dp).testTag("recovery_code_text")
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = vm::dismissRecoveryCode,
                            modifier = Modifier.testTag("recovery_code_saved_button")
                        ) {
                            Text(strings.savedRecoveryBtn)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MainWorkspace(
    vm: AppViewModel,
    opsVm: OperationsViewModel,
    state: SessionState.Ready,
    strings: com.example.core.i18n.Strings,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val metrics by vm.dashboardMetrics.collectAsStateWithLifecycle()
    val userShops by vm.userShops.collectAsStateWithLifecycle()
    val allShopsAdmin by vm.allShopsForAdmin.collectAsStateWithLifecycle()
    val allUsersAdmin by vm.allUsersForAdmin.collectAsStateWithLifecycle()
    val allAuditLogsAdmin by vm.allAuditLogsForAdmin.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val backups by vm.backups.collectAsStateWithLifecycle()

    val products by opsVm.products.collectAsStateWithLifecycle()
    val lowStockProducts by opsVm.lowStockProducts.collectAsStateWithLifecycle()
    val sales by opsVm.sales.collectAsStateWithLifecycle()
    val payments by opsVm.payments.collectAsStateWithLifecycle()
    val returns by opsVm.returns.collectAsStateWithLifecycle()
    val suppliers by opsVm.suppliers.collectAsStateWithLifecycle()
    val purchases by opsVm.purchases.collectAsStateWithLifecycle()
    val expenses by opsVm.expenses.collectAsStateWithLifecycle()
    val incomes by opsVm.incomes.collectAsStateWithLifecycle()
    val employees by opsVm.employees.collectAsStateWithLifecycle()
    val notifications by opsVm.notifications.collectAsStateWithLifecycle()
    val profitLoss by opsVm.profitLoss.collectAsStateWithLifecycle()
    val aiMessages by opsVm.aiMessages.collectAsStateWithLifecycle()

    LaunchedEffect(state.activeShop.shopId, state.activeShop.updatedAt, state.user.id) {
        opsVm.bindContext(state.activeShop, state.user.id)
    }

    var currentTabName by rememberSaveable { mutableStateOf(MainTab.HOME.name) }
    val currentTab = MainTab.valueOf(currentTabName)
    var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }

    val openSaleReceipt: (String) -> Unit = { saleId ->
        opsVm.findReceiptForSale(saleId) { receipt ->
            if (receipt != null) {
                subScreen = SubScreen.ReceiptPreview(receipt)
            } else {
                vm.showMessage(if (strings.isBengali) "রসিদ পাওয়া যায়নি" else "Receipt not found", isError = true)
            }
        }
    }

    when (val sub = subScreen) {
        is SubScreen.ShopForm -> {
            ShopSetupScreen(
                strings = strings,
                existingShop = sub.editing,
                defaultOwnerName = state.user.fullName,
                isFirstTimeSetup = false,
                onToggleLanguage = vm::toggleLanguage,
                onBack = { subScreen = SubScreen.None },
                onSave = { form, onDone ->
                    vm.saveShop(form, sub.editing) { res ->
                        if (res.isSuccess) {
                            vm.showMessage(strings.saveSuccess)
                            subScreen = SubScreen.None
                        }
                        onDone(res)
                    }
                }
            )
            return
        }

        is SubScreen.CustomerForm -> {
            CustomerFormScreen(
                strings = strings,
                existingCustomer = sub.editing,
                onBack = {
                    subScreen = if (sub.editing != null) {
                        SubScreen.CustomerDetail(sub.editing.id)
                    } else SubScreen.None
                },
                onCheckDuplicates = vm::checkCustomerDuplicates,
                onSave = { form, onDone ->
                    vm.saveCustomer(form, sub.editing) { res ->
                        res.onSuccess { saved ->
                            vm.showMessage("${strings.saveSuccess} (${saved.customerCode})")
                            subScreen = SubScreen.CustomerDetail(saved.id)
                        }
                        onDone(res)
                    }
                },
                onViewExisting = { existing ->
                    subScreen = SubScreen.CustomerDetail(existing.id)
                }
            )
            return
        }

        is SubScreen.CustomerDetail -> {
            val customer = customers.firstOrNull { it.id == sub.customerId }
            if (customer == null) {
                subScreen = SubScreen.None
            } else {
                val custSales = remember(sales, customer.id) { sales.filter { it.customerId == customer.id } }
                val custPayments = remember(payments, customer.id) { payments.filter { it.customerId == customer.id } }
                CustomerDetailScreen(
                    customer = customer,
                    currencySymbol = state.activeShop.currencySymbol,
                    strings = strings,
                    customerSales = custSales,
                    customerPayments = custPayments,
                    onBack = { subScreen = SubScreen.None },
                    onEdit = { subScreen = SubScreen.CustomerForm(customer) },
                    onArchive = {
                        vm.archiveCustomer(customer) { res ->
                            res.onSuccess {
                                vm.showMessage(strings.saveSuccess)
                                subScreen = SubScreen.None
                            }.onFailure {
                                vm.showMessage(it.localizedMessage ?: "Error", isError = true)
                            }
                        }
                    },
                    onReceivePayment = { amountPaisa, method, note ->
                        opsVm.receiveDuePayment(customer, amountPaisa, method, note) { res ->
                            res.onSuccess { receipt ->
                                vm.showMessage(strings.saveSuccess)
                                subScreen = SubScreen.ReceiptPreview(receipt)
                            }.onFailure {
                                vm.showMessage(it.localizedMessage ?: "Error", isError = true)
                            }
                        }
                    },
                    onDownloadStatement = { startMillis, endMillis, uri, shareAfter ->
                        opsVm.exportCustomerStatementPdf(context, customer, startMillis, endMillis, uri, shareAfter) { res ->
                            res.onSuccess {
                                vm.showMessage(if (strings.isBengali) "স্টেটমেন্ট PDF তৈরি হয়েছে" else "Statement PDF generated")
                            }.onFailure {
                                vm.showMessage(it.localizedMessage ?: "PDF failed", isError = true)
                            }
                        }
                    },
                    onOpenSaleReceipt = { s -> openSaleReceipt(s.id) }
                )
                return
            }
        }

        SubScreen.NewSale -> {
            NewSaleScreen(
                customers = customers,
                products = products,
                currencySymbol = state.activeShop.currencySymbol,
                isBengali = strings.isBengali,
                shopCategory = state.activeShop.category,
                onLoadTarekServices = {
                    opsVm.loadTarekComputerPresetServices { res ->
                        res.onSuccess { count ->
                            vm.showMessage(
                                if (strings.isBengali) "$count টি TAREK COMPUTER BD সেবা যুক্ত হয়েছে"
                                else "Loaded $count TAREK COMPUTER BD services"
                            )
                        }.onFailure {
                            vm.showMessage(it.localizedMessage ?: "Error", isError = true)
                        }
                    }
                },
                onBack = { subScreen = SubScreen.None },
                onQuickAddCustomer = { subScreen = SubScreen.CustomerForm(null) },
                onSaveSale = { customer, items, discount, charges, splits, notes, onResult ->
                    opsVm.createSale(customer, items, discount, charges, splits, notes) { res ->
                        res.onSuccess { receipt ->
                            onResult(true, null)
                            vm.showMessage("${strings.saveSuccess} (${receipt.receiptNumber})")
                            subScreen = SubScreen.ReceiptPreview(receipt)
                        }.onFailure { err ->
                            onResult(false, err.localizedMessage)
                            vm.showMessage(err.localizedMessage ?: "Error", isError = true)
                        }
                    }
                }
            )
            return
        }

        is SubScreen.ReceiptPreview -> {
            ReceiptPreviewScreen(
                receipt = sub.receipt,
                isBengali = strings.isBengali,
                onBack = { subScreen = SubScreen.None },
                onExportPdf = { format, uri, shareAfter ->
                    opsVm.exportReceiptPdf(context, sub.receipt, format, strings.isBengali, uri, shareAfter) { res ->
                        res.onSuccess {
                            if (!shareAfter) vm.showMessage(if (strings.isBengali) "রসিদ PDF সংরক্ষিত হয়েছে" else "Receipt PDF saved")
                        }.onFailure {
                            vm.showMessage(it.localizedMessage ?: "PDF failed", isError = true)
                        }
                    }
                },
                onPrintPdf = { format ->
                    opsVm.exportReceiptPdf(context, sub.receipt, format, strings.isBengali, null, shareAfter = false, printAfter = true) { res ->
                        res.onFailure {
                            vm.showMessage(it.localizedMessage ?: "Print failed", isError = true)
                        }
                    }
                },
                onCancelSale = { saleId, reason ->
                    opsVm.cancelSale(saleId, reason) { res ->
                        res.onSuccess {
                            vm.showMessage(if (strings.isBengali) "রসিদ বাতিল ও রিভার্স করা হয়েছে" else "Sale reversed")
                            subScreen = SubScreen.None
                        }.onFailure {
                            vm.showMessage(it.localizedMessage ?: "Error", isError = true)
                        }
                    }
                }
            )
            return
        }

        SubScreen.Inventory -> {
            InventoryScreen(
                products = products,
                currencySymbol = state.activeShop.currencySymbol,
                isBengali = strings.isBengali,
                onLoadTarekServices = {
                    opsVm.loadTarekComputerPresetServices { res ->
                        res.onSuccess { count ->
                            vm.showMessage(
                                if (strings.isBengali) "$count টি TAREK COMPUTER BD সেবা যুক্ত হয়েছে"
                                else "Loaded $count TAREK COMPUTER BD services"
                            )
                        }.onFailure {
                            vm.showMessage(it.localizedMessage ?: "Error", isError = true)
                        }
                    }
                },
                onBack = { subScreen = SubScreen.None },
                onSaveProduct = { form, existing ->
                    opsVm.saveProduct(form, existing) { res ->
                        res.onSuccess { vm.showMessage(strings.saveSuccess) }
                            .onFailure { vm.showMessage(it.localizedMessage ?: "Error", isError = true) }
                    }
                },
                onAdjustStock = { product, deltaMilli, type, note ->
                    opsVm.adjustStock(product, deltaMilli, type, note) { res ->
                        res.onSuccess { vm.showMessage(strings.saveSuccess) }
                            .onFailure { vm.showMessage(it.localizedMessage ?: "Error", isError = true) }
                    }
                }
            )
            return
        }

        SubScreen.Dues -> {
            DueManagementScreen(
                customers = customers,
                payments = payments,
                currencySymbol = state.activeShop.currencySymbol,
                isBengali = strings.isBengali,
                onBack = { subScreen = SubScreen.None },
                onOpenCustomer = { subScreen = SubScreen.CustomerDetail(it.id) },
                onReceivePayment = { customer, amountPaisa, method, note ->
                    opsVm.receiveDuePayment(customer, amountPaisa, method, note) { res ->
                        res.onSuccess { receipt ->
                            vm.showMessage(strings.saveSuccess)
                            subScreen = SubScreen.ReceiptPreview(receipt)
                        }.onFailure {
                            vm.showMessage(it.localizedMessage ?: "Error", isError = true)
                        }
                    }
                }
            )
            return
        }

        SubScreen.Suppliers -> {
            SuppliersScreen(
                suppliers = suppliers,
                purchases = purchases,
                products = products,
                currencySymbol = state.activeShop.currencySymbol,
                isBengali = strings.isBengali,
                onBack = { subScreen = SubScreen.None },
                onAddSupplier = { name, phone, address, notes ->
                    opsVm.addSupplier(name, phone, address, notes) { res ->
                        res.onSuccess { vm.showMessage(strings.saveSuccess) }
                            .onFailure { vm.showMessage(it.localizedMessage ?: "Error", isError = true) }
                    }
                },
                onRecordPurchase = { supplier, productId, productName, qtyMilli, unitPricePaisa, paidPaisa, method ->
                    opsVm.recordPurchase(supplier, productId, productName, qtyMilli, unitPricePaisa, paidPaisa, method) { res ->
                        res.onSuccess { vm.showMessage(strings.saveSuccess) }
                            .onFailure { vm.showMessage(it.localizedMessage ?: "Error", isError = true) }
                    }
                },
                onPaySupplier = { supplier, amountPaisa, method, note ->
                    opsVm.paySupplier(supplier, amountPaisa, method, note) { res ->
                        res.onSuccess { vm.showMessage(strings.saveSuccess) }
                            .onFailure { vm.showMessage(it.localizedMessage ?: "Error", isError = true) }
                    }
                }
            )
            return
        }

        SubScreen.Finance -> {
            IncomeExpenseScreen(
                expenses = expenses,
                incomes = incomes,
                sales = sales,
                payments = payments,
                accounts = accounts,
                currencySymbol = state.activeShop.currencySymbol,
                isBengali = strings.isBengali,
                onBack = { subScreen = SubScreen.None },
                onAddExpense = { category, amountPaisa, method, desc, dateIso ->
                    opsVm.addExpense(category, amountPaisa, method, desc, null, dateIso) { res ->
                        res.onSuccess { vm.showMessage(strings.saveSuccess) }
                            .onFailure { vm.showMessage(it.localizedMessage ?: "Error", isError = true) }
                    }
                },
                onAddIncome = { category, amountPaisa, method, desc, dateIso ->
                    opsVm.addIncome(category, amountPaisa, method, desc, dateIso) { res ->
                        res.onSuccess { vm.showMessage(strings.saveSuccess) }
                            .onFailure { vm.showMessage(it.localizedMessage ?: "Error", isError = true) }
                    }
                },
                onTransfer = { from, to, amountPaisa, note ->
                    opsVm.transfer(from, to, amountPaisa, note) { res ->
                        res.onSuccess { vm.showMessage(strings.saveSuccess) }
                            .onFailure { vm.showMessage(it.localizedMessage ?: "Error", isError = true) }
                    }
                },
                onExportMonthlyPdf = { year, month1Based, uri, shareAfter ->
                    opsVm.exportMonthlyReportPdf(context, year, month1Based, uri, shareAfter) { res ->
                        res.onSuccess {
                            if (!shareAfter) vm.showMessage(if (strings.isBengali) "মাসিক রিপোর্ট PDF সংরক্ষিত হয়েছে" else "Monthly report PDF saved")
                        }.onFailure {
                            vm.showMessage(it.localizedMessage ?: "PDF failed", isError = true)
                        }
                    }
                }
            )
            return
        }

        SubScreen.Reports -> {
            LaunchedEffect(Unit) { opsVm.refreshProfitLoss() }
            ReportsScreen(
                report = profitLoss,
                sales = sales,
                returns = returns,
                currencySymbol = state.activeShop.currencySymbol,
                isBengali = strings.isBengali,
                onBack = { subScreen = SubScreen.None },
                onOpenSaleReceipt = { s -> openSaleReceipt(s.id) },
                onExportSalesCsv = { uri ->
                    opsVm.exportSalesCsv(context, uri) { res ->
                        res.onSuccess { count ->
                            vm.showMessage(
                                if (strings.isBengali) "CSV এক্সপোর্ট সম্পন্ন ($count)"
                                else "CSV exported ($count rows)"
                            )
                        }.onFailure {
                            vm.showMessage(it.localizedMessage ?: "Export failed", isError = true)
                        }
                    }
                }
            )
            return
        }

        is SubScreen.Tools -> {
            ToolsHubScreen(
                initialTab = sub.tab,
                customers = customers,
                products = products,
                sales = sales,
                suppliers = suppliers,
                employees = employees,
                notifications = notifications,
                aiMessages = aiMessages,
                currencySymbol = state.activeShop.currencySymbol,
                isBengali = strings.isBengali,
                onBack = { subScreen = SubScreen.None },
                onOpenCustomer = { subScreen = SubScreen.CustomerDetail(it.id) },
                onOpenSaleReceipt = { s -> openSaleReceipt(s.id) },
                onAskAi = { q -> opsVm.askAssistant(q, strings.isBengali) },
                onAddEmployee = { name, phone, role ->
                    opsVm.addEmployee(name, phone, role) { res ->
                        res.onSuccess { vm.showMessage(strings.saveSuccess) }
                            .onFailure { vm.showMessage(it.localizedMessage ?: "Error", isError = true) }
                    }
                },
                onToggleEmployee = opsVm::setEmployeeActive,
                onMarkNotificationRead = opsVm::markNotificationRead
            )
            return
        }

        SubScreen.SuperAdmin -> {
            SuperAdminScreen(
                currentUser = state.user,
                allUsers = allUsersAdmin,
                allShops = allShopsAdmin,
                allAuditLogs = allAuditLogsAdmin,
                isBengali = strings.isBengali,
                onBack = { subScreen = SubScreen.None },
                onSetUserAccessStatus = vm::setUserAccessStatus,
                onSetUserRole = vm::setUserRole,
                onCreateApprovedUser = vm::createApprovedUser,
                onUpdateShopPermissions = vm::updateShopPermissions,
                onMessage = vm::showMessage
            )
            return
        }

        SubScreen.None -> Unit
    }

    val unreadAlerts = remember(notifications) { notifications.count { !it.isRead } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = if (!useRail) Modifier.padding(bottom = 20.dp) else Modifier
                )
            },
            bottomBar = {
                if (!useRail) {
                    SmartHisabBottomBar(
                        currentTab = currentTab,
                        strings = strings,
                        onSelectTab = { currentTabName = it.name },
                        onCenterAddClick = { subScreen = SubScreen.NewSale }
                    )
                }
            }
        ) { innerPadding ->
            val contentInsets = if (useRail) {
                WindowInsets.safeDrawing
            } else {
                WindowInsets.statusBars.union(WindowInsets.displayCutout)
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(contentInsets)
                    .padding(bottom = if (useRail) 0.dp else innerPadding.calculateBottomPadding())
            ) {
                if (useRail) {
                    SmartHisabNavigationRail(
                        currentTab = currentTab,
                        strings = strings,
                        onSelectTab = { currentTabName = it.name },
                        onCenterAddClick = { subScreen = SubScreen.NewSale }
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        MainTab.HOME -> DashboardScreen(
                            user = state.user,
                            shop = state.activeShop,
                            metrics = metrics,
                            recentCustomers = customers,
                            lowStockCount = lowStockProducts.size,
                            unreadAlertsCount = unreadAlerts,
                            strings = strings,
                            onToggleLanguage = vm::toggleLanguage,
                            onOpenCustomers = { currentTabName = MainTab.CUSTOMERS.name },
                            onOpenAddCustomer = { subScreen = SubScreen.CustomerForm(null) },
                            onOpenCustomerDetail = { subScreen = SubScreen.CustomerDetail(it.id) },
                            onOpenEditShop = { subScreen = SubScreen.ShopForm(state.activeShop) },
                            onOpenDatabase = { currentTabName = MainTab.DATABASE.name },
                            onOpenNewSale = { subScreen = SubScreen.NewSale },
                            onOpenDues = { subScreen = SubScreen.Dues },
                            onOpenInventory = { subScreen = SubScreen.Inventory },
                            onOpenSuppliers = { subScreen = SubScreen.Suppliers },
                            onOpenFinance = { subScreen = SubScreen.Finance },
                            onOpenReports = { subScreen = SubScreen.Reports },
                            onOpenTools = { tab -> subScreen = SubScreen.Tools(tab) }
                        )

                        MainTab.CUSTOMERS -> CustomersScreen(
                            customers = customers,
                            currencySymbol = state.activeShop.currencySymbol,
                            strings = strings,
                            onAddCustomer = { subScreen = SubScreen.CustomerForm(null) },
                            onOpenCustomer = { subScreen = SubScreen.CustomerDetail(it.id) }
                        )

                        MainTab.DATABASE -> DatabaseOverviewScreen(
                            shop = state.activeShop,
                            accounts = accounts,
                            backups = backups,
                            strings = strings,
                            onAdjustBalance = { acct, newBal, note ->
                                vm.adjustAccountBalance(acct, newBal, note) { res ->
                                    res.onSuccess { vm.showMessage(strings.saveSuccess) }
                                        .onFailure { vm.showMessage(it.localizedMessage ?: "Error", true) }
                                }
                            },
                            onExportBackup = { ctx, uri ->
                                vm.exportBackup(ctx, uri) { res ->
                                    res.onSuccess { count ->
                                        vm.showMessage("${strings.backupSuccess} (${DateTimeUtil.localizeDigits(count.toString(), strings.isBengali)})")
                                    }.onFailure {
                                        vm.showMessage(it.localizedMessage ?: "Export failed", true)
                                    }
                                }
                            }
                        )

                        MainTab.MORE -> SettingsScreen(
                            user = state.user,
                            activeShop = state.activeShop,
                            userShops = userShops,
                            allShopsForAdmin = allShopsAdmin,
                            auditLogs = auditLogs,
                            language = prefs.language,
                            themeMode = prefs.themeMode,
                            biometricEnabled = prefs.biometricEnabled,
                            strings = strings,
                            onEditShop = { subScreen = SubScreen.ShopForm(state.activeShop) },
                            onAddShop = { subScreen = SubScreen.ShopForm(null) },
                            onSwitchShop = { id ->
                                vm.switchShop(id)
                                vm.showMessage(strings.saveSuccess)
                            },
                            onSetPin = { pin, onDone ->
                                vm.setPin(pin) { ok, reason ->
                                    if (ok) vm.showMessage(strings.saveSuccess)
                                    onDone(ok, reason)
                                }
                            },
                            onSetBiometric = vm::setBiometricEnabled,
                            onSetLanguage = vm::setLanguage,
                            onSetThemeMode = vm::setThemeMode,
                            onOpenEmployees = { subScreen = SubScreen.Tools(ToolTab.EMPLOYEES) },
                            onOpenAlerts = { subScreen = SubScreen.Tools(ToolTab.ALERTS) },
                            onOpenSuperAdmin = { subScreen = SubScreen.SuperAdmin },
                            onUpdateEmail = { newEmail, onDone ->
                                vm.updateUserEmail(newEmail) { res ->
                                    if (res.isSuccess) vm.showMessage(strings.saveSuccess)
                                    onDone(res)
                                }
                            },
                            onLogout = vm::logout
                        )
                    }
                }
            }
        }
    }
}
