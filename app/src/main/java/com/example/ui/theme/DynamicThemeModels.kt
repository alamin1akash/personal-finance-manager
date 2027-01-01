package com.example.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.util.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tier 1: Global Accent Color Palettes.
 */
enum class ThemeAccent(
    val id: String,
    val labelEn: String,
    val labelBn: String,
    val primaryLight: Color,
    val brightLight: Color,
    val containerLight: Color,
    val onContainerLight: Color,
    val primaryDark: Color,
    val containerDark: Color,
    val onContainerDark: Color
) {
    EMERALD(
        id = "emerald",
        labelEn = "Emerald",
        labelBn = "এমেরাল্ড",
        primaryLight = Color(0xFF047857),
        brightLight = Color(0xFF10B981),
        containerLight = Color(0xFFD1FAE5),
        onContainerLight = Color(0xFF064E3B),
        primaryDark = Color(0xFF34D399),
        containerDark = Color(0xFF064E3B),
        onContainerDark = Color(0xFFA7F3D0)
    ),
    BLUE(
        id = "blue",
        labelEn = "Ocean Blue",
        labelBn = "ব্লু",
        primaryLight = Color(0xFF1D4ED8),
        brightLight = Color(0xFF38BDF8),
        containerLight = Color(0xFFDBEAFE),
        onContainerLight = Color(0xFF1E3A8A),
        primaryDark = Color(0xFF60A5FA),
        containerDark = Color(0xFF1E3A8A),
        onContainerDark = Color(0xFFBFDBFE)
    ),
    PURPLE(
        id = "purple",
        labelEn = "Royal Purple",
        labelBn = "পার্পল",
        primaryLight = Color(0xFF6D28D9),
        brightLight = Color(0xFFA78BFA),
        containerLight = Color(0xFFEDE9FE),
        onContainerLight = Color(0xFF4C1D95),
        primaryDark = Color(0xFFC4B5FD),
        containerDark = Color(0xFF4C1D95),
        onContainerDark = Color(0xFFDDD6FE)
    ),
    ORANGE(
        id = "orange",
        labelEn = "Sunset Orange",
        labelBn = "অরেঞ্জ",
        primaryLight = Color(0xFFC2410C),
        brightLight = Color(0xFFFB923C),
        containerLight = Color(0xFFFFEDD5),
        onContainerLight = Color(0xFF7C2D12),
        primaryDark = Color(0xFFFDBA74),
        containerDark = Color(0xFF7C2D12),
        onContainerDark = Color(0xFFFED7AA)
    ),
    PINK(
        id = "pink",
        labelEn = "Coral Pink",
        labelBn = "পিংক",
        primaryLight = Color(0xFFBE185D),
        brightLight = Color(0xFFF472B6),
        containerLight = Color(0xFFFCE7F3),
        onContainerLight = Color(0xFF831843),
        primaryDark = Color(0xFFF9A8D4),
        containerDark = Color(0xFF831843),
        onContainerDark = Color(0xFFFBCFE8)
    );

    companion object {
        fun fromId(id: String?): ThemeAccent = entries.firstOrNull { it.id == id } ?: EMERALD
    }
}

/**
 * Tier 1: Background Texture/Tone Style.
 */
enum class ThemeBackgroundStyle(val id: String, val labelEn: String, val labelBn: String) {
    CLEAN("clean", "Clean", "ক্লিন"),
    SOFT_TINT("soft_tint", "Soft Tint", "সফট টিন্ট"),
    AURORA_MIST("aurora_mist", "Aurora", "অরোরা"),
    SLATE_GRID("slate_grid", "Minimal", "মিনিমাল");

    companion object {
        fun fromId(id: String?): ThemeBackgroundStyle = entries.firstOrNull { it.id == id } ?: CLEAN
    }
}

/**
 * Tier 2: Gradient Presets for `GRADIENT` card style.
 */
