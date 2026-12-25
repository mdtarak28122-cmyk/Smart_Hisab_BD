package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.util.DateTimeUtil
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerDao
import com.example.data.local.CustomerEntity
import com.example.data.local.SmartHisabDatabase
import com.example.data.local.StatsAndAuditDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

data class CustomerFormData(
    val name: String = "",
    val mobileNumber: String = "",
    val nidNumber: String = "",
    val photoPath: String? = null,
    val address: String = "",
    val notes: String = ""
) {
    fun hasAnyData(): Boolean =
        name.isNotBlank() ||
            mobileNumber.isNotBlank() ||
            nidNumber.isNotBlank() ||
            !photoPath.isNullOrBlank() ||
            address.isNotBlank() ||
            notes.isNotBlank()
}

data class DuplicateCheckResult(
    val mobileMatch: CustomerEntity? = null,
    val nidMatch: CustomerEntity? = null
) {
    val hasDuplicate: Boolean get() = mobileMatch != null || nidMatch != null
}

class CustomerRepository(
    private val db: SmartHisabDatabase,
    private val customerDao: CustomerDao,
    private val auditDao: StatsAndAuditDao
) {
    fun observeCustomers(shopId: String): Flow<List<CustomerEntity>> = customerDao.observeCustomers(shopId)

    fun observeCustomerById(shopId: String, customerId: String): Flow<CustomerEntity?> =
        customerDao.observeById(shopId, customerId)

    fun observeCount(shopId: String): Flow<Int> = customerDao.observeCount(shopId)

    fun observeTotalDue(shopId: String): Flow<Long> = customerDao.observeTotalDue(shopId)

    suspend fun findDuplicates(
        shopId: String,
        mobileNumber: String,
        nidNumber: String,
        excludeCustomerId: String? = null
    ): DuplicateCheckResult = withContext(Dispatchers.IO) {
        val cleanMobile = mobileNumber.trim().takeIf { it.isNotEmpty() }
        val cleanNid = nidNumber.trim().takeIf { it.isNotEmpty() }
        val mobileMatch = cleanMobile?.let { customerDao.findByMobile(shopId, it, excludeCustomerId) }
        val nidMatch = cleanNid?.let { customerDao.findByNid(shopId, it, excludeCustomerId) }
        DuplicateCheckResult(mobileMatch = mobileMatch, nidMatch = nidMatch)
    }

    suspend fun saveCustomer(
        shopId: String,
        actorUserId: String,
        form: CustomerFormData,
        existingCustomer: CustomerEntity? = null
    ): Result<CustomerEntity> = withContext(Dispatchers.IO) {
        runCatching {
            require(form.hasAnyData()) { "At least one customer field is required" }
            val now = DateTimeUtil.nowEpochMillis()

            val cleanName = form.name.trim().takeIf { it.isNotEmpty() }
            val cleanMobile = form.mobileNumber.trim().takeIf { it.isNotEmpty() }
            val cleanNid = form.nidNumber.trim().takeIf { it.isNotEmpty() }
            val cleanAddress = form.address.trim().takeIf { it.isNotEmpty() }
            val cleanNotes = form.notes.trim().takeIf { it.isNotEmpty() }

            if (existingCustomer == null) {
                var saved: CustomerEntity? = null
                db.withTransaction {
                    val seq = customerDao.countTotalIncludingArchived(shopId) + 1
                    val code = "CUS-${seq.toString().padStart(4, '0')}"
                    val entity = CustomerEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        customerCode = code,
                        name = cleanName,
                        mobileNumber = cleanMobile,
                        nidNumber = cleanNid,
                        photoPath = form.photoPath?.takeIf { it.isNotBlank() },
                        address = cleanAddress,
                        notes = cleanNotes,
                        createdAt = now,
                        updatedAt = now
                    )
                    customerDao.insert(entity)
                    auditDao.insertAuditLog(
                        AuditLogEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shopId,
                            actorUserId = actorUserId,
                            action = "CREATE_CUSTOMER",
                            entityType = "CUSTOMER",
                            entityId = entity.id,
                            summary = "Customer added: ${cleanName ?: cleanMobile ?: code}",
                            createdAt = now
                        )
                    )
                    saved = entity
                }
                saved!!
            } else {
                val updated = existingCustomer.copy(
                    name = cleanName,
                    mobileNumber = cleanMobile,
                    nidNumber = cleanNid,
                    photoPath = form.photoPath?.takeIf { it.isNotBlank() },
                    address = cleanAddress,
                    notes = cleanNotes,
                    updatedAt = now
                )
                db.withTransaction {
                    customerDao.update(updated)
                    auditDao.insertAuditLog(
                        AuditLogEntity(
                            id = UUID.randomUUID().toString(),
                            shopId = shopId,
                            actorUserId = actorUserId,
                            action = "UPDATE_CUSTOMER",
                            entityType = "CUSTOMER",
                            entityId = updated.id,
                            summary = "Customer updated: ${cleanName ?: cleanMobile ?: updated.customerCode}",
                            createdAt = now
                        )
                    )
                }
                updated
            }
        }
    }

    suspend fun archiveCustomer(
        shopId: String,
        actorUserId: String,
        customer: CustomerEntity
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(customer.transactionCount == 0 && customer.currentDuePaisa == 0L) {
                "Cannot archive customer with financial records"
            }
            val now = DateTimeUtil.nowEpochMillis()
            db.withTransaction {
                customerDao.archive(shopId, customer.id, now)
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        shopId = shopId,
                        actorUserId = actorUserId,
                        action = "ARCHIVE_CUSTOMER",
                        entityType = "CUSTOMER",
                        entityId = customer.id,
                        summary = "Customer archived: ${customer.customerCode}",
                        createdAt = now
                    )
                )
            }
        }
    }
}
