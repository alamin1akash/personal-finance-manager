package com.example.util

import com.example.cloud.AppAccessRole

/**
 * Centralized Role-Based Access Control (RBAC) policy enforced across navigation routes,
 * settings, profile actions, and Family Hub controls.
 *
 * Principle of least privilege:
 *  - SUPER_ADMIN: full Admin Console, global theme/branding control, user/role management.
 *  - FAMILY_OWNER: family wallet management, sharing permissions, backups, Theme Studio, device revocation.
 *  - FAMILY_MEMBER: strictly scoped to member personal/permitted dashboard, transactions, wallets view,
 *    member-level Family Hub (join/request money/view allowances), and personal display/app-lock settings.
 *    Members NEVER gain access to Admin Console, Wallet CRUD, 8-Flag Permission Editor,
 *    Global/Card Studio customization, Auto-Sync Listener/Backup export, or Device Revocation.
 */
object RoleAccessPolicy {

    fun isMemberRestricted(role: AppAccessRole?): Boolean =
        role == AppAccessRole.FAMILY_MEMBER

    fun canAccessAdminConsole(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN

    fun canManageFamily(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN || role == AppAccessRole.FAMILY_OWNER

    fun canManageWallets(role: AppAccessRole?): Boolean =
        role != AppAccessRole.FAMILY_MEMBER

    fun canCustomizeStudio(role: AppAccessRole?): Boolean =
        role != AppAccessRole.FAMILY_MEMBER

    fun canManageSecurityBackups(role: AppAccessRole?): Boolean =
        role != AppAccessRole.FAMILY_MEMBER

    fun canConfigureAutoSync(role: AppAccessRole?): Boolean =
        role != AppAccessRole.FAMILY_MEMBER

    fun canManageDevices(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN || role == AppAccessRole.FAMILY_OWNER

    fun canViewPrivateWalletsInFamily(role: AppAccessRole?): Boolean =
        role != AppAccessRole.FAMILY_MEMBER

    fun canViewAdminPortalShortcut(isSignedIn: Boolean, isSuperAdmin: Boolean): Boolean =
        !isSignedIn || isSuperAdmin
}