enum class CardGradientPreset(
    val id: String,
    val labelEn: String,
    val colors: List<Color>
) {
    EMERALD("emerald", "Emerald", listOf(Color(0xFF0F172A), Color(0xFF047857), Color(0xFF10B981))),
    NAVY("navy", "Navy", listOf(Color(0xFF0B1120), Color(0xFF1E3A8A), Color(0xFF2563EB))),
    PURPLE("purple", "Purple", listOf(Color(0xFF2E1065), Color(0xFF6D28D9), Color(0xFFC084FC))),
    SUNSET("sunset", "Sunset", listOf(Color(0xFF7C2D12), Color(0xFFEA580C), Color(0xFFFBBF24))),
    PINK_CORAL("pink_coral", "Pink Coral", listOf(Color(0xFF831843), Color(0xFFDB2777), Color(0xFFFB7185)));

    companion object {
        fun fromId(id: String?): CardGradientPreset = entries.firstOrNull { it.id == id } ?: EMERALD
    }
}

/**
 * Tier 2: All 10 Card Materials & Textures.
 */
enum class CardMaterialStyle(
    val id: String,
    val labelEn: String,
    val labelBn: String,
    val taglineEn: String,
    val isDarkText: Boolean = false
) {
    WATER_GLASS("water_glass", "Water Glass", "ওয়াটার গ্লাস", "Translucent aqua waves"),
    FLOWER("flower", "Flower", "ফ্লাওয়ার", "Botanical pastel petals", isDarkText = true),
    EMBOSSED_3D("embossed_3d", "Embossed 3D", "এমবসড ৩ডি", "Raised bevel depth"),
    GRADIENT("gradient", "Gradient", "গ্রেডিয়েন্ট", "Rich color sweeps"),
    NEUMORPHIC("neumorphic", "Neumorphic", "নিউমরফিক", "Soft dual shadows", isDarkText = true),
    METALLIC("metallic", "Metallic", "মেটালিক", "Brushed titanium sheen"),
    HOLOGRAPHIC("holographic", "Holographic", "হলোগ্রাফিক", "Iridescent prism shimmer"),
    CARBON_FIBER("carbon_fiber", "Carbon Fiber", "কার্বন ফাইবার", "Tactile woven weave"),
    FROSTED_BENTO("frosted_bento", "Frosted Bento", "ফ্রস্টেড বেন্টো", "Layered translucent tiles", isDarkText = true),
    LINEN("linen", "Linen", "লিনেন", "Warm stitched fabric", isDarkText = true);

    companion object {
        fun fromId(id: String?): CardMaterialStyle = entries.firstOrNull { it.id == id } ?: GRADIENT
        val allIds: Set<String> = entries.map { it.id }.toSet()
    }
}

/**
 * Admin Control Modes for the 3-Tier Theme System.
 */
enum class AdminThemeMode(val id: String, val labelEn: String, val labelBn: String, val descEn: String) {
    FORCE_GLOBAL(
        id = "force_global",
        labelEn = "Force Global Theme",
        labelBn = "গ্লোবাল থিম বাধ্যতামূলক",
        descEn = "All users see the Admin's global default; personal edits are paused."
    ),
    DEFAULT_PLUS_PERSONAL(
        id = "default_plus_personal",
        labelEn = "Default + Personal",
        labelBn = "ডিফল্ট + ব্যক্তিগত থিম",
        descEn = "Admin sets the default; users freely customize their own style."
    ),
    SELECTIVE_ACCESS(
        id = "selective",
        labelEn = "Selective Theme Access",
        labelBn = "নির্বাচিত থিম অ্যাক্সেস",
        descEn = "Users may pick only from card materials approved by Admin."
    );

    companion object {
        fun fromId(id: String?): AdminThemeMode = entries.firstOrNull { it.id == id } ?: DEFAULT_PLUS_PERSONAL
    }
}

