package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.ui.components.LocalSuccessToast
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LoanOrange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import com.example.util.ApkDownloadResult
import com.example.util.ApkInstallEvent
import com.example.util.ApkInstallLaunchResult
import com.example.util.ApkPreflightIssue
import com.example.util.AppLanguage
import com.example.util.AppReleaseInfo
import com.example.util.AppUpdateChecker
import com.example.util.CurrencyFormatter
import com.example.util.UpdateCheckResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

private enum class InAppUpdateStage {
    IDLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    NEEDS_PERMISSION,
    SIGNING_CONFLICT,
    ERROR
}

@Composable
fun AppUpdateDialog(
    language: AppLanguage,
    initialRelease: AppReleaseInfo? = null,
    buildConfigRepo: String = "",
    onReleaseChecked: (AppReleaseInfo?) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val toast = LocalSuccessToast.current
    val isBn = language == AppLanguage.BN
    val installedVersion = remember {
        AppUpdateChecker.getInstalledVersionName(context, BuildConfig.VERSION_NAME)
    }

    var isChecking by remember { mutableStateOf(false) }
    var result by remember(initialRelease) {
        mutableStateOf<UpdateCheckResult?>(initialRelease?.let { UpdateCheckResult.Success(it) })
    }

    var updateStage by remember { mutableStateOf(InAppUpdateStage.IDLE) }
    var downloadProgress by remember { mutableStateOf<Float?>(null) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(0L) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }
    var stageError by remember { mutableStateOf<String?>(null) }
    var savedApkFileName by remember { mutableStateOf<String?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var waitingForInstallPermission by remember { mutableStateOf(false) }

    fun handleInstallLaunchResult(launch: ApkInstallLaunchResult) {
        when (launch) {
            is ApkInstallLaunchResult.Launched -> {
                updateStage = InAppUpdateStage.READY_TO_INSTALL
                stageError = null
                toast?.show(if (isBn) "আপডেট ইনস্টলার চালু হয়েছে" else "Update installer launched")
            }
            is ApkInstallLaunchResult.NeedsUnknownSourcesPermission -> {
                updateStage = InAppUpdateStage.NEEDS_PERMISSION
                stageError = null
            }
            is ApkInstallLaunchResult.PreflightRejected -> {
                when (launch.issue) {
                    ApkPreflightIssue.SIGNING_MISMATCH -> {
                        updateStage = InAppUpdateStage.SIGNING_CONFLICT
                        stageError = null
                    }
                    ApkPreflightIssue.VERSION_DOWNGRADE -> {
                        updateStage = InAppUpdateStage.ERROR
                        stageError = if (isBn) {
                            "ফোনে থাকা সংস্করণ (${launch.installedVersionCode}) ডাউনলোড করা আপডেটের (${launch.archiveVersionCode}) চেয়ে নতুন।"
                        } else {
                            "Installed build (${launch.installedVersionCode}) has a higher version code than this APK (${launch.archiveVersionCode})."
                        }
                    }
                    ApkPreflightIssue.PACKAGE_MISMATCH -> {
                        updateStage = InAppUpdateStage.ERROR
                        stageError = if (isBn) {
                            "ডাউনলোড করা APK ফাইলটি এই অ্যাপের প্যাকেজের সাথে মিলছে না।"
                        } else {
                            "Downloaded APK package ID does not match this app."
                        }
                    }
                    ApkPreflightIssue.INVALID_APK -> {
                        updateStage = InAppUpdateStage.ERROR
                        stageError = if (isBn) {
                            "ডাউনলোড করা APK ফাইলটি অসম্পূর্ণ বা নষ্ট হয়েছে। আবার ডাউনলোড করুন।"
                        } else {
                            "Downloaded APK file appears corrupted. Please download again."
                        }
                    }
                }
            }
            is ApkInstallLaunchResult.Error -> {
                updateStage = InAppUpdateStage.ERROR
                stageError = launch.message
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForInstallPermission) {
                val apk = downloadedApkFile
                if (apk != null && apk.exists() && AppUpdateChecker.canInstallPackages(context)) {
                    waitingForInstallPermission = false
                    updateStage = InAppUpdateStage.READY_TO_INSTALL
                    handleInstallLaunchResult(AppUpdateChecker.launchApkInstaller(context, apk))
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            downloadJob?.cancel()
        }
    }

    LaunchedEffect(Unit) {
        AppUpdateChecker.installEvents.collect { event ->
            when (event) {
                is ApkInstallEvent.PendingUserAction -> {
                    updateStage = InAppUpdateStage.READY_TO_INSTALL
                }
                is ApkInstallEvent.Succeeded -> {
                    stageError = null
                    toast?.show(if (isBn) "অ্যাপ সফলভাবে আপডেট হয়েছে!" else "App updated successfully!")
                }
                is ApkInstallEvent.Aborted -> {
                    updateStage = InAppUpdateStage.READY_TO_INSTALL
                    stageError = if (isBn) {
                        "ইনস্টল সম্পন্ন হয়নি। আবার 'এখনই ইনস্টল করুন' চাপুন।"
                    } else {
                        "Installation was cancelled. Tap 'Install Update Now' to retry."
                    }
                }
                is ApkInstallEvent.Conflict -> {
                    updateStage = InAppUpdateStage.SIGNING_CONFLICT
                    stageError = event.message.ifBlank { null }
                }
                is ApkInstallEvent.Incompatible -> {
                    updateStage = InAppUpdateStage.ERROR
                    stageError = if (isBn) {
                        "এই APK ফোনে ইনস্টল করা ভার্সনের সাথে সামঞ্জস্যপূর্ণ নয়। অনুগ্রহ করে পুরোনো অ্যাপ আনইনস্টল করে নতুনটি ইনস্টল করুন।"
                    } else {
                        "Update is incompatible with the currently installed version (${event.message.ifBlank { "downgrade or ABI mismatch" }})."
                    }
                }
                is ApkInstallEvent.InvalidApk -> {
                    updateStage = InAppUpdateStage.ERROR
                    stageError = if (isBn) {
                        "APK প্যাকেজটি যাচাই করা যায়নি। অনুগ্রহ করে আবার ডাউনলোড করুন।"
                    } else {
                        "Downloaded APK could not be parsed (${event.message.ifBlank { "invalid package" }}). Please download again."
                    }
                }
                is ApkInstallEvent.StorageError -> {
                    updateStage = InAppUpdateStage.ERROR
                    stageError = if (isBn) {
                        "ফোনে পর্যাপ্ত স্টোরেজ নেই। কিছু জায়গা খালি করে আবার চেষ্টা করুন।"
                    } else {
                        "Not enough storage space to install update."
                    }
                }
                is ApkInstallEvent.Failed -> {
                    updateStage = InAppUpdateStage.ERROR
                    stageError = if (isBn) {
                        "ইনস্টল করা যায়নি: ${event.message.ifBlank { "অজানা ত্রুটি" }}"
                    } else {
                        event.message.ifBlank { "Package installation failed." }
                    }
                }
            }
        }
    }

    fun triggerInstall(apkFile: File) {
        handleInstallLaunchResult(AppUpdateChecker.launchApkInstaller(context, apkFile))
    }

    fun startInAppDownload(info: AppReleaseInfo) {
        val apkUrl = info.apkDownloadUrl ?: return
        downloadJob?.cancel()
        updateStage = InAppUpdateStage.DOWNLOADING
        downloadProgress = if (info.apkSizeBytes > 0L) 0f else null
        downloadedBytes = 0L
        totalBytes = info.apkSizeBytes
        stageError = null
        savedApkFileName = null

        downloadJob = scope.launch {
            when (val res = AppUpdateChecker.downloadApkInApp(
                context = context,
                downloadUrl = apkUrl,
                expectedSizeBytes = info.apkSizeBytes,
                onProgress = { progress, down, total ->
                    downloadProgress = progress
                    downloadedBytes = down
                    totalBytes = total
                }
            )) {
                is ApkDownloadResult.Success -> {
                    downloadedApkFile = res.apkFile
                    triggerInstall(res.apkFile)
                }
                is ApkDownloadResult.Cancelled -> {
                    updateStage = InAppUpdateStage.IDLE
                    downloadProgress = null
                }
                is ApkDownloadResult.Error -> {
                    updateStage = InAppUpdateStage.ERROR
                    stageError = if (res.isNetworkError) {
                        if (isBn) "ইন্টারনেট সংযোগ নেই। ওয়াই-ফাই বা মোবাইল ডেটা চালু করে আবার চেষ্টা করুন।"
                        else res.message
                    } else {
                        res.message
                    }
                }
            }
        }
    }

    fun runCheck() {
        isChecking = true
        stageError = null
        scope.launch {
            val res = AppUpdateChecker.checkLatestRelease(
                context = context,
                currentVersion = installedVersion,
                buildConfigRepo = buildConfigRepo
            )
            result = res
            isChecking = false
            if (res is UpdateCheckResult.Success) {
                onReleaseChecked(res.info)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (result == null) {
            runCheck()
        }
    }

    val currentRelease = (result as? UpdateCheckResult.Success)?.info
    val isMandatory = currentRelease?.isUpdateAvailable == true && currentRelease.isRequiredUpdate
    val canDismiss = !isMandatory && updateStage != InAppUpdateStage.DOWNLOADING

    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss
        ),
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = if (isMandatory) ExpenseRed else MaterialTheme.colorScheme.primary
            )
        },
        title = {
            if (updateStage == InAppUpdateStage.DOWNLOADING) {
                Text(
                    text = if (isBn) "আপডেট ডাউনলোড হচ্ছে" else "Downloading Update",
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = when {
                        isMandatory -> if (isBn) "জরুরি আপডেট প্রয়োজন" else "Required Update"
                        currentRelease?.isUpdateAvailable == true -> if (isBn) "নতুন আপডেট উপলব্ধ" else "Update Available"
                        else -> if (isBn) "অ্যাপ আপডেট" else "App Updates"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            if (updateStage == InAppUpdateStage.DOWNLOADING) {
                val prog = downloadProgress
                val pct = prog?.let { "${(it * 100).toInt()}%" } ?: "..."
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (prog != null) {
                        LinearProgressIndicator(
                            progress = { prog },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .testTag("update_download_progress")
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .testTag("update_download_progress")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val downText = AppUpdateChecker.formatFileSize(downloadedBytes).ifBlank { "0 KB" }
                        val totText = AppUpdateChecker.formatFileSize(totalBytes)
                        val sizeProgress = if (totText.isNotBlank()) "$downText / $totText" else downText
                        Text(
                            text = "$pct ($sizeProgress)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!isMandatory) {
                            TextButton(
                                onClick = { downloadJob?.cancel() },
                                modifier = Modifier.testTag("update_cancel_download")
                            ) {
                                Text(if (isBn) "বাতিল" else "Cancel")
                            }
                        }
                    }
                }
            } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Version comparison header: Current Version -> Update Version
                if (currentRelease?.isUpdateAvailable == true) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VersionBadgeColumn(
                            label = if (isBn) "বর্তমান সংস্করণ" else "Current",
                            version = formatVersionLabel(installedVersion, isBn),
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        VersionBadgeColumn(
                            label = if (isBn) "নতুন সংস্করণ" else "New Update",
                            version = formatVersionLabel(currentRelease.versionName, isBn),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBn) "বর্তমান সংস্করণ" else "Current Version",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = formatVersionLabel(installedVersion, isBn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Check status card
                when {
                    isChecking -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(
                                    text = if (isBn) "নতুন আপডেট খোঁজা হচ্ছে..." else "Checking for updates...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    result is UpdateCheckResult.Success -> {
                        val info = (result as UpdateCheckResult.Success).info
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isMandatory -> ExpenseRed.copy(alpha = 0.55f)
                                    info.isUpdateAvailable -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    else -> IncomeGreen.copy(alpha = 0.45f)
                                }
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = when {
                                    isMandatory -> ExpenseRed.copy(alpha = 0.08f)
                                    info.isUpdateAvailable -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else -> IncomeGreen.copy(alpha = 0.08f)
                                }
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!info.isUpdateAvailable) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = IncomeGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = if (isBn) "আপনার অ্যাপ সর্বশেষ সংস্করণে আছে" else "You're on the latest version",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else if (isMandatory) {
                                    Text(
                                        text = if (isBn) "অ্যাপ ব্যবহার চালিয়ে যেতে আপডেট করুন" else "Update required to continue",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ExpenseRed
                                    )
                                }

                                val whatsNewItems = remember(info.releaseNotes, isBn) {
                                    AppUpdateChecker.resolveWhatsNewHeadlines(info.releaseNotes, isBn)
                                }
                                if (whatsNewItems.isNotEmpty() && info.isUpdateAvailable) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("update_whats_new_section"),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = if (isBn) "নতুন কী আছে (What's New)" else "What's New",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        whatsNewItems.forEach { headline ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(
                                                    text = "•",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = headline,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                // In-app download progress & installer controls
                                if (info.isUpdateAvailable) {
                                    when (updateStage) {
                                        InAppUpdateStage.DOWNLOADING -> Unit

                                        InAppUpdateStage.NEEDS_PERMISSION -> {
                                            SurfaceBanner(
                                                icon = Icons.Default.Security,
                                                tint = LoanOrange,
                                                text = if (isBn) {
                                                    "ডাউনলোড সম্পন্ন! ইনস্টল করতে My Finance-এর জন্য 'অজানা অ্যাপ ইনস্টল' অনুমতি চালু করুন।"
                                                } else {
                                                    "Download complete! Enable 'Install unknown apps' for My Finance to finish updating."
                                                }
                                            )
                                            Button(
                                                onClick = {
                                                    waitingForInstallPermission = true
                                                    AppUpdateChecker.openInstallUnknownAppsSettings(context)
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("update_allow_install_button")
                                            ) {
                                                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isBn) "অনুমতি দিন ও ইনস্টল করুন" else "Allow & Install Update")
                                            }
                                        }

                                        InAppUpdateStage.READY_TO_INSTALL -> {
                                            val apk = downloadedApkFile
                                            if (!stageError.isNullOrBlank()) {
                                                Text(
                                                    text = stageError.orEmpty(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LoanOrange
                                                )
                                            }
                                            Button(
                                                onClick = { if (apk != null) triggerInstall(apk) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("update_install_now_button")
                                            ) {
                                                Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isBn) "এখনই ইনস্টল করুন" else "Install Update Now")
                                            }
                                        }

                                        InAppUpdateStage.SIGNING_CONFLICT -> {
                                            val apk = downloadedApkFile
                                            SurfaceBanner(
                                                icon = Icons.Default.Security,
                                                tint = LoanOrange,
                                                text = if (isBn) {
                                                    "আপনার ফোনে থাকা আগের অ্যাপটির সাইনিং কী এই আপডেটের সাথে আলাদা, তাই সরাসরি ওভাররাইট করা যাচ্ছে না। প্রথমে নিচে থেকে APK সেভ করুন (বা রিলিজ পেজ খুলুন), এরপর পুরোনো অ্যাপ আনইনস্টল করে নতুন APK ইনস্টল করলে এরপর থেকে সব আপডেট সরাসরি হবে।"
                                                } else {
                                                    "Your currently installed build uses a different signing key, so Android blocks overwriting it in place. Save this APK to Downloads first, uninstall the old app once, and install the saved APK — future updates will install directly."
                                                }
                                            )
                                            if (!savedApkFileName.isNullOrBlank()) {
                                                SurfaceBanner(
                                                    icon = Icons.Default.CheckCircle,
                                                    tint = IncomeGreen,
                                                    text = if (isBn) {
                                                        "Downloads ফোল্ডারে সেভ হয়েছে: ${savedApkFileName}"
                                                    } else {
                                                        "Saved to Downloads: ${savedApkFileName}"
                                                    }
                                                )
                                            }
                                            if (apk != null && apk.exists()) {
                                                Button(
                                                    onClick = {
                                                        AppUpdateChecker.saveUpdateApkToDownloads(
                                                            context = context,
                                                            apkFile = apk,
                                                            versionName = info.versionName
                                                        ).onSuccess { name ->
                                                            savedApkFileName = name
                                                            toast?.show(
                                                                if (isBn) "Downloads-এ সেভ হয়েছে: $name"
                                                                else "Saved to Downloads: $name"
                                                            )
                                                        }.onFailure { err ->
                                                            toast?.show(
                                                                err.localizedMessage ?: "Failed to save APK",
                                                                isError = true
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("update_save_apk_button")
                                                ) {
                                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(if (isBn) "Downloads-এ APK সেভ করুন" else "Save APK to Downloads")
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    if (!AppUpdateChecker.launchAppUninstall(context)) {
                                                        toast?.show(
                                                            if (isBn) "আনইনস্টল প্রম্পট খোলা যায়নি" else "Could not open uninstall prompt",
                                                            isError = true
                                                        )
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("update_uninstall_old_button")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isBn) "পুরোনো অ্যাপ আনইনস্টল করুন" else "Uninstall Old Version")
                                            }
                                            if (info.releasePageUrl.startsWith("https://")) {
                                                TextButton(
                                                    onClick = { AppUpdateChecker.openReleasePageFallback(context, info) },
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(if (isBn) "রিলিজ পেজ খুলুন" else "Open Release Page")
                                                }
                                            }
                                        }

                                        InAppUpdateStage.ERROR -> {
                                            if (!stageError.isNullOrBlank()) {
                                                Text(
                                                    text = stageError.orEmpty(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ExpenseRed
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    if (info.apkDownloadUrl != null) startInAppDownload(info)
                                                    else AppUpdateChecker.openReleasePageFallback(context, info)
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("update_retry_download_button")
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isBn) "আবার ডাউনলোড করুন" else "Retry Download")
                                            }
                                        }

                                        InAppUpdateStage.IDLE -> {
                                            Button(
                                                onClick = {
                                                    if (info.apkDownloadUrl != null) {
                                                        startInAppDownload(info)
                                                    } else {
                                                        val ok = AppUpdateChecker.openReleasePageFallback(context, info)
                                                        if (!ok) {
                                                            toast?.show(
                                                                if (isBn) "রিলিজ লিংক খোলা যায়নি" else "Could not open release link",
                                                                isError = true
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("update_download_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CloudDownload,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (info.apkDownloadUrl != null) {
                                                        if (isBn) "ডাউনলোড ও আপডেট করুন" else "Update Now"
                                                    } else {
                                                        if (isBn) "রিলিজ পেজ খুলুন" else "Open Release Page"
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    result is UpdateCheckResult.NotConfigured -> {
                        val msg = (result as UpdateCheckResult.NotConfigured).message
                        Text(
                            text = if (isBn) "আপডেট সার্ভার এখন প্রস্তুত নয়, পরে আবার চেষ্টা করুন।" else msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    result is UpdateCheckResult.Error -> {
                        val err = result as UpdateCheckResult.Error
                        val displayMsg = if (err.isNetworkError) {
                            if (isBn) "ইন্টারনেট সংযোগ নেই। নেটওয়ার্ক চালু করে আবার চেষ্টা করুন।"
                            else err.message
                        } else {
                            err.message
                        }
                        SurfaceBanner(
                            icon = Icons.Default.ErrorOutline,
                            tint = ExpenseRed,
                            text = displayMsg
                        )
                    }
                }
            }
            }
        },
        confirmButton = {
            if (updateStage != InAppUpdateStage.DOWNLOADING) {
                OutlinedButton(
                    onClick = { runCheck() },
                    enabled = !isChecking,
                    modifier = Modifier.testTag("update_check_now_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "চেক করুন" else "Check Now")
                }
            }
        },
        dismissButton = {
            if (canDismiss) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("update_close_button")
                ) {
                    Text(
                        if (currentRelease?.isUpdateAvailable == true) {
                            if (isBn) "পরে করব" else "Later"
                        } else {
                            if (isBn) "বন্ধ করুন" else "Close"
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun VersionBadgeColumn(
    label: String,
    version: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(containerColor)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = version,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun SurfaceBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    text: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = tint.copy(alpha = 0.08f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = tint
            )
        }
    }
}

private fun formatVersionLabel(version: String, isBn: Boolean): String {
    val clean = version.trim().removePrefix("v").removePrefix("V")
    return "v${if (isBn) CurrencyFormatter.toBengaliDigits(clean) else clean}"
}
