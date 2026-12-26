package com.example.ui.state

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.core.i18n.AppLanguage
import com.example.core.util.DateTimeUtil
import com.example.data.local.AccountEntity
import com.example.data.local.AccountStatus
import com.example.data.local.AuditLogEntity
import com.example.data.local.BackupRecordEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.ShopAccessStatus
import com.example.data.local.ShopEntity
import com.example.data.local.SmartHisabDatabase
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.data.repository.AuthErrorReason
import com.example.data.repository.AuthResult
import com.example.data.repository.CustomerFormData
import com.example.data.repository.DuplicateCheckResult
import com.example.data.repository.ShopFormData
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class AccessRestricted(val user: UserEntity, val status: String, val isShopBlocked: Boolean = false) : SessionState
    data class PinLocked(val user: UserEntity) : SessionState
    data class NeedsShopSetup(val user: UserEntity) : SessionState
    data class Ready(val user: UserEntity, val activeShop: ShopEntity) : SessionState
}

data class DashboardMetrics(
    val totalSalesPaisa: Long = 0L,
    val totalCollectionPaisa: Long = 0L,
    val totalDuePaisa: Long = 0L,
    val totalPayablePaisa: Long = 0L,
    val todaySalesPaisa: Long = 0L,
    val todayExpensesPaisa: Long = 0L,
    val totalCustomers: Int = 0,
    val totalProducts: Int = 0,
    val cashBalancePaisa: Long = 0L,
    val bankBalancePaisa: Long = 0L,
    val mobileBankingBalancePaisa: Long = 0L,
    val tableCount: Int = SmartHisabDatabase.ALL_24_TABLE_NAMES.size
) {
    val todayProfitPaisa: Long get() = todaySalesPaisa - todayExpensesPaisa
}

sealed interface UiMessage {
    data class Toast(val text: String, val isError: Boolean = false) : UiMessage
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val authRepo = container.authRepository
    private val shopRepo = container.shopRepository
    private val customerRepo = container.customerRepository
    private val backupRepo = container.backupRepository
    private val statsRepo = container.dashboardStatsRepository
    private val prefsManager = container.preferencesManager

