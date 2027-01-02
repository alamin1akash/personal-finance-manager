package com.example.util

import com.example.cloud.AppAccessRole

/**
 * Centralized Role-Based Access Control (RBAC) policy enforced across navigation routes,
 * settings, profile actions, Admin views, and Family Hub controls.
 *
 * Principle of least privilege (STRICT DENY-BY-DEFAULT):
 *  - SUPER_ADMIN: full Admin Console, global theme/branding control, user/role management,
 *    inspecting each Admin's separate balance and family details.
 *  - FAMILY_OWNER (Admin): read-only Admin scope — can view own balance, family details under
 *    them, activity, and personal settings. ALL system/role/wallet-admin edits are strictly
 *    reserved for SUPER_ADMIN.
 *  - FAMILY_MEMBER: strictly scoped to member personal/permitted dashboard, transactions,
 *    wallets view, member-level Family Hub (join/request money/view allowances), and personal
 *    display/app-lock settings.
 *  - null (unverified / unknown role): treated as restricted (fail-closed) for privileged controls.
 */
object RoleAccessPolicy {

    fun isMemberRestricted(role: AppAccessRole?): Boolean =
        role == AppAccessRole.FAMILY_MEMBER

    fun isAdminReadOnly(role: AppAccessRole?): Boolean =
        role == AppAccessRole.FAMILY_OWNER

    fun canAccessAdminConsole(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN

    fun canEditSystemOrAdminControls(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN

    fun canManageFamily(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN

    fun canViewFamilyDetails(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN || role == AppAccessRole.FAMILY_OWNER

    fun canManageWallets(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN

    fun canCustomizeStudio(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN

    fun canManageSecurityBackups(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN

    fun canConfigureAutoSync(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN

    fun canManageDevices(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN

    fun canViewPrivateWalletsInFamily(role: AppAccessRole?): Boolean =
        role == AppAccessRole.SUPER_ADMIN

    fun canViewAdminPortalShortcut(isSignedIn: Boolean, isSuperAdmin: Boolean): Boolean =
        !isSignedIn || isSuperAdmin
}
