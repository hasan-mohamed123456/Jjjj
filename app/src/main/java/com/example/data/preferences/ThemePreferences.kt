package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ChatWallpaperPreset
import com.example.data.model.CustomSticker
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.watsChatDataStore: DataStore<Preferences> by preferencesDataStore(name = "watschat_prefs")

class ThemePreferences(context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CHAT_WALLPAPER = stringPreferencesKey("chat_wallpaper")
        val READ_RECEIPTS = booleanPreferencesKey("read_receipts")
        val ENTER_TO_SEND = booleanPreferencesKey("enter_to_send")
        val LAST_SEEN_VISIBLE = booleanPreferencesKey("last_seen_visible")
        val HIDE_PREVIEW_LOCKED = booleanPreferencesKey("hide_preview_locked")
        val APP_LOCK_PIN = stringPreferencesKey("app_lock_pin")
        val WEBSOCKET_URL = stringPreferencesKey("websocket_url")
        val WEBSOCKET_ENABLED = booleanPreferencesKey("websocket_enabled")
        val LOCAL_SESSION_JSON = stringPreferencesKey("local_session_json")
        val CUSTOM_STICKERS_JSON = stringPreferencesKey("custom_stickers_json")
        val PENDING_REG_NAME = stringPreferencesKey("pending_reg_name")
        val PENDING_REG_PHONE = stringPreferencesKey("pending_reg_phone")
        val PENDING_REG_PHOTO = stringPreferencesKey("pending_reg_photo")
    }

    val themeMode: Flow<ThemeMode> = appContext.watsChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val chatWallpaper: Flow<ChatWallpaperPreset> = appContext.watsChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.CHAT_WALLPAPER] ?: ChatWallpaperPreset.CLASSIC.name
        ChatWallpaperPreset.entries.firstOrNull { it.name == raw } ?: ChatWallpaperPreset.CLASSIC
    }

    val readReceiptsEnabled: Flow<Boolean> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.READ_RECEIPTS] ?: true
    }

    val enterToSend: Flow<Boolean> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.ENTER_TO_SEND] ?: false
    }

    val lastSeenVisible: Flow<Boolean> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.LAST_SEEN_VISIBLE] ?: true
    }

    val hidePreviewWhenLocked: Flow<Boolean> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.HIDE_PREVIEW_LOCKED] ?: false
    }

    val appLockPin: Flow<String?> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.APP_LOCK_PIN]?.takeIf { it.length == 4 }
    }

    val webSocketUrl: Flow<String> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.WEBSOCKET_URL].orEmpty()
    }

    val webSocketEnabled: Flow<Boolean> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.WEBSOCKET_ENABLED] ?: false
    }

    val localSessionProfile: Flow<UserProfile?> = appContext.watsChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.LOCAL_SESSION_JSON].orEmpty()
        if (raw.isBlank()) null else decodeUserProfile(raw)
    }

    val customStickers: Flow<List<CustomSticker>> = appContext.watsChatDataStore.data.map { prefs ->
        decodeStickers(prefs[Keys.CUSTOM_STICKERS_JSON].orEmpty())
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.watsChatDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setChatWallpaper(preset: ChatWallpaperPreset) {
        appContext.watsChatDataStore.edit { it[Keys.CHAT_WALLPAPER] = preset.name }
    }

    suspend fun setReadReceiptsEnabled(enabled: Boolean) {
        appContext.watsChatDataStore.edit { it[Keys.READ_RECEIPTS] = enabled }
    }

    suspend fun setEnterToSend(enabled: Boolean) {
        appContext.watsChatDataStore.edit { it[Keys.ENTER_TO_SEND] = enabled }
    }

    suspend fun setLastSeenVisible(visible: Boolean) {
        appContext.watsChatDataStore.edit { it[Keys.LAST_SEEN_VISIBLE] = visible }
    }

    suspend fun setHidePreviewWhenLocked(hide: Boolean) {
        appContext.watsChatDataStore.edit { it[Keys.HIDE_PREVIEW_LOCKED] = hide }
    }

    suspend fun setAppLockPin(pin: String?) {
        appContext.watsChatDataStore.edit {
            val clean = pin?.filter { ch -> ch.isDigit() }?.take(4)
            if (!clean.isNullOrBlank() && clean.length == 4) {
                it[Keys.APP_LOCK_PIN] = clean
            } else {
                it.remove(Keys.APP_LOCK_PIN)
            }
        }
    }

    suspend fun setWebSocketConfig(url: String, enabled: Boolean) {
        appContext.watsChatDataStore.edit {
            it[Keys.WEBSOCKET_URL] = url.trim()
            it[Keys.WEBSOCKET_ENABLED] = enabled
        }
    }

    suspend fun saveLocalSession(profile: UserProfile) {
        appContext.watsChatDataStore.edit {
            it[Keys.LOCAL_SESSION_JSON] = encodeUserProfile(profile)
        }
    }

    suspend fun clearLocalSession() {
        appContext.watsChatDataStore.edit {
            it.remove(Keys.LOCAL_SESSION_JSON)
        }
    }

    suspend fun addCustomSticker(base64: String, label: String): CustomSticker {
        val sticker = CustomSticker(
            id = "stk_${UUID.randomUUID().toString().take(8)}",
            base64 = base64,
            label = label.trim().take(40)
        )
        appContext.watsChatDataStore.edit { prefs ->
            val current = decodeStickers(prefs[Keys.CUSTOM_STICKERS_JSON].orEmpty())
            val updated = (listOf(sticker) + current).take(30)
            prefs[Keys.CUSTOM_STICKERS_JSON] = encodeStickers(updated)
        }
        return sticker
    }

    suspend fun deleteCustomSticker(stickerId: String) {
        appContext.watsChatDataStore.edit { prefs ->
            val current = decodeStickers(prefs[Keys.CUSTOM_STICKERS_JSON].orEmpty())
            prefs[Keys.CUSTOM_STICKERS_JSON] = encodeStickers(current.filterNot { it.id == stickerId })
        }
    }

    suspend fun savePendingRegistration(name: String, phone: String?, photoBase64: String?) {
        appContext.watsChatDataStore.edit {
            it[Keys.PENDING_REG_NAME] = name.trim().take(80)
            if (!phone.isNullOrBlank()) it[Keys.PENDING_REG_PHONE] = phone.trim().take(30) else it.remove(Keys.PENDING_REG_PHONE)
            if (!photoBase64.isNullOrBlank()) it[Keys.PENDING_REG_PHOTO] = photoBase64 else it.remove(Keys.PENDING_REG_PHOTO)
        }
    }

    suspend fun consumePendingRegistration(): Triple<String?, String?, String?> {
        var result: Triple<String?, String?, String?> = Triple(null, null, null)
        appContext.watsChatDataStore.edit { prefs ->
            result = Triple(
                prefs[Keys.PENDING_REG_NAME]?.takeIf { it.isNotBlank() },
                prefs[Keys.PENDING_REG_PHONE]?.takeIf { it.isNotBlank() },
                prefs[Keys.PENDING_REG_PHOTO]?.takeIf { it.isNotBlank() }
            )
            prefs.remove(Keys.PENDING_REG_NAME)
            prefs.remove(Keys.PENDING_REG_PHONE)
            prefs.remove(Keys.PENDING_REG_PHOTO)
        }
        return result
    }

    private fun encodeUserProfile(profile: UserProfile): String = JSONObject().apply {
        put("id", profile.id)
        put("uid", profile.uid)
        put("displayName", profile.displayName)
        put("email", profile.email.orEmpty())
        put("phoneNumber", profile.phoneNumber.orEmpty())
        put("handle", profile.handle)
        put("about", profile.about)
        put("photoUrl", profile.photoUrl.orEmpty())
        put("photoBase64", profile.photoBase64.orEmpty())
        put("online", profile.online)
    }.toString()

    private fun decodeUserProfile(raw: String): UserProfile? = try {
        val json = JSONObject(raw)
        val uid = json.optString("uid").ifBlank { return null }
        UserProfile(
            id = json.optString("id").ifBlank { uid },
            uid = uid,
            displayName = json.optString("displayName").ifBlank { "مستخدم واتس غرام" },
            email = json.optString("email").takeIf { it.isNotBlank() },
            phoneNumber = json.optString("phoneNumber").takeIf { it.isNotBlank() },
            handle = json.optString("handle").ifBlank { "user_01" },
            about = json.optString("about").ifBlank { "مرحباً! أستخدم واتس غرام" },
            photoUrl = json.optString("photoUrl").takeIf { it.isNotBlank() },
            photoBase64 = json.optString("photoBase64").takeIf { it.isNotBlank() },
            online = json.optBoolean("online", true)
        )
    } catch (_: Exception) {
        null
    }

    private fun encodeStickers(list: List<CustomSticker>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("base64", s.base64)
                put("label", s.label)
            })
        }
        return arr.toString()
    }

    private fun decodeStickers(raw: String): List<CustomSticker> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                CustomSticker(
                    id = o.optString("id"),
                    base64 = o.optString("base64"),
                    label = o.optString("label")
                )
            }.filter { it.id.isNotBlank() && it.base64.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
