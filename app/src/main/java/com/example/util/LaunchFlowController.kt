package com.example.util

import android.content.Context
import android.provider.Settings
import com.example.cloud.AppAccessRole

enum class LaunchDestination {
    LOGIN,
    BIOMETRIC_LOCK,
    DASHBOARD
}

enum class RoleDashboardRoute {
    ADMIN_CONSOLE,
    FAMILY_DASHBOARD,
    MEMBER_DASHBOARD
}

/**
 * Deterministic launch state machine & background grace-period tracker.
 * Ensures dashboard balance UI is never composed while locked,
 * and allows a short (~30s) resume grace period after backgrounding.
 */
object LaunchFlowController {
    const val DEFAULT_GRACE_PERIOD_MS = 30_000L
    const val SPLASH_DURATION_MS = 1_200L
    const val SPLASH_REDUCED_MOTION_MS = 280L

    fun resolveDestination(
        hasValidSession: Boolean,
        biometricEnabled: Boolean
    ): LaunchDestination = when {
        !hasValidSession -> LaunchDestination.LOGIN
        biometricEnabled -> LaunchDestination.BIOMETRIC_LOCK
        else -> LaunchDestination.DASHBOARD
    }

    fun resolveRoleDashboard(role: AppAccessRole): RoleDashboardRoute = when (role) {
        AppAccessRole.SUPER_ADMIN -> RoleDashboardRoute.ADMIN_CONSOLE
        AppAccessRole.FAMILY_OWNER -> RoleDashboardRoute.FAMILY_DASHBOARD
        AppAccessRole.FAMILY_MEMBER -> RoleDashboardRoute.MEMBER_DASHBOARD
    }

    fun isReducedMotionEnabled(context: Context): Boolean = runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale == 0f
    }.getOrDefault(false)
}

class BackgroundGraceTracker(
    private val gracePeriodMs: Long = LaunchFlowController.DEFAULT_GRACE_PERIOD_MS
) {
    private var backgroundedAtMs: Long? = null

    fun onBackgrounded(nowMs: Long = System.currentTimeMillis()) {
        backgroundedAtMs = nowMs
    }

    fun shouldRelockOnResume(
        nowMs: Long = System.currentTimeMillis(),
        isLockConfigured: Boolean
    ): Boolean {
        val stoppedAt = backgroundedAtMs ?: return false
        backgroundedAtMs = null
        if (!isLockConfigured) return false
        val elapsed = (nowMs - stoppedAt).coerceAtLeast(0L)
        return elapsed >= gracePeriodMs
    }

    fun reset() {
        backgroundedAtMs = null
    }
}
