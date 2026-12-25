package com.example

import android.app.Application
import com.example.data.local.PreferencesManager
import com.example.data.local.SmartHisabDatabase
import com.example.data.repository.AiRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.BackupRepository
import com.example.data.repository.CustomerRepository
import com.example.data.repository.DashboardStatsRepository
import com.example.data.repository.FinanceRepository
import com.example.data.repository.InventoryRepository
import com.example.data.repository.LocalDbAccountingAssistant
import com.example.data.repository.PurchaseSupplierRepository
import com.example.data.repository.SalesRepository
import com.example.data.repository.ShopRepository

class AppContainer(application: Application) {
    val database: SmartHisabDatabase by lazy { SmartHisabDatabase.getInstance(application) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(application) }
    val authRepository: AuthRepository by lazy {
        AuthRepository(database.userDao(), database.statsAndAuditDao())
    }
    val shopRepository: ShopRepository by lazy {
        ShopRepository(database, database.shopDao(), database.accountDao(), database.statsAndAuditDao())
    }
    val customerRepository: CustomerRepository by lazy {
        CustomerRepository(database, database.customerDao(), database.statsAndAuditDao())
    }
    val inventoryRepository: InventoryRepository by lazy {
        InventoryRepository(database, database.productDao(), database.financeDao(), database.statsAndAuditDao())
    }
    val salesRepository: SalesRepository by lazy {
        SalesRepository(
            database,
            database.salesDao(),
            database.productDao(),
            database.customerDao(),
            database.accountDao(),
            database.financeDao(),
            database.statsAndAuditDao()
        )
    }
    val purchaseSupplierRepository: PurchaseSupplierRepository by lazy {
        PurchaseSupplierRepository(
            database,
            database.supplierDao(),
            database.productDao(),
            database.salesDao(),
            database.accountDao(),
            database.financeDao(),
            database.statsAndAuditDao()
        )
    }
    val financeRepository: FinanceRepository by lazy {
        FinanceRepository(
            database,
            database.financeDao(),
            database.accountDao(),
            database.salesDao(),
            database.productDao(),
            database.statsAndAuditDao()
        )
    }
    val aiRepository: AiRepository by lazy {
        LocalDbAccountingAssistant(
            database.salesDao(),
            database.customerDao(),
            database.productDao(),
            database.financeDao(),
            database.accountDao(),
            financeRepository
        )
    }
    val backupRepository: BackupRepository by lazy {
        BackupRepository(
            database.shopDao(),
            database.customerDao(),
            database.accountDao(),
            database.statsAndAuditDao()
        )
    }
    val dashboardStatsRepository: DashboardStatsRepository by lazy {
        DashboardStatsRepository(database.statsAndAuditDao())
    }
}

class SmartHisabApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
