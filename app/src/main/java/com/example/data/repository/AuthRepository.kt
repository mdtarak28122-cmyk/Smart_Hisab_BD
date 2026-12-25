package com.example.data.repository

import com.example.core.security.SecurityUtil
import com.example.core.util.DateTimeUtil
import com.example.data.local.AuditLogEntity
import com.example.data.local.StatsAndAuditDao
import com.example.data.local.UserDao
import com.example.data.local.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface AuthResult {
    data class Success(val user: UserEntity, val generatedRecoveryCode: String? = null) : AuthResult
    data class LockedOut(val remainingSeconds: Long) : AuthResult
    data class Error(val reason: AuthErrorReason) : AuthResult
}

enum class AuthErrorReason {
    INVALID_CREDENTIALS,
    DUPLICATE_USERNAME,
    SHORT_PASSWORD,
    PASSWORD_MISMATCH,
    INVALID_RECOVERY_CODE,
    INVALID_PIN_FORMAT,
    EMPTY_FIELDS,
    INVALID_EMAIL,
    EMAIL_NOT_FOUND,
    INVALID_OR_EXPIRED_OTP
}

class AuthRepository(
    private val userDao: UserDao,
    private val auditDao: StatsAndAuditDao
) {
    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 60_000L
    }

    fun observeUser(userId: String): Flow<UserEntity?> = userDao.observeById(userId)

    suspend fun getUserById(userId: String): UserEntity? = userDao.getById(userId)

    suspend fun hasAnyUser(): Boolean = withContext(Dispatchers.IO) { userDao.countUsers() > 0 }

    suspend fun register(
        fullName: String,
        username: String,
        email: String?,
        password: String,
        confirmPassword: String,
        role: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanName = fullName.trim()
        val cleanUsername = username.trim().lowercase()
        val cleanEmail = email?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

        if (cleanName.isEmpty() || cleanUsername.isEmpty() || password.isEmpty()) {
            return@withContext AuthResult.Error(AuthErrorReason.EMPTY_FIELDS)
        }
        if (password.length < 6) {
            return@withContext AuthResult.Error(AuthErrorReason.SHORT_PASSWORD)
        }
        if (password != confirmPassword) {
            return@withContext AuthResult.Error(AuthErrorReason.PASSWORD_MISMATCH)
        }
        if (userDao.findByIdentifier(cleanUsername) != null ||
            (cleanEmail != null && userDao.findByIdentifier(cleanEmail) != null)
        ) {
            return@withContext AuthResult.Error(AuthErrorReason.DUPLICATE_USERNAME)
        }

        val now = DateTimeUtil.nowEpochMillis()
        val passwordSalt = SecurityUtil.generateSalt()
        val passwordHash = SecurityUtil.hashSecret(password, passwordSalt)
        val recoveryCode = SecurityUtil.generateRecoveryCode()
        val recoverySalt = SecurityUtil.generateSalt()
        val recoveryHash = SecurityUtil.hashSecret(recoveryCode, recoverySalt)

        val user = UserEntity(
            id = UUID.randomUUID().toString(),
            username = cleanUsername,
            email = cleanEmail,
            fullName = cleanName,
            role = role,
            passwordHash = passwordHash,
            passwordSalt = passwordSalt,
            recoveryCodeHash = recoveryHash,
            recoveryCodeSalt = recoverySalt,
            createdAt = now,
            updatedAt = now
        )
        userDao.insert(user)
        auditDao.insertAuditLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                actorUserId = user.id,
                action = "REGISTER",
                entityType = "USER",
                entityId = user.id,
                summary = "Account registered: ${user.username} (${user.role})",
                createdAt = now
            )
        )
        AuthResult.Success(user, generatedRecoveryCode = recoveryCode)
    }

    suspend fun login(identifier: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanId = identifier.trim()
        if (cleanId.isEmpty() || password.isEmpty()) {
            return@withContext AuthResult.Error(AuthErrorReason.EMPTY_FIELDS)
        }
        val user = userDao.findByIdentifier(cleanId)
            ?: return@withContext AuthResult.Error(AuthErrorReason.INVALID_CREDENTIALS)

        val now = DateTimeUtil.nowEpochMillis()
        if (user.lockedUntil > now) {
            val remaining = ((user.lockedUntil - now) + 999L) / 1000L
            return@withContext AuthResult.LockedOut(remaining)
        }

        val ok = SecurityUtil.verifySecret(password, user.passwordSalt, user.passwordHash)
        if (!ok) {
            val attempts = user.failedAttempts + 1
            val lockedUntil = if (attempts >= MAX_FAILED_ATTEMPTS) now + LOCKOUT_DURATION_MS else 0L
            userDao.updateLockout(user.id, attempts, lockedUntil, now)
            if (lockedUntil > now) {
                return@withContext AuthResult.LockedOut(LOCKOUT_DURATION_MS / 1000L)
            }
            return@withContext AuthResult.Error(AuthErrorReason.INVALID_CREDENTIALS)
        }

        userDao.updateLockout(user.id, 0, 0L, now)
        auditDao.insertAuditLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                actorUserId = user.id,
                action = "LOGIN",
                entityType = "USER",
                entityId = user.id,
                summary = "Signed in: ${user.username}",
                createdAt = now
            )
        )
        AuthResult.Success(user.copy(failedAttempts = 0, lockedUntil = 0L))
    }

    suspend fun setPin(userId: String, pin: String): AuthResult = withContext(Dispatchers.IO) {
        val clean = pin.trim()
        if (clean.length !in 4..6 || !clean.all { it.isDigit() }) {
            return@withContext AuthResult.Error(AuthErrorReason.INVALID_PIN_FORMAT)
        }
        val user = userDao.getById(userId) ?: return@withContext AuthResult.Error(AuthErrorReason.INVALID_CREDENTIALS)
        val salt = SecurityUtil.generateSalt()
        val hash = SecurityUtil.hashSecret(clean, salt)
        val now = DateTimeUtil.nowEpochMillis()
        userDao.updatePin(userId, hash, salt, now)
        auditDao.insertAuditLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                actorUserId = userId,
                action = "PIN_UPDATED",
                entityType = "USER",
                entityId = userId,
                summary = "Security PIN configured",
                createdAt = now
            )
        )
        AuthResult.Success(user.copy(pinHash = hash, pinSalt = salt, updatedAt = now))
    }

    suspend fun verifyPin(userId: String, pin: String): AuthResult = withContext(Dispatchers.IO) {
        val user = userDao.getById(userId) ?: return@withContext AuthResult.Error(AuthErrorReason.INVALID_CREDENTIALS)
        val now = DateTimeUtil.nowEpochMillis()
        if (user.lockedUntil > now) {
            return@withContext AuthResult.LockedOut(((user.lockedUntil - now) + 999L) / 1000L)
        }
        val pinHash = user.pinHash ?: return@withContext AuthResult.Error(AuthErrorReason.INVALID_CREDENTIALS)
        val pinSalt = user.pinSalt ?: return@withContext AuthResult.Error(AuthErrorReason.INVALID_CREDENTIALS)
        val ok = SecurityUtil.verifySecret(pin.trim(), pinSalt, pinHash)
        if (!ok) {
            val attempts = user.failedAttempts + 1
            val lockedUntil = if (attempts >= MAX_FAILED_ATTEMPTS) now + LOCKOUT_DURATION_MS else 0L
            userDao.updateLockout(user.id, attempts, lockedUntil, now)
            return@withContext if (lockedUntil > now) {
                AuthResult.LockedOut(LOCKOUT_DURATION_MS / 1000L)
            } else {
                AuthResult.Error(AuthErrorReason.INVALID_CREDENTIALS)
            }
        }
        userDao.updateLockout(user.id, 0, 0L, now)
        AuthResult.Success(user.copy(failedAttempts = 0, lockedUntil = 0L))
    }

    suspend fun resetPassword(
        identifier: String,
        recoveryCode: String,
        newPassword: String,
        confirmPassword: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanId = identifier.trim()
        val cleanCode = recoveryCode.trim().uppercase()
        if (cleanId.isEmpty() || cleanCode.isEmpty() || newPassword.isEmpty()) {
            return@withContext AuthResult.Error(AuthErrorReason.EMPTY_FIELDS)
        }
        if (newPassword.length < 6) {
            return@withContext AuthResult.Error(AuthErrorReason.SHORT_PASSWORD)
        }
        if (newPassword != confirmPassword) {
            return@withContext AuthResult.Error(AuthErrorReason.PASSWORD_MISMATCH)
        }
        val user = userDao.findByIdentifier(cleanId)
            ?: return@withContext AuthResult.Error(AuthErrorReason.INVALID_RECOVERY_CODE)
        val ok = SecurityUtil.verifySecret(cleanCode, user.recoveryCodeSalt, user.recoveryCodeHash)
        if (!ok) {
            return@withContext AuthResult.Error(AuthErrorReason.INVALID_RECOVERY_CODE)
        }
        val salt = SecurityUtil.generateSalt()
        val hash = SecurityUtil.hashSecret(newPassword, salt)
        val now = DateTimeUtil.nowEpochMillis()
        userDao.updatePassword(user.id, hash, salt, now)
        auditDao.insertAuditLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                actorUserId = user.id,
                action = "PASSWORD_RESET",
                entityType = "USER",
                entityId = user.id,
                summary = "Password reset via recovery code",
                createdAt = now
            )
        )
        AuthResult.Success(user.copy(passwordHash = hash, passwordSalt = salt, failedAttempts = 0, lockedUntil = 0L))
    }

    suspend fun requestEmailResetOtp(email: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.isNotEmpty() && cleanEmail.contains("@") && cleanEmail.contains(".")) {
                "INVALID_EMAIL"
            }
            val user = userDao.findByIdentifier(cleanEmail)
                ?: error("EMAIL_NOT_FOUND")
            require(!user.email.isNullOrBlank()) { "EMAIL_NOT_FOUND" }

            val secureRandom = java.security.SecureRandom()
            val otp = (100000 + secureRandom.nextInt(900000)).toString()
            val salt = SecurityUtil.generateSalt()
            val hash = SecurityUtil.hashSecret(otp, salt)
            val now = DateTimeUtil.nowEpochMillis()
            val expiresAt = now + 10 * 60 * 1000L // 10 minutes
            userDao.updateResetOtp(user.id, hash, salt, expiresAt, now)
            auditDao.insertAuditLog(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    actorUserId = user.id,
                    action = "EMAIL_RESET_REQUEST",
                    entityType = "USER",
                    entityId = user.id,
                    summary = "Password reset requested for ${user.email}",
                    createdAt = now
                )
            )
            otp
        }
    }

    suspend fun resetPasswordWithEmailOtp(
        email: String,
        otp: String,
        newPassword: String,
        confirmPassword: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val cleanOtp = DateTimeUtil.normalizeDigits(otp.trim())
        if (cleanEmail.isEmpty() || cleanOtp.isEmpty() || newPassword.isEmpty()) {
            return@withContext AuthResult.Error(AuthErrorReason.EMPTY_FIELDS)
        }
        if (newPassword.length < 6) {
            return@withContext AuthResult.Error(AuthErrorReason.SHORT_PASSWORD)
        }
        if (newPassword != confirmPassword) {
            return@withContext AuthResult.Error(AuthErrorReason.PASSWORD_MISMATCH)
        }
        val user = userDao.findByIdentifier(cleanEmail)
            ?: return@withContext AuthResult.Error(AuthErrorReason.EMAIL_NOT_FOUND)
        val now = DateTimeUtil.nowEpochMillis()
        val hash = user.resetOtpHash
        val salt = user.resetOtpSalt
        if (hash.isNullOrBlank() || salt.isNullOrBlank() || user.resetOtpExpiresAt < now || user.resetOtpAttempts >= MAX_FAILED_ATTEMPTS) {
            return@withContext AuthResult.Error(AuthErrorReason.INVALID_OR_EXPIRED_OTP)
        }
        val ok = SecurityUtil.verifySecret(cleanOtp, salt, hash)
        if (!ok) {
            userDao.updateResetOtpAttempts(user.id, user.resetOtpAttempts + 1, now)
            return@withContext AuthResult.Error(AuthErrorReason.INVALID_OR_EXPIRED_OTP)
        }
        val newSalt = SecurityUtil.generateSalt()
        val newHash = SecurityUtil.hashSecret(newPassword, newSalt)
        userDao.updatePassword(user.id, newHash, newSalt, now)
        auditDao.insertAuditLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                actorUserId = user.id,
                action = "PASSWORD_RESET_EMAIL",
                entityType = "USER",
                entityId = user.id,
                summary = "Password reset via email OTP (${user.email})",
                createdAt = now
            )
        )
        AuthResult.Success(
            user.copy(
                passwordHash = newHash,
                passwordSalt = newSalt,
                resetOtpHash = null,
                resetOtpSalt = null,
                resetOtpExpiresAt = 0L,
                resetOtpAttempts = 0,
                failedAttempts = 0,
                lockedUntil = 0L
            )
        )
    }

    suspend fun updateUserEmail(userId: String, newEmail: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = newEmail.trim().lowercase()
            require(clean.isNotEmpty() && clean.contains("@") && clean.contains(".")) {
                "Enter a valid email address"
            }
            val existing = userDao.findByIdentifier(clean)
            require(existing == null || existing.id == userId) {
                "This email is already linked to another account"
            }
            val now = DateTimeUtil.nowEpochMillis()
            userDao.updateEmail(userId, clean, now)
            auditDao.insertAuditLog(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    actorUserId = userId,
                    action = "EMAIL_UPDATED",
                    entityType = "USER",
                    entityId = userId,
                    summary = "Account email updated: $clean",
                    createdAt = now
                )
            )
            clean
        }
    }
}
