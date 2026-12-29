package com.example.security

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.JournalEntry
import com.example.data.model.JournalEntryType
import com.example.data.model.JournalLine
import com.example.data.model.Loan
import com.example.data.model.LoanPayment
import com.example.data.model.LoanStatus
import com.example.data.model.LoanType
import com.example.data.model.PendingTransaction
import com.example.data.model.PendingTxStatus
import com.example.data.model.SavingsGoal
import com.example.data.model.SubCategory
import com.example.data.model.Transaction
import com.example.data.model.TransactionRevision
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceBackupSnapshot
import org.json.JSONArray
import org.json.JSONObject
import android.util.Base64
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class BackupRestorePreview(
    val createdAt: Long,
    val accountCount: Int,
    val transactionCount: Int,
    val loanCount: Int,
    val budgetCount: Int,
    val goalCount: Int,
    val journalEntryCount: Int,
    val snapshot: FinanceBackupSnapshot
)

sealed interface BackupResult<out T> {
    data class Success<T>(val value: T) : BackupResult<T>
    data class Error(val message: String) : BackupResult<Nothing>
}

/**
 * Password-protected, AES-256-GCM encrypted local backup manager with SHA-256 integrity
 * verification. Zero broad storage permissions needed (uses FileProvider + OpenDocument).
 */
object EncryptedBackupManager {
    private const val ENVELOPE_FORMAT = "FINANCE_MANAGER_ENC_BACKUP"
    private const val ENVELOPE_VERSION = 1
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    fun createEncryptedBackup(snapshot: FinanceBackupSnapshot, password: String): BackupResult<String> {
        if (password.length < 6) {
            return BackupResult.Error("Backup password must be at least 6 characters")
        }
        return try {
            val payloadJson = serializeSnapshot(snapshot).toString()
            val payloadBytes = payloadJson.toByteArray(Charsets.UTF_8)
            val checksum = sha256Hex(payloadBytes)

            val random = SecureRandom()
            val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
            val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }

            val key = deriveAesKey(password, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val cipherBytes = cipher.doFinal(payloadBytes)

            val envelope = JSONObject().apply {
                put("format", ENVELOPE_FORMAT)
                put("version", ENVELOPE_VERSION)
                put("createdAt", snapshot.createdAt)
                put("kdf", "PBKDF2WithHmacSHA256")
                put("iterations", PBKDF2_ITERATIONS)
                put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
                put("sha256", checksum)
                put("ciphertext", Base64.encodeToString(cipherBytes, Base64.NO_WRAP))
            }
            BackupResult.Success(envelope.toString(2))
        } catch (e: Exception) {
            BackupResult.Error("Failed to encrypt backup: ${e.message ?: "unknown error"}")
        }
    }

    fun decryptAndValidateBackup(
        envelopeJson: String,
        password: String
    ): BackupResult<BackupRestorePreview> {
        if (password.isBlank()) {
            return BackupResult.Error("Please enter the backup password")
        }
        return try {
            val envelope = JSONObject(envelopeJson)
            if (envelope.optString("format") != ENVELOPE_FORMAT) {
                return BackupResult.Error("Invalid backup file format")
            }
            val version = envelope.optInt("version", -1)
            if (version != ENVELOPE_VERSION) {
                return BackupResult.Error("Unsupported backup version ($version)")
            }
            val iterations = envelope.optInt("iterations", PBKDF2_ITERATIONS)
            if (iterations < 10_000 || iterations > 1_000_000) {
                return BackupResult.Error("Invalid key derivation parameters")
            }
            val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
            val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
            val expectedHash = envelope.getString("sha256")
            val cipherBytes = Base64.decode(envelope.getString("ciphertext"), Base64.NO_WRAP)

            val key = deriveAesKey(password, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(cipherBytes)

            val actualHash = sha256Hex(plainBytes)
            if (!MessageDigest.isEqual(
                    expectedHash.toByteArray(Charsets.UTF_8),
                    actualHash.toByteArray(Charsets.UTF_8)
                )
            ) {
                return BackupResult.Error("Integrity check failed: backup file appears corrupted or tampered")
            }

            val snapshot = deserializeSnapshot(JSONObject(String(plainBytes, Charsets.UTF_8)))
            BackupResult.Success(
                BackupRestorePreview(
                    createdAt = snapshot.createdAt,
                    accountCount = snapshot.accounts.size,
                    transactionCount = snapshot.transactions.size,
                    loanCount = snapshot.loans.size,
                    budgetCount = snapshot.budgets.size,
                    goalCount = snapshot.savingsGoals.size,
                    journalEntryCount = snapshot.journalEntries.size,
                    snapshot = snapshot
                )
            )
        } catch (_: javax.crypto.AEADBadTagException) {
            BackupResult.Error("Incorrect password or corrupted backup file")
        } catch (e: Exception) {
            BackupResult.Error("Unable to read backup: ${e.message ?: "invalid file"}")
        }
    }

    fun writeBackupToCacheFile(context: Context, encryptedJson: String): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val file = File(dir, "FinanceManager_Backup_$stamp.fmbak")
        file.writeText(encryptedJson, Charsets.UTF_8)
        return file
    }

