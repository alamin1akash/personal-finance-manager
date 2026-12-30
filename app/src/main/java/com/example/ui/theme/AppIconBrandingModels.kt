package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File

/**
 * Built-in launcher icon & brand badge presets controllable from the Admin Theme Control Center.
 */
enum class AppIconPreset(
    val id: String,
    val labelEn: String,
    val labelBn: String,
    val aliasClassName: String,
    @param:DrawableRes val previewDrawableRes: Int,
    val primaryColor: Color,
    val accentColor: Color,
    val glyphColor: Color
) {
    EMERALD_DEFAULT(
        id = "emerald_default",
        labelEn = "Emerald Default",
        labelBn = "এমেরাল্ড ডিফল্ট",
        aliasClassName = "com.example.MainActivityAliasEmerald",
        previewDrawableRes = R.drawable.ic_preset_emerald,
        primaryColor = Color(0xFF047857),
        accentColor = Color(0xFF10B981),
        glyphColor = Color.White
    ),
    LUXURY_GOLD(
        id = "luxury_gold",
        labelEn = "Luxury Gold",
        labelBn = "লাক্সারি গোল্ড",
        aliasClassName = "com.example.MainActivityAliasGold",
        previewDrawableRes = R.drawable.ic_preset_gold,
        primaryColor = Color(0xFF1C1917),
        accentColor = Color(0xFFFBBF24),
        glyphColor = Color(0xFFFEF3C7)
    ),
    DARK_OBSIDIAN(
        id = "dark_obsidian",
        labelEn = "Dark Obsidian",
        labelBn = "ডার্ক অবসিডিয়ান",
        aliasClassName = "com.example.MainActivityAliasObsidian",
        previewDrawableRes = R.drawable.ic_preset_obsidian,
        primaryColor = Color(0xFF090D16),
        accentColor = Color(0xFF475569),
        glyphColor = Color(0xFFE2E8F0)
    ),
    MINIMAL_AQUA(
        id = "minimal_aqua",
        labelEn = "Minimal Aqua",
        labelBn = "মিনিমাল অ্যাকুয়া",
        aliasClassName = "com.example.MainActivityAliasAqua",
        previewDrawableRes = R.drawable.ic_preset_aqua,
        primaryColor = Color(0xFF0C4A6E),
        accentColor = Color(0xFF22D3EE),
        glyphColor = Color.White
    ),
    ROYAL_VIOLET(
        id = "royal_violet",
        labelEn = "Royal Violet",
        labelBn = "রয়্যাল ভায়োলেট",
        aliasClassName = "com.example.MainActivityAliasViolet",
        previewDrawableRes = R.drawable.ic_preset_violet,
        primaryColor = Color(0xFF2E1065),
        accentColor = Color(0xFFA78BFA),
        glyphColor = Color.White
    );

    companion object {
        fun fromId(id: String?): AppIconPreset =
            entries.firstOrNull { it.id == id } ?: EMERALD_DEFAULT
    }
}

data class AppIconBrandingConfig(
    val preset: AppIconPreset = AppIconPreset.EMERALD_DEFAULT,
    val customLogoPath: String? = null,
    val logoVersion: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("preset", preset.id)
        put("customLogoPath", customLogoPath ?: "")
        put("logoVersion", logoVersion)
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(raw: String?): AppIconBrandingConfig {
            if (raw.isNullOrBlank()) return AppIconBrandingConfig()
            return runCatching {
                val obj = JSONObject(raw)
                val path = obj.optString("customLogoPath", "").takeIf { it.isNotBlank() }
                AppIconBrandingConfig(
                    preset = AppIconPreset.fromId(obj.optString("preset")),
                    customLogoPath = path,
                    logoVersion = obj.optInt("logoVersion", 0),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            }.getOrDefault(AppIconBrandingConfig())
        }
    }
}

class AppIconBrandingStore(private val context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppIconBrandingConfig =
        AppIconBrandingConfig.fromJson(prefs.getString(KEY_BRANDING, null))

    fun save(config: AppIconBrandingConfig) {
        prefs.edit().putString(KEY_BRANDING, config.toJson().toString()).apply()
    }

    /**
     * Copies an Admin-uploaded brand logo from zero-permission Photo Picker into internal storage.
     */
    fun saveCustomLogoFromUri(uri: Uri): String? {
        return runCatching {
            val dir = File(appContext.filesDir, "branding").apply { mkdirs() }
            val dest = File(dir, "custom_brand_logo.png")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            dest.absolutePath
        }.getOrNull()
    }

    fun clearCustomLogo() {
        runCatching {
            File(appContext.filesDir, "branding/custom_brand_logo.png").delete()
        }
    }

    /**
     * Dynamically toggles Android `<activity-alias>` launcher icons.
     * Safe no-op on Robolectric or devices where aliases are unavailable.
     */
    fun applyLauncherAlias(preset: AppIconPreset) {
        runCatching {
            val pm = appContext.packageManager
            val pkg = appContext.packageName
            AppIconPreset.entries.forEach { candidate ->
                val state = if (candidate == preset) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                val component = ComponentName(pkg, candidate.aliasClassName)
                pm.setComponentEnabledSetting(
                    component,
                    state,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "my_finance_app_icon_branding"
        private const val KEY_BRANDING = "global_app_icon_branding_json"
    }
}

class AppIconBrandingManager(private val store: AppIconBrandingStore) {
    private val _config = MutableStateFlow(store.load())
    val config: StateFlow<AppIconBrandingConfig> = _config.asStateFlow()

    fun saveIconPreset(preset: AppIconPreset, customLogoPath: String? = _config.value.customLogoPath) {
        val next = AppIconBrandingConfig(
            preset = preset,
            customLogoPath = customLogoPath,
            logoVersion = _config.value.logoVersion + 1,
            updatedAt = System.currentTimeMillis()
        )
        store.save(next)
        store.applyLauncherAlias(preset)
        _config.value = next
    }

    fun uploadCustomLogo(uri: Uri): Boolean {
        val savedPath = store.saveCustomLogoFromUri(uri) ?: return false
        val next = _config.value.copy(
            customLogoPath = savedPath,
            logoVersion = _config.value.logoVersion + 1,
            updatedAt = System.currentTimeMillis()
        )
        store.save(next)
        _config.value = next
        return true
    }

    fun removeCustomLogo() {
        store.clearCustomLogo()
        val next = _config.value.copy(
            customLogoPath = null,
            logoVersion = _config.value.logoVersion + 1,
            updatedAt = System.currentTimeMillis()
        )
        store.save(next)
        _config.value = next
    }

    fun resetToDefault() {
        store.clearCustomLogo()
        val fresh = AppIconBrandingConfig(
            preset = AppIconPreset.EMERALD_DEFAULT,
            customLogoPath = null,
            logoVersion = _config.value.logoVersion + 1,
            updatedAt = System.currentTimeMillis()
        )
        store.save(fresh)
        store.applyLauncherAlias(AppIconPreset.EMERALD_DEFAULT)
        _config.value = fresh
    }
}

val LocalAppIconBranding = staticCompositionLocalOf { AppIconBrandingConfig() }
