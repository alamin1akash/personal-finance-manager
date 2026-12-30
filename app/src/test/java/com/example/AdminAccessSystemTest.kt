package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.cloud.AdminAuditRecord
import com.example.cloud.AdminAuthManager
import com.example.cloud.AdminAuthState
import com.example.cloud.AdminFamilyOverview
import com.example.cloud.AdminFamilySummary
import com.example.cloud.AdminGateway
import com.example.cloud.AdminMemberSummary
import com.example.cloud.AdminSessionStore
import com.example.cloud.AdminSystemStatus
import com.example.cloud.AdminWalletSummary
import com.example.cloud.AppAccessRole
import com.example.cloud.CloudSession
import com.example.cloud.SecureSessionStore
import com.example.cloud.VerifiedRoleInfo
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.AllowanceRequest
import com.example.data.model.AllowanceRequestStatus
import com.example.data.model.Category
import com.example.data.model.CategoryType
import com.example.data.model.FamilyMember
import com.example.data.model.FamilyRole
import com.example.data.model.MoneyRequest
import com.example.data.model.MoneyRequestStatus
import com.example.data.model.Transaction
import com.example.data.model.TransactionDetail
import com.example.data.model.TransactionType
import com.example.data.model.WalletOwnershipMode
import com.example.ui.screens.FamilyReportCalculator
import com.example.ui.screens.FamilyReportPeriod
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminAccessSystemTest {

    private lateinit var context: Context
    private lateinit var adminStore: AdminSessionStore
    private lateinit var familyStore: SecureSessionStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        adminStore = AdminSessionStore(context)
        familyStore = SecureSessionStore(context)
        adminStore.clearSession()
        familyStore.clearSession()
    }

    private class FakeAdminGateway(
        override val isConfigured: Boolean = true
    ) : AdminGateway {
        var nextSession: CloudSession? = null
        var nextRole: VerifiedRoleInfo = VerifiedRoleInfo("admin-1", AppAccessRole.SUPER_ADMIN, false)
        var refreshResult: Result<CloudSession> = Result.failure(IllegalStateException("Refresh expired"))
        var roleFetchError: Throwable? = null
        var logoutCalls = 0
        var signInCalls = 0
        val auditRecords = mutableListOf<AdminAuditRecord>()
        val families = mutableListOf(
            AdminFamilySummary("fam-1", "Rahman Family", "BDT", false, "owner-1", "Rahman", 3, 2, 150000L, "2026-12-01"),
            AdminFamilySummary("fam-2", "Karim Family", "BDT", false, "owner-2", "Karim", 2, 1, 75000L, "2026-12-05")
        )

        override suspend fun signInAdmin(email: String, password: String): Result<CloudSession> {
            signInCalls++
            return nextSession?.let { Result.success(it) }
                ?: Result.failure(IllegalArgumentException("Invalid credentials"))
        }

        override suspend fun refreshSession(refreshToken: String, maskedIdentity: String): Result<CloudSession> =
            refreshResult

        override suspend fun logout(accessToken: String): Result<Unit> {
            logoutCalls++
            return Result.success(Unit)
        }

        override suspend fun fetchMyAccessRole(accessToken: String): Result<VerifiedRoleInfo> {
            roleFetchError?.let { return Result.failure(it) }
            return Result.success(nextRole)
        }

        override suspend fun listFamilies(accessToken: String): Result<List<AdminFamilySummary>> {
            auditRecords.add(
                AdminAuditRecord(
                    id = "aud-${auditRecords.size + 1}",
                    adminUserId = nextRole.userId,
                    adminName = "Admin",
                    action = "ADMIN_LIST_FAMILIES",
                    targetFamilyId = "",
                    targetFamilyName = "",
                    targetUserId = "",
                    summary = "Listed all registered families",
                    createdAt = "2026-12-29T15:00:00Z"
                )
            )
            return Result.success(families.toList())
        }

        override suspend fun createFamily(accessToken: String, name: String, currency: String): Result<AdminFamilySummary> {
            if (nextRole.role != AppAccessRole.SUPER_ADMIN || nextRole.isRestricted) {
                return Result.failure(SecurityException("FORBIDDEN: SUPER_ADMIN access required"))
            }
            val clean = name.trim()
            if (clean.length < 2) {
                return Result.failure(IllegalArgumentException("Family name must be at least 2 characters"))
            }
            val created = AdminFamilySummary(
                id = "fam-${families.size + 1}",
                name = clean,
                currency = currency.trim().uppercase().ifBlank { "BDT" },
                isArchived = false,
                ownerUserId = nextRole.userId,
                ownerName = "Admin",
                activeMemberCount = 1L,
                sharedWalletCount = 0L,
                sharedBalancePoysha = 0L,
                createdAt = "2026-12-29T16:00:00Z"
            )
            families.add(created)
            auditRecords.add(
                AdminAuditRecord(
                    id = "aud-${auditRecords.size + 1}",
                    adminUserId = nextRole.userId,
                    adminName = "Admin",
                    action = "ADMIN_CREATE_FAMILY",
                    targetFamilyId = created.id,
                    targetFamilyName = created.name,
                    targetUserId = "",
                    summary = "Created family: ${created.name}",
                    createdAt = created.createdAt
                )
            )
            return Result.success(created)
        }

        override suspend fun getFamilyOverview(accessToken: String, familyId: String): Result<AdminFamilyOverview> {
            val fam = families.first { it.id == familyId }
            auditRecords.add(
                AdminAuditRecord(
                    id = "aud-${auditRecords.size + 1}",
                    adminUserId = nextRole.userId,
                    adminName = "Admin",
                    action = "ADMIN_VIEW_FAMILY",
                    targetFamilyId = fam.id,
                    targetFamilyName = fam.name,
                    targetUserId = "",
                    summary = "Accessed family overview: ${fam.name}",
                    createdAt = "2026-12-29T15:01:00Z"
                )
            )
            return Result.success(
                AdminFamilyOverview(
                    familyId = fam.id,
                    familyName = fam.name,
                    currency = fam.currency,
                    members = listOf(AdminMemberSummary("m1", fam.ownerUserId, fam.ownerName, "017***", "OWNER", "ACTIVE", false)),
                    wallets = listOf(AdminWalletSummary("w1", "Household Cash", "CASH", "SHARED", fam.sharedBalancePoysha, false)),
                    transactionCount = 12L,
                    pendingAllowances = 1L,
                    pendingRequests = 0L
                )
            )
        }

        override suspend fun setMemberRole(accessToken: String, familyId: String, targetUserId: String, newRole: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun removeFamilyMember(accessToken: String, familyId: String, targetUserId: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun setUserRestriction(accessToken: String, targetUserId: String, restricted: Boolean, reason: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun getSystemStatus(accessToken: String): Result<AdminSystemStatus> =
            Result.success(AdminSystemStatus(2, 5, 4, 1, 1, 0, auditRecords.size.toLong(), "2026-12-29T15:00:00Z"))

        override suspend fun getAuditLogs(accessToken: String, limit: Int): Result<List<AdminAuditRecord>> =
            Result.success(auditRecords.toList())
    }

    private fun validSession(userId: String = "admin-1", expiresInSec: Long = 3600L) = CloudSession(
        accessToken = "tok_$userId",
        refreshToken = "ref_$userId",
        userId = userId,
        phoneMasked = "a***@example.com",
        expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + expiresInSec
    )

    @Test
    fun superAdminLoginListsMultipleFamiliesLogsAuditAndLogoutClearsVault() = runTest {
        val gateway = FakeAdminGateway().apply {
            nextSession = validSession("admin-1")
            nextRole = VerifiedRoleInfo("admin-1", AppAccessRole.SUPER_ADMIN, false)
        }
        val manager = AdminAuthManager(adminStore, gateway)

        val result = manager.signInAsAdmin("admin@example.com", "StrongPass!1")
        assertTrue(result.isSuccess)
        assertTrue(manager.state.value is AdminAuthState.Authorized)
        assertTrue(manager.hasRestorableSession())

        val token = manager.getValidAccessToken()
        assertNotNull(token)

        val fams = gateway.listFamilies(token!!).getOrThrow()
        assertEquals(2, fams.size)

        val overview = gateway.getFamilyOverview(token, "fam-2").getOrThrow()
        assertEquals("Karim Family", overview.familyName)
        assertEquals(2, gateway.auditRecords.size)
        assertEquals("ADMIN_VIEW_FAMILY", gateway.auditRecords.last().action)
        assertEquals("fam-2", gateway.auditRecords.last().targetFamilyId)
        assertEquals("admin-1", gateway.auditRecords.last().adminUserId)

        manager.signOut()
        assertEquals(1, gateway.logoutCalls)
        assertNull(adminStore.loadSession())
        assertTrue(manager.state.value is AdminAuthState.SignedOut)
    }

    @Test
    fun unauthorizedFamilyOwnerAndMemberAreRejectedFromAdminLogin() = runTest {
        for (role in listOf(AppAccessRole.FAMILY_OWNER, AppAccessRole.FAMILY_MEMBER)) {
            val gateway = FakeAdminGateway().apply {
                nextSession = validSession("user-${role.name}")
                nextRole = VerifiedRoleInfo("user-${role.name}", role, false)
            }
            val manager = AdminAuthManager(adminStore, gateway)

            val result = manager.signInAsAdmin("user@example.com", "ValidPass123")
            assertTrue("Expected rejection for $role", result.isFailure)
            assertEquals("Must revoke remote session when role denied", 1, gateway.logoutCalls)
            assertNull("Admin vault must stay empty for $role", adminStore.loadSession())
            assertTrue(manager.state.value is AdminAuthState.Denied)
        }
    }

    @Test
    fun restrictedSuperAdminIsDenied() = runTest {
        val gateway = FakeAdminGateway().apply {
            nextSession = validSession("admin-restricted")
            nextRole = VerifiedRoleInfo("admin-restricted", AppAccessRole.SUPER_ADMIN, isRestricted = true, restrictionReason = "Suspended")
        }
        val manager = AdminAuthManager(adminStore, gateway)

        val result = manager.signInAsAdmin("admin@example.com", "StrongPass!1")
        assertTrue(result.isFailure)
        assertEquals(1, gateway.logoutCalls)
        assertNull(adminStore.loadSession())
        assertTrue(manager.state.value is AdminAuthState.Denied)
    }

    @Test
    fun expiredSessionClearsVaultWhenRefreshFailsOrRoleDowngraded() = runTest {
        // Case 1: Refresh fails
        adminStore.saveSession(validSession("admin-exp", expiresInSec = -120L))
        val failingGateway = FakeAdminGateway().apply {
            refreshResult = Result.failure(IllegalStateException("Refresh revoked"))
        }
        val failingManager = AdminAuthManager(adminStore, failingGateway)
        assertFalse(failingManager.hasRestorableSession())
        assertNull(failingManager.getValidAccessToken())
        assertNull(adminStore.loadSession())
        assertTrue(failingManager.state.value is AdminAuthState.SignedOut)

        // Case 2: Refresh succeeds but server downgraded role to FAMILY_MEMBER
        adminStore.saveSession(validSession("admin-downgraded", expiresInSec = -120L))
        val downgradedGateway = FakeAdminGateway().apply {
            refreshResult = Result.success(validSession("admin-downgraded", expiresInSec = 3600L))
            nextRole = VerifiedRoleInfo("admin-downgraded", AppAccessRole.FAMILY_MEMBER, false)
        }
        val downgradedManager = AdminAuthManager(adminStore, downgradedGateway)
        assertNull(downgradedManager.getValidAccessToken())
        assertNull(adminStore.loadSession())
        assertTrue(downgradedManager.state.value is AdminAuthState.Denied)
    }

    @Test
    fun familyVaultSessionNeverGrantsAdminAccess() = runTest {
        familyStore.saveSession(validSession("family-user-1"))
        val gateway = FakeAdminGateway()
        val adminManager = AdminAuthManager(adminStore, gateway)

        assertFalse(adminManager.hasRestorableSession())
        assertNull(adminManager.getValidAccessToken())
        assertTrue(adminManager.state.value is AdminAuthState.SignedOut)
    }

    @Test
    fun invalidEmailAndShortPasswordRejectedLocally() = runTest {
        val gateway = FakeAdminGateway()
        val manager = AdminAuthManager(adminStore, gateway)

        assertTrue(manager.signInAsAdmin("not-an-email", "StrongPass!1").isFailure)
        assertTrue(manager.signInAsAdmin("admin@example.com", "123").isFailure)
        assertEquals(0, gateway.signInCalls)
    }

    @Test
    fun superAdminCanCreateFamilyAndNonAdminsAreRejected() = runTest {
        val adminGateway = FakeAdminGateway().apply {
            nextSession = validSession("admin-1")
            nextRole = VerifiedRoleInfo("admin-1", AppAccessRole.SUPER_ADMIN, false)
        }
        val manager = AdminAuthManager(adminStore, adminGateway)
        assertTrue(manager.signInAsAdmin("admin@example.com", "StrongPass!1").isSuccess)
        val token = manager.getValidAccessToken()!!

        val created = adminGateway.createFamily(token, "New Demo House", "bdt").getOrThrow()
        assertEquals("New Demo House", created.name)
        assertEquals("BDT", created.currency)
        assertEquals(3, adminGateway.families.size)
        assertEquals("ADMIN_CREATE_FAMILY", adminGateway.auditRecords.last().action)
        assertEquals(created.id, adminGateway.auditRecords.last().targetFamilyId)

        for (role in listOf(AppAccessRole.FAMILY_OWNER, AppAccessRole.FAMILY_MEMBER)) {
            adminGateway.nextRole = VerifiedRoleInfo("user-${role.name}", role, false)
            val attempt = adminGateway.createFamily(token, "Unauthorized Family", "BDT")
            assertTrue("Non-admin $role must not create family", attempt.isFailure)
        }
        assertEquals(3, adminGateway.families.size)
    }

    @Test
    fun familyReportIsolatesPrivateWalletsExcludesTransfersAndAvoidsDoubleCountingAllowances() {
        val now = System.currentTimeMillis()
        val privateAcc = Account(id = 1L, name = "Secret Cash", nameBn = "ব্যক্তিগত", type = AccountType.CASH, ownershipMode = WalletOwnershipMode.PRIVATE)
        val sharedAcc = Account(id = 2L, name = "Household Cash", nameBn = "পরিবার ক্যাশ", type = AccountType.CASH, ownershipMode = WalletOwnershipMode.SHARED)
        val familyBank = Account(id = 3L, name = "Family Bank", nameBn = "পরিবার ব্যাংক", type = AccountType.BANK, ownershipMode = WalletOwnershipMode.FAMILY)

        val foodCat = Category(id = 10L, name = "Groceries", nameBn = "বাজার", type = CategoryType.EXPENSE, iconName = "cart", colorHex = "#EF4444")
        val salaryCat = Category(id = 11L, name = "Contribution", nameBn = "অবদান", type = CategoryType.INCOME, iconName = "wallet", colorHex = "#10B981")

        val details = listOf(
            // Private expense MUST be excluded
            TransactionDetail(Transaction(1L, TransactionType.EXPENSE, 9999.0, privateAcc.id, categoryId = foodCat.id, date = now, note = "Private item"), privateAcc, category = foodCat),
            // Shared income (+5000.00)
            TransactionDetail(Transaction(2L, TransactionType.INCOME, 5000.0, sharedAcc.id, categoryId = salaryCat.id, date = now, note = "Monthly pool"), sharedAcc, category = salaryCat),
            // Shared expense (-1250.50)
            TransactionDetail(Transaction(3L, TransactionType.EXPENSE, 1250.50, sharedAcc.id, categoryId = foodCat.id, date = now, note = "=FORMULA_TEST"), sharedAcc, category = foodCat),
            // Transfer between shared wallets (MUST be excluded from inflow/outflow)
            TransactionDetail(Transaction(4L, TransactionType.TRANSFER, 2000.0, sharedAcc.id, toAccountId = familyBank.id, date = now, note = "Rebalance"), sharedAcc, toAccount = familyBank)
        )

        val allowances = listOf(
            // Already linked to posted tx #3 -> MUST NOT double count outflow
            AllowanceRequest(id = 1L, familyGroupId = 100L, fromMemberId = 1L, toMemberId = 2L, amountPoysha = 125050L, status = AllowanceRequestStatus.APPROVED, createdAt = now, resolvedAt = now, postedTransactionId = 3L),
            // Unlinked approved allowance -> counts as outflow (+500.00)
            AllowanceRequest(id = 2L, familyGroupId = 100L, fromMemberId = 1L, toMemberId = 2L, amountPoysha = 50000L, status = AllowanceRequestStatus.APPROVED, createdAt = now, resolvedAt = now, postedTransactionId = null)
        )

        val moneyRequests = listOf(
            // Pending request MUST NOT affect totals
            MoneyRequest(id = 1L, familyGroupId = 100L, requesterMemberId = 2L, payerMemberId = 1L, requestedAmountPoysha = 75000L, status = MoneyRequestStatus.PENDING, createdAt = now, updatedAt = now)
        )

        val members = listOf(
            FamilyMember(id = 1L, familyGroupId = 100L, displayName = "Father", role = FamilyRole.OWNER),
            FamilyMember(id = 2L, familyGroupId = 100L, displayName = "Mother", role = FamilyRole.ADMIN)
        )

        val summary = FamilyReportCalculator.compute(
            accounts = listOf(privateAcc, sharedAcc, familyBank),
            accountBalances = mapOf(1L to 1000.0, 2L to 1749.50, 3L to 2000.0),
            transactionDetails = details,
            allowances = allowances,
            moneyRequests = moneyRequests,
            members = members,
            activeGroupId = 100L,
            period = FamilyReportPeriod.THIS_MONTH,
            isBn = false,
            nowMillis = now
        )

        assertEquals(2, summary.sharedWalletCount)
        assertEquals(1, summary.privateWalletCount)
        assertEquals(500000L, summary.totalInflowPoysha)
        assertEquals(175050L, summary.totalOutflowPoysha) // 1250.50 + 500.00 (no private, no double-count!)
        assertEquals(324950L, summary.netFlowPoysha)
        assertEquals(200000L, summary.totalTransferVolumePoysha)
        assertEquals(175050L, summary.totalAllowanceAcceptedPoysha)
        assertEquals(0L, summary.totalApprovedRequestsPoysha)
        assertFalse(summary.historyEntries.any { it.title == "Private item" })

        val csv = FamilyReportCalculator.buildCsv("Rahman Family", FamilyReportPeriod.THIS_MONTH, summary, summary.historyEntries)
        assertTrue("Formula injection must be neutralized", csv.contains("\"'=FORMULA_TEST\""))
        assertFalse(csv.contains("Private item"))
    }

    @Test
    fun unifiedLoginRoutesByRoleWithStrictVaultIsolation() = runTest {
        val gateway = FakeAdminGateway(isConfigured = true)
        val adminManager = AdminAuthManager(adminStore, gateway)
        val coordinator = com.example.cloud.UnifiedAuthCoordinator(gateway, adminManager, familyStore)

        // 1. SUPER_ADMIN -> Admin Console, token strictly in adminStore only
        gateway.nextSession = validSession(userId = "super-1")
        gateway.nextRole = VerifiedRoleInfo("super-1", AppAccessRole.SUPER_ADMIN, false)
        val adminRes = coordinator.signIn("admin@example.com", "strongPass123").getOrThrow()
        assertEquals(
            com.example.util.RoleDashboardRoute.ADMIN_CONSOLE,
            com.example.util.LaunchFlowController.resolveRoleDashboard(adminRes.roleInfo.role)
        )
        assertNotNull(adminStore.loadSession())
        assertNull(familyStore.loadSession())

        // 2. FAMILY_OWNER -> Family Dashboard, token strictly in familyStore only (adminStore wiped!)
        gateway.nextSession = validSession(userId = "owner-1")
        gateway.nextRole = VerifiedRoleInfo("owner-1", AppAccessRole.FAMILY_OWNER, false)
        val ownerRes = coordinator.signIn("owner@example.com", "ownerPass123").getOrThrow()
        assertEquals(
            com.example.util.RoleDashboardRoute.FAMILY_DASHBOARD,
            com.example.util.LaunchFlowController.resolveRoleDashboard(ownerRes.roleInfo.role)
        )
        assertNull(adminStore.loadSession())
        assertNotNull(familyStore.loadSession())
        assertEquals("owner-1", familyStore.loadSession()?.userId)

        // 3. FAMILY_MEMBER -> Member Dashboard, token strictly in familyStore only
        gateway.nextSession = validSession(userId = "member-1")
        gateway.nextRole = VerifiedRoleInfo("member-1", AppAccessRole.FAMILY_MEMBER, false)
        val memberRes = coordinator.signIn("member@example.com", "memberPass123").getOrThrow()
        assertEquals(
            com.example.util.RoleDashboardRoute.MEMBER_DASHBOARD,
            com.example.util.LaunchFlowController.resolveRoleDashboard(memberRes.roleInfo.role)
        )
        assertNull(adminStore.loadSession())
        assertNotNull(familyStore.loadSession())
        assertEquals("member-1", familyStore.loadSession()?.userId)
    }

    @Test
    fun unifiedLoginRejectsRestrictedUserAndClearsBothVaults() = runTest {
        val gateway = FakeAdminGateway(isConfigured = true)
        val adminManager = AdminAuthManager(adminStore, gateway)
        val coordinator = com.example.cloud.UnifiedAuthCoordinator(gateway, adminManager, familyStore)

        gateway.nextSession = validSession(userId = "blocked-1")
        gateway.nextRole = VerifiedRoleInfo("blocked-1", AppAccessRole.FAMILY_OWNER, isRestricted = true, restrictionReason = "Suspended")

        val result = coordinator.signIn("blocked@example.com", "password123")
        assertTrue(result.isFailure)
        assertNull(adminStore.loadSession())
        assertNull(familyStore.loadSession())
        assertEquals(1, gateway.logoutCalls)
    }
}