data class ThemeConfig(
    val appMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accent: ThemeAccent = ThemeAccent.EMERALD,
    val backgroundStyle: ThemeBackgroundStyle = ThemeBackgroundStyle.CLEAN,
    val cardStyle: CardMaterialStyle = CardMaterialStyle.GRADIENT,
    val gradientPreset: CardGradientPreset = CardGradientPreset.EMERALD,
    val roundnessDp: Float = 22f,
    val shadowDp: Float = 4f,
    val fontScale: Float = 1.0f
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("appMode", appMode.name)
        put("accent", accent.id)
        put("backgroundStyle", backgroundStyle.id)
        put("cardStyle", cardStyle.id)
        put("gradientPreset", gradientPreset.id)
        put("roundnessDp", roundnessDp.coerceIn(10f, 32f).toDouble())
        put("shadowDp", shadowDp.coerceIn(0f, 12f).toDouble())
        put("fontScale", fontScale.coerceIn(0.9f, 1.18f).toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThemeConfig {
            if (obj == null) return ThemeConfig()
            val mode = runCatching { AppThemeMode.valueOf(obj.optString("appMode", AppThemeMode.SYSTEM.name)) }
                .getOrDefault(AppThemeMode.SYSTEM)
            return ThemeConfig(
                appMode = mode,
                accent = ThemeAccent.fromId(obj.optString("accent")),
                backgroundStyle = ThemeBackgroundStyle.fromId(obj.optString("backgroundStyle")),
                cardStyle = CardMaterialStyle.fromId(obj.optString("cardStyle")),
                gradientPreset = CardGradientPreset.fromId(obj.optString("gradientPreset")),
                roundnessDp = obj.optDouble("roundnessDp", 22.0).toFloat().coerceIn(10f, 32f),
                shadowDp = obj.optDouble("shadowDp", 4.0).toFloat().coerceIn(0f, 12f),
                fontScale = obj.optDouble("fontScale", 1.0).toFloat().coerceIn(0.9f, 1.18f)
            )
        }
    }
}

data class AdminThemeSettings(
    val mode: AdminThemeMode = AdminThemeMode.DEFAULT_PLUS_PERSONAL,
    val lockGlobal: Boolean = false,
    val defaultTheme: ThemeConfig = ThemeConfig(),
    val availableThemes: Set<CardMaterialStyle> = CardMaterialStyle.entries.toSet(),
    val featuredTheme: CardMaterialStyle = CardMaterialStyle.WATER_GLASS,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("mode", mode.id)
        put("lockGlobal", lockGlobal)
        put("defaultTheme", defaultTheme.toJson())
        put("availableThemes", JSONArray().apply { availableThemes.forEach { put(it.id) } })
        put("featuredTheme", featuredTheme.id)
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(raw: String?): AdminThemeSettings {
            if (raw.isNullOrBlank()) return AdminThemeSettings()
            return runCatching {
                val obj = JSONObject(raw)
                val arr = obj.optJSONArray("availableThemes")
                val allowed = if (arr != null && arr.length() > 0) {
                    buildSet {
                        for (i in 0 until arr.length()) {
                            add(CardMaterialStyle.fromId(arr.optString(i)))
                        }
                    }
                } else {
                    CardMaterialStyle.entries.toSet()
                }
                AdminThemeSettings(
                    mode = AdminThemeMode.fromId(obj.optString("mode")),
                    lockGlobal = obj.optBoolean("lockGlobal", false),
                    defaultTheme = ThemeConfig.fromJson(obj.optJSONObject("defaultTheme")),
                    availableThemes = allowed,
                    featuredTheme = CardMaterialStyle.fromId(obj.optString("featuredTheme", CardMaterialStyle.WATER_GLASS.id)),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            }.getOrDefault(AdminThemeSettings())
        }
    }
}

data class UserThemePrefs(
    val personalTheme: ThemeConfig? = null,
    val accountCardStyles: Map<Long, CardMaterialStyle> = emptyMap(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        if (personalTheme != null) {
            put("personalTheme", personalTheme.toJson())
        }
        val acctObj = JSONObject()
        accountCardStyles.forEach { (id, style) -> acctObj.put(id.toString(), style.id) }
        put("accountCardStyles", acctObj)
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(raw: String?): UserThemePrefs {
            if (raw.isNullOrBlank()) return UserThemePrefs()
            return runCatching {
                val obj = JSONObject(raw)
                val personal = if (obj.has("personalTheme") && !obj.isNull("personalTheme")) {
                    ThemeConfig.fromJson(obj.optJSONObject("personalTheme"))
                } else {
                    null
                }
                val mapObj = obj.optJSONObject("accountCardStyles")
                val acctMap = buildMap<Long, CardMaterialStyle> {
                    if (mapObj != null) {
                        val keys = mapObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            k.toLongOrNull()?.let { id ->
                                put(id, CardMaterialStyle.fromId(mapObj.optString(k)))
                            }
                        }
                    }
                }
                UserThemePrefs(
                    personalTheme = personal,
                    accountCardStyles = acctMap,
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            }.getOrDefault(UserThemePrefs())
        }
    }
}

