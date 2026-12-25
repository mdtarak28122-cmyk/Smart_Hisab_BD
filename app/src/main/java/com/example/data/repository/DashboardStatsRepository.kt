package com.example.data.repository

import com.example.data.local.AuditLogEntity
import com.example.data.local.StatsAndAuditDao
import kotlinx.coroutines.flow.Flow

class DashboardStatsRepository(private val statsDao: StatsAndAuditDao) {
    fun observeProductCount(shopId: String): Flow<Int> = statsDao.observeProductCount(shopId)
    fun observeTotalSales(shopId: String): Flow<Long> = statsDao.observeTotalSales(shopId)
    fun observeTotalCollection(shopId: String): Flow<Long> = statsDao.observeTotalCollection(shopId)
    fun observeTodaySales(shopId: String, dateIso: String): Flow<Long> = statsDao.observeTodaySales(shopId, dateIso)
    fun observeTodayExpenses(shopId: String, dateIso: String): Flow<Long> = statsDao.observeTodayExpenses(shopId, dateIso)
    fun observeTotalPayable(shopId: String): Flow<Long> = statsDao.observeTotalPayable(shopId)
    fun observeAuditLogs(shopId: String): Flow<List<AuditLogEntity>> = statsDao.observeAuditLogs(shopId)
}