    fun shareBackupFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Finance Manager Encrypted Backup")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Save or Share Encrypted Backup"))
    }

    private fun deriveAesKey(
        password: String,
        salt: ByteArray,
        iterations: Int = PBKDF2_ITERATIONS
    ): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val bytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(bytes, "AES")
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun serializeSnapshot(s: FinanceBackupSnapshot): JSONObject = JSONObject().apply {
        put("formatVersion", s.formatVersion)
        put("createdAt", s.createdAt)
        put("accounts", JSONArray().apply {
            s.accounts.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("nameBn", a.nameBn)
                    put("type", a.type.name)
                    put("initialBalance", a.initialBalance)
                    put("openingBalanceDate", a.openingBalanceDate)
                    put("colorHex", a.colorHex)
                    put("iconName", a.iconName)
                    put("isArchived", a.isArchived)
                    put("last4Digits", a.last4Digits)
                    put("senderKeywords", a.senderKeywords)
                    put("createdAt", a.createdAt)
                })
            }
        })
        put("categories", JSONArray().apply {
            s.categories.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("nameBn", c.nameBn)
                    put("type", c.type.name)
                    put("iconName", c.iconName)
                    put("colorHex", c.colorHex)
                    put("isDefault", c.isDefault)
                })
            }
        })
        put("subCategories", JSONArray().apply {
            s.subCategories.forEach { sc ->
                put(JSONObject().apply {
                    put("id", sc.id)
                    put("categoryId", sc.categoryId)
                    put("name", sc.name)
                    put("nameBn", sc.nameBn)
                })
            }
        })
        put("transactions", JSONArray().apply {
            s.transactions.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("type", t.type.name)
                    put("amount", t.amount)
                    put("accountId", t.accountId)
                    if (t.toAccountId != null) put("toAccountId", t.toAccountId)
                    if (t.categoryId != null) put("categoryId", t.categoryId)
                    put("date", t.date)
                    put("note", t.note)
                    put("isLoanRelated", t.isLoanRelated)
                    if (t.loanId != null) put("loanId", t.loanId)
                })
            }
        })
        put("loans", JSONArray().apply {
            s.loans.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("personName", l.personName)
                    put("phone", l.phone)
                    put("type", l.type.name)
                    put("principalAmount", l.principalAmount)
                    put("paidAmount", l.paidAmount)
                    put("accountId", l.accountId)
                    if (l.dueDate != null) put("dueDate", l.dueDate)
                    put("note", l.note)
                    put("status", l.status.name)
                    put("date", l.date)
                    put("createdAt", l.createdAt)
                })
            }
        })
        put("loanPayments", JSONArray().apply {
            s.loanPayments.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("loanId", p.loanId)
                    put("amount", p.amount)
                    put("accountId", p.accountId)
                    put("date", p.date)
                    put("note", p.note)
                })
            }
        })
        put("budgets", JSONArray().apply {
            s.budgets.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("categoryId", b.categoryId)
                    put("monthYear", b.monthYear)
                    put("amount", b.amount)
                })
            }
        })
        put("savingsGoals", JSONArray().apply {
            s.savingsGoals.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("nameBn", g.nameBn)
                    put("targetAmount", g.targetAmount)
                    put("currentAmount", g.currentAmount)
                    if (g.targetDate != null) put("targetDate", g.targetDate)
                    put("colorHex", g.colorHex)
                    put("iconName", g.iconName)
                    put("isCompleted", g.isCompleted)
                    put("createdAt", g.createdAt)
                })
            }
        })
        put("pendingTransactions", JSONArray().apply {
            s.pendingTransactions.forEach { pt ->
                put(JSONObject().apply {
                    put("id", pt.id)
                    put("sourceApp", pt.sourceApp)
                    put("senderTitle", pt.senderTitle)
                    put("type", pt.type.name)
                    put("amount", pt.amount)
                    put("fee", pt.fee)
                    if (pt.matchedAccountId != null) put("matchedAccountId", pt.matchedAccountId)
                    if (pt.matchedToAccountId != null) put("matchedToAccountId", pt.matchedToAccountId)
                    if (pt.suggestedCategoryId != null) put("suggestedCategoryId", pt.suggestedCategoryId)
                    put("accountLast4", pt.accountLast4)
                    put("trxId", pt.trxId)
                    if (pt.reportedBalance != null) put("reportedBalance", pt.reportedBalance)
                    put("note", pt.note)
                    put("snippet", pt.snippet)
                    put("confidence", pt.confidence)
                    put("status", pt.status.name)
                    put("dedupKey", pt.dedupKey)
                    put("detectedAt", pt.detectedAt)
                    put("merchantKey", pt.merchantKey)
                    if (pt.postedTransactionId != null) put("postedTransactionId", pt.postedTransactionId)
                    if (pt.feeTransactionId != null) put("feeTransactionId", pt.feeTransactionId)
                })
            }
        })
        put("journalEntries", JSONArray().apply {
            s.journalEntries.forEach { je ->
                put(JSONObject().apply {
                    put("id", je.id)
                    put("entryType", je.entryType.name)
                    put("referenceType", je.referenceType)
                    put("referenceId", je.referenceId)
                    put("description", je.description)
                    put("date", je.date)
                    if (je.reversalOfEntryId != null) put("reversalOfEntryId", je.reversalOfEntryId)
                    put("createdAt", je.createdAt)
                })
            }
        })
        put("journalLines", JSONArray().apply {
            s.journalLines.forEach { jl ->
                put(JSONObject().apply {
                    put("id", jl.id)
                    put("journalEntryId", jl.journalEntryId)
                    put("ledgerAccountCode", jl.ledgerAccountCode)
                    if (jl.walletAccountId != null) put("walletAccountId", jl.walletAccountId)
                    put("debitPoysha", jl.debitPoysha)
                    put("creditPoysha", jl.creditPoysha)
                    put("memo", jl.memo)
                })
            }
        })
        put("transactionRevisions", JSONArray().apply {
            s.transactionRevisions.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("transactionId", r.transactionId)
                    put("action", r.action)
                    put("previousType", r.previousType)
                    put("previousAmountPoysha", r.previousAmountPoysha)
                    put("previousAccountId", r.previousAccountId)
                    if (r.previousToAccountId != null) put("previousToAccountId", r.previousToAccountId)
                    if (r.previousCategoryId != null) put("previousCategoryId", r.previousCategoryId)
                    put("previousNote", r.previousNote)
                    if (r.newAmountPoysha != null) put("newAmountPoysha", r.newAmountPoysha)
                    if (r.newNote != null) put("newNote", r.newNote)
                    if (r.journalReversalEntryId != null) put("journalReversalEntryId", r.journalReversalEntryId)
                    put("reason", r.reason)
                    put("createdAt", r.createdAt)
                })
            }
        })
    }

    private fun deserializeSnapshot(o: JSONObject): FinanceBackupSnapshot {
        fun optLongOrNull(j: JSONObject, key: String): Long? =
            if (j.has(key) && !j.isNull(key)) j.getLong(key) else null

        fun optDoubleOrNull(j: JSONObject, key: String): Double? =
            if (j.has(key) && !j.isNull(key)) j.getDouble(key) else null

        fun optStringOrNull(j: JSONObject, key: String): String? =
            if (j.has(key) && !j.isNull(key)) j.getString(key) else null

        val accounts = o.optJSONArray("accounts").toList { j ->
            Account(
                id = j.getLong("id"),
                name = j.getString("name"),
                nameBn = j.optString("nameBn", j.getString("name")),
                type = AccountType.valueOf(j.getString("type")),
                initialBalance = j.getDouble("initialBalance"),
                openingBalanceDate = j.optLong("openingBalanceDate", 0L),
                colorHex = j.optString("colorHex", "#0F5132"),
                iconName = j.optString("iconName", "account_balance_wallet"),
                isArchived = j.optBoolean("isArchived", false),
                last4Digits = j.optString("last4Digits", ""),
                senderKeywords = j.optString("senderKeywords", ""),
                createdAt = j.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val categories = o.optJSONArray("categories").toList { j ->
            Category(
                id = j.getLong("id"),
                name = j.getString("name"),
                nameBn = j.optString("nameBn", j.getString("name")),
                type = CategoryType.valueOf(j.getString("type")),
                iconName = j.optString("iconName", "category"),
                colorHex = j.optString("colorHex", "#37474F"),
                isDefault = j.optBoolean("isDefault", false)
            )
        }
        val subCategories = o.optJSONArray("subCategories").toList { j ->
            SubCategory(
                id = j.getLong("id"),
                categoryId = j.getLong("categoryId"),
                name = j.getString("name"),
                nameBn = j.optString("nameBn", j.getString("name"))
            )
        }
        val transactions = o.optJSONArray("transactions").toList { j ->
            Transaction(
                id = j.getLong("id"),
                type = TransactionType.valueOf(j.getString("type")),
                amount = j.getDouble("amount"),
                accountId = j.getLong("accountId"),
                toAccountId = optLongOrNull(j, "toAccountId"),
                categoryId = optLongOrNull(j, "categoryId"),
                date = j.getLong("date"),
                note = j.optString("note", ""),
                isLoanRelated = j.optBoolean("isLoanRelated", false),
                loanId = optLongOrNull(j, "loanId")
            )
        }
        val loans = o.optJSONArray("loans").toList { j ->
            Loan(
                id = j.getLong("id"),
                personName = j.getString("personName"),
                phone = j.optString("phone", ""),
                type = LoanType.valueOf(j.getString("type")),
                principalAmount = j.getDouble("principalAmount"),
                paidAmount = j.optDouble("paidAmount", 0.0),
                accountId = j.getLong("accountId"),
                dueDate = optLongOrNull(j, "dueDate"),
                note = j.optString("note", ""),
                status = LoanStatus.valueOf(j.optString("status", LoanStatus.ACTIVE.name)),
                date = j.optLong("date", System.currentTimeMillis()),
                createdAt = j.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val loanPayments = o.optJSONArray("loanPayments").toList { j ->
            LoanPayment(
                id = j.getLong("id"),
                loanId = j.getLong("loanId"),
                amount = j.getDouble("amount"),
                accountId = j.getLong("accountId"),
                date = j.getLong("date"),
                note = j.optString("note", "")
            )
        }
        val budgets = o.optJSONArray("budgets").toList { j ->
            Budget(
                id = j.getLong("id"),
                categoryId = j.getLong("categoryId"),
                monthYear = j.getString("monthYear"),
                amount = j.getDouble("amount")
            )
        }
        val savingsGoals = o.optJSONArray("savingsGoals").toList { j ->
            SavingsGoal(
                id = j.getLong("id"),
                name = j.getString("name"),
                nameBn = j.optString("nameBn", j.getString("name")),
                targetAmount = j.getDouble("targetAmount"),
                currentAmount = j.optDouble("currentAmount", 0.0),
                targetDate = optLongOrNull(j, "targetDate"),
                colorHex = j.optString("colorHex", "#0F5132"),
                iconName = j.optString("iconName", "savings"),
                isCompleted = j.optBoolean("isCompleted", false),
                createdAt = j.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val pendingTransactions = o.optJSONArray("pendingTransactions").toList { j ->
            PendingTransaction(
                id = j.getLong("id"),
                sourceApp = j.getString("sourceApp"),
                senderTitle = j.optString("senderTitle", ""),
                type = TransactionType.valueOf(j.getString("type")),
                amount = j.getDouble("amount"),
                fee = j.optDouble("fee", 0.0),
                matchedAccountId = optLongOrNull(j, "matchedAccountId"),
                matchedToAccountId = optLongOrNull(j, "matchedToAccountId"),
                suggestedCategoryId = optLongOrNull(j, "suggestedCategoryId"),
                accountLast4 = j.optString("accountLast4", ""),
                trxId = j.optString("trxId", ""),
                reportedBalance = optDoubleOrNull(j, "reportedBalance"),
                note = j.optString("note", ""),
                snippet = j.optString("snippet", ""),
                confidence = j.optInt("confidence", 80),
                status = PendingTxStatus.valueOf(j.optString("status", PendingTxStatus.PENDING.name)),
                dedupKey = j.getString("dedupKey"),
                detectedAt = j.optLong("detectedAt", System.currentTimeMillis()),
                merchantKey = j.optString("merchantKey", ""),
                postedTransactionId = optLongOrNull(j, "postedTransactionId"),
                feeTransactionId = optLongOrNull(j, "feeTransactionId")
            )
        }
        val journalEntries = o.optJSONArray("journalEntries").toList { j ->
            JournalEntry(
                id = j.getLong("id"),
                entryType = JournalEntryType.valueOf(j.getString("entryType")),
                referenceType = j.getString("referenceType"),
                referenceId = j.getLong("referenceId"),
                description = j.optString("description", ""),
                date = j.getLong("date"),
                reversalOfEntryId = optLongOrNull(j, "reversalOfEntryId"),
                createdAt = j.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val journalLines = o.optJSONArray("journalLines").toList { j ->
            JournalLine(
                id = j.getLong("id"),
                journalEntryId = j.getLong("journalEntryId"),
                ledgerAccountCode = j.getString("ledgerAccountCode"),
                walletAccountId = optLongOrNull(j, "walletAccountId"),
                debitPoysha = j.optLong("debitPoysha", 0L),
                creditPoysha = j.optLong("creditPoysha", 0L),
                memo = j.optString("memo", "")
            )
        }
        val revisions = o.optJSONArray("transactionRevisions").toList { j ->
            TransactionRevision(
                id = j.getLong("id"),
                transactionId = j.getLong("transactionId"),
                action = j.getString("action"),
                previousType = j.getString("previousType"),
                previousAmountPoysha = j.getLong("previousAmountPoysha"),
                previousAccountId = j.getLong("previousAccountId"),
                previousToAccountId = optLongOrNull(j, "previousToAccountId"),
                previousCategoryId = optLongOrNull(j, "previousCategoryId"),
                previousNote = j.optString("previousNote", ""),
                newAmountPoysha = optLongOrNull(j, "newAmountPoysha"),
                newNote = optStringOrNull(j, "newNote"),
                journalReversalEntryId = optLongOrNull(j, "journalReversalEntryId"),
                reason = j.optString("reason", ""),
                createdAt = j.optLong("createdAt", System.currentTimeMillis())
            )
        }

        return FinanceBackupSnapshot(
            formatVersion = o.optInt("formatVersion", 1),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            accounts = accounts,
            categories = categories,
            subCategories = subCategories,
            transactions = transactions,
            loans = loans,
            loanPayments = loanPayments,
            budgets = budgets,
            savingsGoals = savingsGoals,
            pendingTransactions = pendingTransactions,
            journalEntries = journalEntries,
            journalLines = journalLines,
            transactionRevisions = revisions
        )
    }

    private fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val list = ArrayList<T>(length())
        for (i in 0 until length()) {
            list.add(mapper(getJSONObject(i)))
        }
        return list
    }
}