data class ResolvedTheme(
    val config: ThemeConfig,
    val effectiveCardStyle: CardMaterialStyle,
    val isLockedByAdmin: Boolean,
    val allowedStyles: Set<CardMaterialStyle>,
    val featuredTheme: CardMaterialStyle,
    val isPreviewActive: Boolean
)

/**
 * Single deterministic 3-tier theme resolver.
 * Never mutates userPrefs or database records.
 */
object DynamicThemeResolver {
    fun resolveTheme(
        adminSettings: AdminThemeSettings,
        userPrefs: UserThemePrefs,
        accountId: Long? = null,
        previewOverride: ThemeConfig? = null
    ): ResolvedTheme {
        val isLocked = adminSettings.lockGlobal || adminSettings.mode == AdminThemeMode.FORCE_GLOBAL
        val allowed = if (adminSettings.mode == AdminThemeMode.SELECTIVE_ACCESS) {
            adminSettings.availableThemes.ifEmpty { setOf(adminSettings.defaultTheme.cardStyle) }
        } else {
            CardMaterialStyle.entries.toSet()
        }

        // 1. Live Preview override inside Theme Studio takes top priority.
        if (previewOverride != null) {
            val previewCard = if (adminSettings.mode == AdminThemeMode.SELECTIVE_ACCESS && previewOverride.cardStyle !in allowed) {
                adminSettings.defaultTheme.cardStyle
            } else {
                previewOverride.cardStyle
            }
            return ResolvedTheme(
                config = previewOverride.copy(cardStyle = previewCard),
                effectiveCardStyle = previewCard,
                isLockedByAdmin = isLocked,
                allowedStyles = allowed,
                featuredTheme = adminSettings.featuredTheme,
                isPreviewActive = true
            )
        }

        // 2. Global Lock or FORCE_GLOBAL mode enforces Admin's default (user prefs remain untouched in storage).
        if (isLocked) {
            return ResolvedTheme(
                config = adminSettings.defaultTheme,
                effectiveCardStyle = adminSettings.defaultTheme.cardStyle,
                isLockedByAdmin = true,
                allowedStyles = setOf(adminSettings.defaultTheme.cardStyle),
                featuredTheme = adminSettings.featuredTheme,
                isPreviewActive = false
            )
        }

        // 3. Start from user personal theme or fall back to Admin default.
        val base = userPrefs.personalTheme ?: adminSettings.defaultTheme

        // 4. Enforce SELECTIVE_ACCESS allow-list fallback.
        val resolvedBaseCard = if (adminSettings.mode == AdminThemeMode.SELECTIVE_ACCESS && base.cardStyle !in allowed) {
            adminSettings.defaultTheme.cardStyle
        } else {
            base.cardStyle
        }

        // 5. Apply per-account override if requested and allowed by Admin.
        val accountStyle = accountId?.let { userPrefs.accountCardStyles[it] }
        val finalCardStyle = if (accountStyle != null && (adminSettings.mode != AdminThemeMode.SELECTIVE_ACCESS || accountStyle in allowed)) {
            accountStyle
        } else {
            resolvedBaseCard
        }

        return ResolvedTheme(
            config = base.copy(cardStyle = resolvedBaseCard),
            effectiveCardStyle = finalCardStyle,
            isLockedByAdmin = false,
            allowedStyles = allowed,
            featuredTheme = adminSettings.featuredTheme,
            isPreviewActive = false
        )
    }

    fun isStyleSelectable(style: CardMaterialStyle, adminSettings: AdminThemeSettings): Boolean {
        if (adminSettings.lockGlobal || adminSettings.mode == AdminThemeMode.FORCE_GLOBAL) {
            return style == adminSettings.defaultTheme.cardStyle
        }
        return if (adminSettings.mode == AdminThemeMode.SELECTIVE_ACCESS) {
            style in adminSettings.availableThemes
        } else {
            true
        }
    }
}

/**
 * Isolated preferences store for the Theme Studio.
 * Survives logout/login and never shares keys with auth vaults or Room financial tables.
 */
class DynamicThemeStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadAdminSettings(): AdminThemeSettings =
        AdminThemeSettings.fromJson(prefs.getString(KEY_ADMIN_SETTINGS, null))

    fun saveAdminSettings(settings: AdminThemeSettings) {
        prefs.edit().putString(KEY_ADMIN_SETTINGS, settings.toJson().toString()).apply()
    }

    fun loadUserPrefs(userId: String = DEFAULT_USER_ID): UserThemePrefs {
        val key = userPrefsKey(userId)
        val raw = prefs.getString(key, null)
            ?: if (userId == DEFAULT_USER_ID) prefs.getString(KEY_USER_PREFS, null) else null
        return UserThemePrefs.fromJson(raw)
    }

    fun saveUserPrefs(userPrefs: UserThemePrefs, userId: String = DEFAULT_USER_ID) {
        val editor = prefs.edit().putString(userPrefsKey(userId), userPrefs.toJson().toString())
        if (userId == DEFAULT_USER_ID) {
            editor.putString(KEY_USER_PREFS, userPrefs.toJson().toString())
        }
        editor.apply()
    }

    private fun userPrefsKey(userId: String): String {
        val safe = userId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { DEFAULT_USER_ID }
        return "${KEY_USER_PREFS}_$safe"
    }

    companion object {
        const val DEFAULT_USER_ID = "local_default"
        private const val PREFS_NAME = "finance_manager_theme_studio"
        private const val KEY_ADMIN_SETTINGS = "global_theme_settings_json"
        private const val KEY_USER_PREFS = "user_theme_preferences_json"
    }
}

/**
 * Reactive controller powering live Theme Studio previews, personal overrides,
 * per-account card branding, per-user isolation, and Admin Theme Control Center actions.
 */