    val prefs = prefsManager.prefsFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, com.example.data.local.SessionPrefs()
    )

    private val _sessionUserId = MutableStateFlow<String?>(null)
    private val _sessionUnlocked = MutableStateFlow(false)
    private val _activeShopId = MutableStateFlow<String?>(null)
    private val _initialized = MutableStateFlow(false)

    private val _hasAnyUser = MutableStateFlow(false)
    val hasAnyUser: StateFlow<Boolean> = _hasAnyUser.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _pendingRecoveryCode = MutableStateFlow<String?>(null)
    val pendingRecoveryCode: StateFlow<String?> = _pendingRecoveryCode.asStateFlow()

    private val _tableCount = MutableStateFlow(SmartHisabDatabase.ALL_24_TABLE_NAMES.size)

    private val _messages = MutableSharedFlow<UiMessage>()
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    val currentUser: StateFlow<UserEntity?> = _sessionUserId.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null) else authRepo.observeUser(uid)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val userShops: StateFlow<List<ShopEntity>> = currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else shopRepo.observeShopsForUser(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allShopsForAdmin: StateFlow<List<ShopEntity>> = currentUser.flatMapLatest { user ->
        if (user?.role == UserRole.SUPER_ADMIN) shopRepo.observeAllShops() else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsersForAdmin: StateFlow<List<UserEntity>> = currentUser.flatMapLatest { user ->
        if (user?.role == UserRole.SUPER_ADMIN) authRepo.observeAllUsers() else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAuditLogsForAdmin: StateFlow<List<AuditLogEntity>> = currentUser.flatMapLatest { user ->
        if (user?.role == UserRole.SUPER_ADMIN) authRepo.observeAllAuditLogs() else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionState: StateFlow<SessionState> = combine(
        _initialized,
        currentUser,
        _sessionUnlocked,
        userShops,
        _activeShopId
    ) { initialized, user, unlocked, shops, requestedShopId ->
        when {
            !initialized -> SessionState.Loading
            user == null -> SessionState.SignedOut
            user.role != UserRole.SUPER_ADMIN && user.accessStatus != AccountStatus.APPROVED ->
                SessionState.AccessRestricted(user, user.accessStatus)
            !unlocked && !user.pinHash.isNullOrBlank() -> SessionState.PinLocked(user)
            shops.isEmpty() -> SessionState.NeedsShopSetup(user)
            else -> {
                val active = shops.firstOrNull { it.shopId == requestedShopId } ?: shops.first()
                if (user.role != UserRole.SUPER_ADMIN && active.accessStatus in listOf(ShopAccessStatus.SUSPENDED, ShopAccessStatus.BLOCKED, ShopAccessStatus.PENDING)) {
                    SessionState.AccessRestricted(user, active.accessStatus, isShopBlocked = true)
                } else {
                    SessionState.Ready(user, active)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    private val activeShopFlow = combine(userShops, _activeShopId) { shops, reqId ->
        shops.firstOrNull { it.shopId == reqId } ?: shops.firstOrNull()
    }

    val customers: StateFlow<List<CustomerEntity>> = activeShopFlow.flatMapLatest { shop ->
        if (shop == null) flowOf(emptyList()) else customerRepo.observeCustomers(shop.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<AccountEntity>> = activeShopFlow.flatMapLatest { shop ->
        if (shop == null) flowOf(emptyList()) else shopRepo.observeAccounts(shop.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = activeShopFlow.flatMapLatest { shop ->
        if (shop == null) flowOf(emptyList()) else statsRepo.observeAuditLogs(shop.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backups: StateFlow<List<BackupRecordEntity>> = activeShopFlow.flatMapLatest { shop ->
        if (shop == null) flowOf(emptyList()) else backupRepo.observeBackups(shop.shopId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = activeShopFlow.flatMapLatest { shop ->
        if (shop == null) {
            flowOf(DashboardMetrics(tableCount = _tableCount.value))
        } else {
            val today = DateTimeUtil.todayDateIso()
            val salesFlow = combine(
                statsRepo.observeTotalSales(shop.shopId),
                statsRepo.observeTotalCollection(shop.shopId),
                customerRepo.observeTotalDue(shop.shopId),
                statsRepo.observeTotalPayable(shop.shopId)
            ) { totalSales, totalCollection, totalDue, payable ->
                listOf(totalSales, totalCollection, totalDue, payable)
            }
            val todayFlow = combine(
                statsRepo.observeTodaySales(shop.shopId, today),
                statsRepo.observeTodayExpenses(shop.shopId, today),
                customerRepo.observeCount(shop.shopId),
                statsRepo.observeProductCount(shop.shopId)
            ) { tSales, tExp, cCount, pCount ->
                Triple(tSales to tExp, cCount, pCount)
            }
            combine(salesFlow, todayFlow, shopRepo.observeAccounts(shop.shopId), _tableCount) { salesArr, todayData, accts, tables ->
                val cash = accts.filter { it.accountType == "CASH" }.sumOf { it.balancePaisa }
                val bank = accts.filter { it.accountType == "BANK" }.sumOf { it.balancePaisa }
                val mfs = accts.filter { it.accountType in listOf("BKASH", "NAGAD", "ROCKET", "OTHER") }.sumOf { it.balancePaisa }
                DashboardMetrics(
                    totalSalesPaisa = salesArr[0],
                    totalCollectionPaisa = salesArr[1],
                    totalDuePaisa = salesArr[2],
                    totalPayablePaisa = salesArr[3],
                    todaySalesPaisa = todayData.first.first,
                    todayExpensesPaisa = todayData.first.second,
                    totalCustomers = todayData.second,
                    totalProducts = todayData.third,
                    cashBalancePaisa = cash,
                    bankBalancePaisa = bank,
                    mobileBankingBalancePaisa = mfs,
                    tableCount = tables
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    init {
        viewModelScope.launch {
            _hasAnyUser.value = authRepo.hasAnyUser()
            _tableCount.value = backupRepo.getAppTableCount()
            val saved = prefsManager.getSnapshot()
            if (saved.rememberLogin && !saved.activeUserId.isNullOrBlank()) {
                val user = authRepo.getUserById(saved.activeUserId)
                if (user != null) {
                    _sessionUserId.value = user.id
                    _activeShopId.value = saved.activeShopId
                    _sessionUnlocked.value = user.pinHash.isNullOrBlank()
                }
            }
            _initialized.value = true
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsManager.setLanguage(language) }
    }

    fun toggleLanguage() {
        val next = if (prefs.value.language == AppLanguage.BENGALI) AppLanguage.ENGLISH else AppLanguage.BENGALI
        setLanguage(next)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsManager.setThemeMode(mode) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setBiometricEnabled(enabled) }
    }

    fun dismissRecoveryCode() {
        _pendingRecoveryCode.value = null
    }

    fun unlockViaBiometric() {
        _sessionUnlocked.value = true
    }

    fun register(
        fullName: String,
        username: String,
        email: String,
        password: String,
        confirmPassword: String,
        role: String,
        rememberLogin: Boolean,
        onError: (AuthResult) -> Unit
    ) {
        viewModelScope.launch {
            _authBusy.value = true
            val result = authRepo.register(fullName, username, email, password, confirmPassword, role)
            _authBusy.value = false
            when (result) {
                is AuthResult.Success -> {
                    _hasAnyUser.value = true
                    _pendingRecoveryCode.value = result.generatedRecoveryCode
                    _sessionUserId.value = result.user.id
                    _sessionUnlocked.value = true
                    prefsManager.saveSession(result.user.id, rememberLogin)
                }
                else -> onError(result)
            }
        }
    }

    fun login(
        identifier: String,
        password: String,
        rememberLogin: Boolean,
        onError: (AuthResult) -> Unit
    ) {
        viewModelScope.launch {
            _authBusy.value = true
            val result = authRepo.login(identifier, password)
            _authBusy.value = false
            when (result) {
                is AuthResult.Success -> {
                    _sessionUserId.value = result.user.id
                    _sessionUnlocked.value = true
                    val shops = shopRepo.getShopsForUser(result.user.id)
                    val firstShopId = shops.firstOrNull()?.shopId
                    _activeShopId.value = firstShopId
                    prefsManager.saveSession(result.user.id, rememberLogin)
                    prefsManager.setActiveShopId(firstShopId)
                }
                else -> onError(result)
            }
        }
    }

    fun unlockWithPin(pin: String, onError: (AuthResult) -> Unit) {
        val uid = _sessionUserId.value ?: return
        viewModelScope.launch {
            _authBusy.value = true
            val result = authRepo.verifyPin(uid, pin)
            _authBusy.value = false
            when (result) {
                is AuthResult.Success -> _sessionUnlocked.value = true
                else -> onError(result)
            }
        }
    }

    fun setPin(pin: String, onDone: (Boolean, AuthErrorReason?) -> Unit) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            when (val res = authRepo.setPin(uid, pin)) {
                is AuthResult.Success -> onDone(true, null)
                is AuthResult.Error -> onDone(false, res.reason)
                is AuthResult.LockedOut -> onDone(false, AuthErrorReason.INVALID_PIN_FORMAT)
            }
        }
    }

    fun resetPassword(
        identifier: String,
        recoveryCode: String,
        newPassword: String,
        confirmPassword: String,
        onResult: (AuthResult) -> Unit
    ) {
        viewModelScope.launch {
            _authBusy.value = true
            val result = authRepo.resetPassword(identifier, recoveryCode, newPassword, confirmPassword)
            _authBusy.value = false
            onResult(result)
        }
    }

    fun requestEmailResetOtp(email: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            _authBusy.value = true
            val res = authRepo.requestEmailResetOtp(email)
            _authBusy.value = false
            onResult(res)
        }
    }

    fun resetPasswordWithEmailOtp(
        email: String,
        otp: String,
        newPassword: String,
        confirmPassword: String,
        onResult: (AuthResult) -> Unit
    ) {
        viewModelScope.launch {
            _authBusy.value = true
            val result = authRepo.resetPasswordWithEmailOtp(email, otp, newPassword, confirmPassword)
            _authBusy.value = false
            onResult(result)
        }
    }

    fun updateUserEmail(newEmail: String, onDone: (Result<String>) -> Unit) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            val res = authRepo.updateUserEmail(uid, newEmail)
            onDone(res)
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefsManager.clearSession()
            _sessionUserId.value = null
            _sessionUnlocked.value = false
            _activeShopId.value = null
        }
    }

    fun switchShop(shopId: String) {
        viewModelScope.launch {
            _activeShopId.value = shopId
            prefsManager.setActiveShopId(shopId)
        }
    }

    fun saveShop(
        form: ShopFormData,
        existingShop: ShopEntity?,
        onDone: (Result<ShopEntity>) -> Unit
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val result = if (existingShop == null) {
                shopRepo.createShop(user.id, form, ownerEmail = user.email)
            } else {
                shopRepo.updateShop(user.id, existingShop, form, ownerEmail = user.email)
            }
            result.onSuccess { shop ->
                _activeShopId.value = shop.shopId
                prefsManager.setActiveShopId(shop.shopId)
            }
            onDone(result)
        }
    }

    fun checkCustomerDuplicates(
        mobile: String,
        nid: String,
        excludeCustomerId: String?,
        onResult: (DuplicateCheckResult) -> Unit
    ) {
        val shopId = (sessionState.value as? SessionState.Ready)?.activeShop?.shopId ?: return
        viewModelScope.launch {
            val dup = customerRepo.findDuplicates(shopId, mobile, nid, excludeCustomerId)
            onResult(dup)
        }
    }

    fun saveCustomer(
        form: CustomerFormData,
        existingCustomer: CustomerEntity?,
        onDone: (Result<CustomerEntity>) -> Unit
    ) {
        val ready = sessionState.value as? SessionState.Ready ?: return
        viewModelScope.launch {
            val res = customerRepo.saveCustomer(ready.activeShop.shopId, ready.user.id, form, existingCustomer)
            onDone(res)
        }
    }

    fun archiveCustomer(customer: CustomerEntity, onDone: (Result<Unit>) -> Unit) {
        val ready = sessionState.value as? SessionState.Ready ?: return
        viewModelScope.launch {
            val res = customerRepo.archiveCustomer(ready.activeShop.shopId, ready.user.id, customer)
            onDone(res)
        }
    }

    fun adjustAccountBalance(
        account: AccountEntity,
        newBalancePaisa: Long,
        note: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        val ready = sessionState.value as? SessionState.Ready ?: return
        viewModelScope.launch {
            val res = shopRepo.adjustAccountBalance(
                ready.user.id, ready.activeShop.shopId, account, newBalancePaisa, note
            )
            onDone(res)
        }
    }

    fun exportBackup(context: Context, uri: Uri, onDone: (Result<Int>) -> Unit) {
        val ready = sessionState.value as? SessionState.Ready ?: return
        viewModelScope.launch {
            val res = backupRepo.exportShopBackupJson(
                context = context,
                shopId = ready.activeShop.shopId,
                actorUserId = ready.user.id,
                targetUri = uri,
                accountEmail = ready.user.email
            )
            onDone(res)
        }
    }

    fun setUserAccessStatus(targetUserId: String, status: String, onDone: (Result<Unit>) -> Unit) {
        val actorId = currentUser.value?.id ?: return
        viewModelScope.launch {
            val res = authRepo.setUserAccessStatus(actorId, targetUserId, status)
            onDone(res)
        }
    }

    fun setUserRole(targetUserId: String, role: String, onDone: (Result<Unit>) -> Unit) {
        val actorId = currentUser.value?.id ?: return
        viewModelScope.launch {
            val res = authRepo.setUserRole(actorId, targetUserId, role)
            onDone(res)
        }
    }

    fun createApprovedUser(
        fullName: String,
        username: String,
        email: String,
        password: String,
        role: String,
        onDone: (Result<Pair<UserEntity, String>>) -> Unit
    ) {
        val actorId = currentUser.value?.id ?: return
        viewModelScope.launch {
            val res = authRepo.createApprovedUserBySuperAdmin(actorId, fullName, username, email, password, role)
            onDone(res)
        }
    }

    fun updateShopPermissions(
        shopId: String,
        status: String,
        allowCustomReceipt: Boolean,
        maxProductsLimit: Int,
        onDone: (Result<Unit>) -> Unit
    ) {
        val actor = currentUser.value ?: return
        if (actor.role != UserRole.SUPER_ADMIN) {
            onDone(Result.failure(IllegalStateException("Super Admin required")))
            return
        }
        viewModelScope.launch {
            val res = shopRepo.updateShopPermissions(actor.id, shopId, status, allowCustomReceipt, maxProductsLimit)
            onDone(res)
        }
    }

    fun showMessage(text: String, isError: Boolean = false) {
        viewModelScope.launch {
            _messages.emit(UiMessage.Toast(text, isError))
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(container) as T
        }
    }
}
