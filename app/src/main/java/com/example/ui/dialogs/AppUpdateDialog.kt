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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.BuildConfig
import com.example.ui.components.LocalSuccessToast
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.util.AppLanguage
import com.example.util.AppReleaseInfo
import com.example.util.AppUpdateChecker
import com.example.util.CurrencyFormatter
import com.example.util.UpdateCheckResult
import kotlinx.coroutines.launch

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

    var repoInput by remember {
        mutableStateOf(AppUpdateChecker.getConfiguredRepo(context, buildConfigRepo))
    }
    var repoError by remember { mutableStateOf<String?>(null) }
    var isChecking by remember { mutableStateOf(false) }
    var result by remember(initialRelease) {
        mutableStateOf<UpdateCheckResult?>(initialRelease?.let { UpdateCheckResult.Success(it) })
    }

    fun runCheck() {
        val cleaned = AppUpdateChecker.normalizeRepoSlug(repoInput)
        if (cleaned.isNotBlank() && !AppUpdateChecker.isValidRepoSlug(cleaned)) {
            repoError = if (isBn) "সঠিক ফরম্যাট দিন: owner/repo" else "Use format: owner/repo"
            return
        }
        repoError = null
        AppUpdateChecker.saveConfiguredRepo(context, cleaned)
        repoInput = cleaned

        isChecking = true
        scope.launch {
            val res = AppUpdateChecker.checkLatestRelease(
                context = context,
                currentVersion = BuildConfig.VERSION_NAME,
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
        if (result == null && repoInput.isNotBlank()) {
            runCheck()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (isBn) "অ্যাপ আপডেট (GitHub)" else "App Updates",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Current version row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "বর্তমান সংস্করণ" else "Installed Version",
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
                            text = "v${if (isBn) CurrencyFormatter.toBengaliDigits(BuildConfig.VERSION_NAME) else BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Editable GitHub repository slug
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = {
                        repoInput = it
                        repoError = null
                    },
                    label = { Text(if (isBn) "GitHub Repo (owner/repo)" else "GitHub Repo (owner/repo)") },
                    placeholder = { Text("username/repository") },
                    singleLine = true,
                    isError = repoError != null,
                    supportingText = {
                        Text(
                            text = repoError ?: if (isBn) {
                                "পাবলিক GitHub Releases থেকে নতুন APK চেক করা হবে"
                            } else {
                                "Checks latest published release APK over HTTPS"
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_repo_input")
                )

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
                                    text = if (isBn) "আপডেট চেক করা হচ্ছে..." else "Checking GitHub Releases...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    result is UpdateCheckResult.Success -> {
                        val info = (result as UpdateCheckResult.Success).info
                        val sizeText = AppUpdateChecker.formatFileSize(info.apkSizeBytes)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (info.isUpdateAvailable) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else IncomeGreen.copy(alpha = 0.45f)
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (info.isUpdateAvailable) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    IncomeGreen.copy(alpha = 0.08f)
                                }
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (info.isUpdateAvailable) Icons.Default.CloudDownload else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (info.isUpdateAvailable) MaterialTheme.colorScheme.primary else IncomeGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (info.isUpdateAvailable) {
                                            if (isBn) "নতুন আপডেট পাওয়া গেছে: ${info.tagName}"
                                            else "Update Available: ${info.tagName}"
                                        } else {
                                            if (isBn) "আপনার অ্যাপ সর্বশেষ সংস্করণে আছে (${info.tagName})"
                                            else "You're up to date (${info.tagName})"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (sizeText.isNotBlank()) {
                                    Text(
                                        text = if (isBn) "APK সাইজ: $sizeText" else "APK Size: $sizeText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (info.releaseNotes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = info.releaseNotes.take(400),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (info.isUpdateAvailable) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = {
                                            val ok = AppUpdateChecker.openDownloadOrRelease(context, info)
                                            if (!ok) {
                                                toast?.show(
                                                    if (isBn) "ডাউনলোড লিংক খোলা যায়নি" else "Could not open release link",
                                                    isError = true
                                                )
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
                                                if (isBn) "APK ডাউনলোড করুন" else "Download APK Update"
                                            } else {
                                                if (isBn) "রিলিজ পেজ খুলুন" else "Open Release Page"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    result is UpdateCheckResult.NotConfigured -> {
                        val msg = (result as UpdateCheckResult.NotConfigured).message
                        Text(
                            text = if (isBn) "উপরে আপনার GitHub repo (owner/repo) লিখে Check Now চাপুন।" else msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    result is UpdateCheckResult.Error -> {
                        val msg = (result as UpdateCheckResult.Error).message
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.45f)),
                            colors = CardDefaults.cardColors(containerColor = ExpenseRed.copy(alpha = 0.08f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = ExpenseRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpenseRed
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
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
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("update_close_button")
            ) {
                Text(if (isBn) "বন্ধ করুন" else "Close")
            }
        }
    )
}