class ThemeStudioManager(
    private val store: DynamicThemeStore,
    initialUserId: String = DynamicThemeStore.DEFAULT_USER_ID
) {
    private var activeUserId: String = initialUserId

    private val _adminSettings = MutableStateFlow(store.loadAdminSettings())
    val adminSettings: StateFlow<AdminThemeSettings> = _adminSettings.asStateFlow()

    private val _userPrefs = MutableStateFlow(store.loadUserPrefs(activeUserId))
    val userPrefs: StateFlow<UserThemePrefs> = _userPrefs.asStateFlow()

    private val _previewOverride = MutableStateFlow<ThemeConfig?>(null)
    val previewOverride: StateFlow<ThemeConfig?> = _previewOverride.asStateFlow()

    private val _resolvedTheme = MutableStateFlow(
        DynamicThemeResolver.resolveTheme(_adminSettings.value, _userPrefs.value)
    )
    val resolvedTheme: StateFlow<ResolvedTheme> = _resolvedTheme.asStateFlow()

    fun switchUser(userId: String) {
        activeUserId = userId.ifBlank { DynamicThemeStore.DEFAULT_USER_ID }
        _previewOverride.value = null
        _userPrefs.value = store.loadUserPrefs(activeUserId)
        recompute()
    }

    private fun recompute() {
        _resolvedTheme.value = DynamicThemeResolver.resolveTheme(
            adminSettings = _adminSettings.value,
            userPrefs = _userPrefs.value,
            previewOverride = _previewOverride.value
        )
    }

    fun resolveForAccount(accountId: Long): ResolvedTheme =
        DynamicThemeResolver.resolveTheme(
            adminSettings = _adminSettings.value,
            userPrefs = _userPrefs.value,
            accountId = accountId
        )

    fun setPreviewOverride(config: ThemeConfig?) {
        _previewOverride.value = config
        recompute()
    }

    fun applyUserTheme(config: ThemeConfig): Boolean {
        val currentAdmin = _adminSettings.value
        if (currentAdmin.lockGlobal || currentAdmin.mode == AdminThemeMode.FORCE_GLOBAL) {
            return false
        }
        val safeCard = if (currentAdmin.mode == AdminThemeMode.SELECTIVE_ACCESS && config.cardStyle !in currentAdmin.availableThemes) {
            currentAdmin.defaultTheme.cardStyle
        } else {
            config.cardStyle
        }
        val nextPrefs = _userPrefs.value.copy(
            personalTheme = config.copy(cardStyle = safeCard),
            updatedAt = System.currentTimeMillis()
        )
        store.saveUserPrefs(nextPrefs, activeUserId)
        _userPrefs.value = nextPrefs
        _previewOverride.value = null
        recompute()
        return true
    }

    fun resetUserThemeToDefault() {
        val nextPrefs = _userPrefs.value.copy(
            personalTheme = null,
            updatedAt = System.currentTimeMillis()
        )
        store.saveUserPrefs(nextPrefs, activeUserId)
        _userPrefs.value = nextPrefs
        _previewOverride.value = null
        recompute()
    }

    fun setQuickWelcomeAccent(accent: ThemeAccent, cardStyle: CardMaterialStyle? = null) {
        val base = _userPrefs.value.personalTheme ?: _adminSettings.value.defaultTheme
        applyUserTheme(base.copy(accent = accent, cardStyle = cardStyle ?: base.cardStyle))
    }

    fun syncAppThemeMode(appMode: AppThemeMode) {
        val base = _userPrefs.value.personalTheme ?: _adminSettings.value.defaultTheme
        val nextPrefs = _userPrefs.value.copy(
            personalTheme = base.copy(appMode = appMode),
            updatedAt = System.currentTimeMillis()
        )
        store.saveUserPrefs(nextPrefs, activeUserId)
        _userPrefs.value = nextPrefs
        recompute()
    }

    fun setAccountCardStyle(accountId: Long, style: CardMaterialStyle?) {
        val currentMap = _userPrefs.value.accountCardStyles.toMutableMap()
        if (style == null) {
            currentMap.remove(accountId)
        } else {
            currentMap[accountId] = style
        }
        val nextPrefs = _userPrefs.value.copy(
            accountCardStyles = currentMap,
            updatedAt = System.currentTimeMillis()
        )
        store.saveUserPrefs(nextPrefs, activeUserId)
        _userPrefs.value = nextPrefs
        recompute()
    }

    // --- Admin Controls ---
    private fun updateAdmin(transform: (AdminThemeSettings) -> AdminThemeSettings) {
        val next = transform(_adminSettings.value).copy(updatedAt = System.currentTimeMillis())
        store.saveAdminSettings(next)
        _adminSettings.value = next
        recompute()
    }

    fun setAdminMode(mode: AdminThemeMode) = updateAdmin { it.copy(mode = mode) }

    /** Enables/disables Global Theme Lock WITHOUT wiping users' personal preferences. */
    fun setGlobalThemeLock(locked: Boolean) = updateAdmin { it.copy(lockGlobal = locked) }

    fun setAdminDefaultTheme(config: ThemeConfig) = updateAdmin { it.copy(defaultTheme = config) }

    fun setFeaturedTheme(style: CardMaterialStyle) = updateAdmin { it.copy(featuredTheme = style) }

    fun toggleAvailableTheme(style: CardMaterialStyle) = updateAdmin { settings ->
        val updated = settings.availableThemes.toMutableSet()
        if (style in updated) {
            // Always keep at least one theme enabled (and keep the default theme valid).
            if (updated.size > 1 && style != settings.defaultTheme.cardStyle) {
                updated.remove(style)
            }
        } else {
            updated.add(style)
        }
        settings.copy(availableThemes = updated)
    }

    /** Forces all devices/users to adopt the current default theme immediately. */
    fun forceUpdateAllUsers() {
        updateAdmin { it.copy(mode = AdminThemeMode.FORCE_GLOBAL, lockGlobal = true) }
    }

    fun updateAdminPolicy(settings: AdminThemeSettings) = updateAdmin { settings }

    suspend fun pullGlobalFromCloud(client: com.example.cloud.SupabaseClient): Result<Boolean> = runCatching {
        val row = client.fetchGlobalThemeSettings().getOrThrow() ?: return@runCatching false
        val modeStr = row.optString("mode", "")
        val lockGlobal = row.optBoolean("lock_global", false)
        val featured = row.optString("featured_theme", "")
        val defaultThemeObj = row.optJSONObject("default_theme_json")
        val availArr = row.optJSONArray("available_themes_json")
        val mode = when (modeStr) {
            "force_global" -> AdminThemeMode.FORCE_GLOBAL
            "selective" -> AdminThemeMode.SELECTIVE_ACCESS
            else -> AdminThemeMode.DEFAULT_PLUS_PERSONAL
        }
        val current = _adminSettings.value
        val parsedDefault = if (defaultThemeObj != null && defaultThemeObj.length() > 0) {
            ThemeConfig.fromJson(defaultThemeObj)
        } else current.defaultTheme
        val parsedAvailable = if (availArr != null && availArr.length() > 0) {
            buildSet {
                for (i in 0 until availArr.length()) {
                    add(CardMaterialStyle.fromId(availArr.optString(i)))
                }
            }
        } else current.availableThemes
        updateAdminPolicy(
            current.copy(
                mode = mode,
                lockGlobal = lockGlobal,
                defaultTheme = parsedDefault,
                availableThemes = parsedAvailable.ifEmpty { current.availableThemes },
                featuredTheme = if (featured.isNotBlank()) CardMaterialStyle.fromId(featured) else current.featuredTheme
            )
        )
        true
    }

    suspend fun pushGlobalToCloud(
        client: com.example.cloud.SupabaseClient,
        accessToken: String
    ): Result<Unit> {
        val s = _adminSettings.value
        val modeStr = when (s.mode) {
            AdminThemeMode.FORCE_GLOBAL -> "force_global"
            AdminThemeMode.SELECTIVE_ACCESS -> "selective"
            AdminThemeMode.DEFAULT_PLUS_PERSONAL -> "default_plus_personal"
        }
        val availArr = org.json.JSONArray().apply {
            s.availableThemes.forEach { put(it.id) }
        }
        return client.updateGlobalThemeSettings(
            accessToken = accessToken,
            mode = modeStr,
            lockGlobal = s.lockGlobal,
            defaultThemeJson = s.defaultTheme.toJson(),
            availableThemesJson = availArr,
            featuredTheme = s.featuredTheme.id
        ).map { Unit }
    }

    suspend fun pushUserPrefsToCloud(
        client: com.example.cloud.SupabaseClient,
        accessToken: String,
        userId: String
    ): Result<Unit> {
        val prefs = _userPrefs.value
        val cardMap = org.json.JSONObject().apply {
            prefs.accountCardStyles.forEach { (accId, style) -> put(accId.toString(), style.id) }
        }
        return client.upsertUserThemePreference(
            accessToken = accessToken,
            userId = userId,
            personalThemeJson = prefs.personalTheme?.toJson(),
            accountCardStylesJson = cardMap
        )
    }

    suspend fun pullUserPrefsFromCloud(
        client: com.example.cloud.SupabaseClient,
        accessToken: String,
        userId: String
    ): Result<Boolean> = runCatching {
        val row = client.fetchUserThemePreference(accessToken, userId).getOrThrow() ?: return@runCatching false
        val personalObj = row.optJSONObject("personal_theme_json")
        val cardObj = row.optJSONObject("account_card_styles_json")
        val current = _userPrefs.value
        val parsedPersonal = if (personalObj != null && personalObj.length() > 0) {
            ThemeConfig.fromJson(personalObj)
        } else current.personalTheme
        val parsedCards = if (cardObj != null && cardObj.length() > 0) {
            buildMap {
                val keys = cardObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val accId = key.toLongOrNull() ?: continue
                    val styleId = cardObj.optString(key, "")
                    if (styleId.isNotBlank()) put(accId, CardMaterialStyle.fromId(styleId))
                }
            }
        } else current.accountCardStyles
        val next = current.copy(
            personalTheme = parsedPersonal,
            accountCardStyles = parsedCards,
            updatedAt = System.currentTimeMillis()
        )
        store.saveUserPrefs(next, userId)
        if (activeUserId == userId) {
            _userPrefs.value = next
            recompute()
        }
        true
    }

    /** Resets Admin rules and clears current user's personal override back to clean Emerald default. */
    fun resetAllToDefault() {
        val freshAdmin = AdminThemeSettings()
        store.saveAdminSettings(freshAdmin)
        _adminSettings.value = freshAdmin
        val freshUser = UserThemePrefs()
        store.saveUserPrefs(freshUser, activeUserId)
        _userPrefs.value = freshUser
        _previewOverride.value = null
        recompute()
    }
}

val LocalDynamicTheme = staticCompositionLocalOf {
    ResolvedTheme(
        config = ThemeConfig(),
        effectiveCardStyle = CardMaterialStyle.GRADIENT,
        isLockedByAdmin = false,
        allowedStyles = CardMaterialStyle.entries.toSet(),
        featuredTheme = CardMaterialStyle.WATER_GLASS,
        isPreviewActive = false
    )
}
