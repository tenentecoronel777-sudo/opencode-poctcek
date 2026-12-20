package com.example.core

import android.content.Context
import android.content.SharedPreferences
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.LayoutDensity
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

data class AppPreferencesState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.VIOLET,
    val layoutDensity: LayoutDensity = LayoutDensity.COMFORTABLE,
    val fontScale: Float = 1.0f,
    val showLineNumbers: Boolean = true,
    val autoReadTts: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val serverPort: Int = 4096,
    val pairingCode: String = "OC-0000",
    val activeMode: String = "code",
    val activeModelId: String = "gemini-4-hydrogen",
    val activeProviderId: String = "firebase_gemini",
    val activeProjectId: String = "default-pocket",
    val extWorkspaceFs: Boolean = true,
    val extWebViewAgent: Boolean = true,
    val extVoiceTts: Boolean = true,
    val extImageStudio: Boolean = true,
    val extLocalCalendar: Boolean = true,
    val extLocalServer: Boolean = true,
    val autoRouteModel: Boolean = true,
    val memoryAutoLearn: Boolean = true,
    val userName: String = ""
)

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("opencode_pocket_prefs", Context.MODE_PRIVATE)
    private val secretPrefs: SharedPreferences =
        context.getSharedPreferences("opencode_pocket_keys", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<AppPreferencesState> = _state.asStateFlow()

    private fun loadState(): AppPreferencesState {
        var pairing = prefs.getString("pairing_code", null)
        if (pairing.isNullOrBlank()) {
            pairing = generatePairingCode()
            prefs.edit().putString("pairing_code", pairing).apply()
        }
        return AppPreferencesState(
            themeMode = ThemeMode.fromId(prefs.getString("theme_mode", "dark") ?: "dark"),
            accentPreset = AccentPreset.fromId(prefs.getString("accent_preset", "violet") ?: "violet"),
            layoutDensity = LayoutDensity.fromId(
                prefs.getString("layout_density", "comfortable") ?: "comfortable"
            ),
            fontScale = prefs.getFloat("font_scale", 1.0f),
            showLineNumbers = prefs.getBoolean("show_line_numbers", true),
            autoReadTts = prefs.getBoolean("auto_read_tts", false),
            notificationsEnabled = prefs.getBoolean("notifications_enabled", true),
            serverPort = prefs.getInt("server_port", 4096),
            pairingCode = pairing,
            activeMode = prefs.getString("active_mode", "code") ?: "code",
            activeModelId = prefs.getString("active_model_id", "gemini-4-hydrogen") ?: "gemini-4-hydrogen",
            activeProviderId = prefs.getString("active_provider_id", "firebase_gemini") ?: "firebase_gemini",
            activeProjectId = prefs.getString("active_project_id", "default-pocket") ?: "default-pocket",
            extWorkspaceFs = prefs.getBoolean("ext_workspace_fs", true),
            extWebViewAgent = prefs.getBoolean("ext_webview_agent", true),
            extVoiceTts = prefs.getBoolean("ext_voice_tts", true),
            extImageStudio = prefs.getBoolean("ext_image_studio", true),
            extLocalCalendar = prefs.getBoolean("ext_local_calendar", true),
            extLocalServer = prefs.getBoolean("ext_local_server", true),
            autoRouteModel = prefs.getBoolean("auto_route_model", true),
            memoryAutoLearn = prefs.getBoolean("memory_auto_learn", true),
            userName = prefs.getString("user_name", "") ?: ""
        )
    }

    private fun generatePairingCode(): String {
        val num = Random.nextInt(1000, 9999)
        val suffix = ('A'..'Z').random().toString() + ('A'..'Z').random().toString()
        return "OC-$num-$suffix"
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.id).apply()
        _state.value = _state.value.copy(themeMode = mode)
    }

    fun setAccentPreset(accent: AccentPreset) {
        prefs.edit().putString("accent_preset", accent.id).apply()
        _state.value = _state.value.copy(accentPreset = accent)
    }

    fun setLayoutDensity(density: LayoutDensity) {
        prefs.edit().putString("layout_density", density.id).apply()
        _state.value = _state.value.copy(layoutDensity = density)
    }

    fun setFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.25f)
        prefs.edit().putFloat("font_scale", clamped).apply()
        _state.value = _state.value.copy(fontScale = clamped)
    }

    fun setShowLineNumbers(show: Boolean) {
        prefs.edit().putBoolean("show_line_numbers", show).apply()
        _state.value = _state.value.copy(showLineNumbers = show)
    }

    fun setAutoReadTts(enabled: Boolean) {
        prefs.edit().putBoolean("auto_read_tts", enabled).apply()
        _state.value = _state.value.copy(autoReadTts = enabled)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
        _state.value = _state.value.copy(notificationsEnabled = enabled)
    }

    fun setServerPort(port: Int) {
        val clamped = port.coerceIn(1024, 65535)
        prefs.edit().putInt("server_port", clamped).apply()
        _state.value = _state.value.copy(serverPort = clamped)
    }

    fun regeneratePairingCode(): String {
        val code = generatePairingCode()
        prefs.edit().putString("pairing_code", code).apply()
        _state.value = _state.value.copy(pairingCode = code)
        return code
    }

    fun setActiveMode(mode: String) {
        prefs.edit().putString("active_mode", mode).apply()
        _state.value = _state.value.copy(activeMode = mode)
    }

    fun setActiveProviderAndModel(providerId: String, modelId: String) {
        prefs.edit()
            .putString("active_provider_id", providerId)
            .putString("active_model_id", modelId)
            .apply()
        _state.value = _state.value.copy(
            activeProviderId = providerId,
            activeModelId = modelId
        )
    }

    fun setActiveProject(projectId: String) {
        prefs.edit().putString("active_project_id", projectId).apply()
        _state.value = _state.value.copy(activeProjectId = projectId)
    }

    fun setExtensionEnabled(key: String, enabled: Boolean) {
        prefs.edit().putBoolean(key, enabled).apply()
        _state.value = loadState()
    }

    fun setAutoRouteModel(enabled: Boolean) {
        prefs.edit().putBoolean("auto_route_model", enabled).apply()
        _state.value = _state.value.copy(autoRouteModel = enabled)
    }

    fun setMemoryAutoLearn(enabled: Boolean) {
        prefs.edit().putBoolean("memory_auto_learn", enabled).apply()
        _state.value = _state.value.copy(memoryAutoLearn = enabled)
    }

    fun setUserName(name: String) {
        prefs.edit().putString("user_name", name.trim()).apply()
        _state.value = _state.value.copy(userName = name.trim())
    }

    // User-entered API keys for optional third-party/custom providers stored only on device.
    fun saveProviderApiKey(providerId: String, apiKey: String) {
        if (apiKey.isBlank()) {
            secretPrefs.edit().remove("key_$providerId").apply()
        } else {
            secretPrefs.edit().putString("key_$providerId", apiKey.trim()).apply()
        }
    }

    fun getProviderApiKey(providerId: String): String =
        secretPrefs.getString("key_$providerId", "") ?: ""

    fun hasProviderApiKey(providerId: String): Boolean =
        getProviderApiKey(providerId).isNotBlank()

    fun deleteProviderApiKey(providerId: String) {
        secretPrefs.edit().remove("key_$providerId").apply()
    }

    fun getGithubUsername(): String = prefs.getString("github_username", "") ?: ""
    fun saveGithubUsername(username: String) {
        prefs.edit().putString("github_username", username.trim()).apply()
    }

    fun getGithubToken(): String = secretPrefs.getString("github_token", "") ?: ""
    fun saveGithubToken(token: String) {
        if (token.isBlank()) {
            secretPrefs.edit().remove("github_token").apply()
        } else {
            secretPrefs.edit().putString("github_token", token.trim()).apply()
        }
    }
}
