package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.util.AppUpdateChecker

/**
 * Receives installation session status callbacks from Android [android.content.pm.PackageInstaller]
 * so in-app APK updates open the system update confirmation prompt and report real install results
 * (success, cancelled, signature conflict, or incompatible package) back to the update dialog.
 */
class ApkInstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        if (intent.action != AppUpdateChecker.ACTION_PACKAGE_INSTALL_RESULT) return
        AppUpdateChecker.handleInstallResultBroadcast(context, intent)
    }
}
