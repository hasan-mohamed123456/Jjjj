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
import com.example.data.model.MoodAura
import com.example.data.model.SmartDndMode
import com.example.data.model.ThemeMode
import com.example.data.model.TimeCapsuleEntry
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

private val Context.watsChatDataStore: DataStore<Preferences> by preferencesDataStore(name = "watschat_prefs")

private data class StoredAccountRecord(
    val profile: UserProfile,
    val salt: String,
    val passwordHash: String
)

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
        val REGISTERED_ACCOUNTS_JSON = stringPreferencesKey("registered_accounts_json")
        val CUSTOM_STICKERS_JSON = stringPreferencesKey("custom_stickers_json")
        val PENDING_REG_NAME = stringPreferencesKey("pending_reg_name")
        val PENDING_REG_PHONE = stringPreferencesKey("pending_reg_phone")
        val PENDING_REG_PHOTO = stringPreferencesKey("pending_reg_photo")
        val SMART_DND_MODE = stringPreferencesKey("smart_dnd_mode")
        val SMART_DND_AUTO_REPLY = stringPreferencesKey("smart_dnd_auto_reply")
        val VAULT_PASSCODE = stringPreferencesKey("vault_passcode")
        val MOOD_AURA = stringPreferencesKey("mood_aura")
        val MOOD_NOTE = stringPreferencesKey("mood_note")
        val TIME_CAPSULES_JSON = stringPreferencesKey("time_capsules_json")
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

    val registeredAccountProfiles: Flow<List<UserProfile>> = appContext.watsChatDataStore.data.map { prefs ->
        decodeAccountRecords(prefs[Keys.REGISTERED_ACCOUNTS_JSON].orEmpty()).map { it.profile }
    }

    val customStickers: Flow<List<CustomSticker>> = appContext.watsChatDataStore.data.map { prefs ->
        decodeStickers(prefs[Keys.CUSTOM_STICKERS_JSON].orEmpty())
    }

    val smartDndMode: Flow<SmartDndMode> = appContext.watsChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.SMART_DND_MODE] ?: SmartDndMode.OFF.name
        SmartDndMode.entries.firstOrNull { it.name == raw } ?: SmartDndMode.OFF
    }

    val smartDndAutoReply: Flow<String> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.SMART_DND_AUTO_REPLY] ?: "في وضع التركيز الذكي حالياً؛ سأرد عليك فور تفرغي ✨"
    }

    val vaultPasscode: Flow<String?> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.VAULT_PASSCODE]?.takeIf { it.length == 4 }
    }

    val moodAura: Flow<MoodAura> = appContext.watsChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.MOOD_AURA] ?: MoodAura.CLASSIC.name
        MoodAura.entries.firstOrNull { it.name == raw } ?: MoodAura.CLASSIC
    }

    val moodNote: Flow<String> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.MOOD_NOTE].orEmpty()
    }

    val timeCapsules: Flow<List<TimeCapsuleEntry>> = appContext.watsChatDataStore.data.map { prefs ->
        decodeTimeCapsules(prefs[Keys.TIME_CAPSULES_JSON].orEmpty())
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

    suspend fun setSmartDndConfig(mode: SmartDndMode, autoReply: String) {
        appContext.watsChatDataStore.edit {
            it[Keys.SMART_DND_MODE] = mode.name
            val cleanReply = autoReply.trim().take(160)
            if (cleanReply.isNotBlank()) {
                it[Keys.SMART_DND_AUTO_REPLY] = cleanReply
            } else {
                it.remove(Keys.SMART_DND_AUTO_REPLY)
            }
        }
    }

    suspend fun setVaultPasscode(pin: String?) {
        appContext.watsChatDataStore.edit {
            val clean = pin?.filter { ch -> ch.isDigit() }?.take(4)
            if (!clean.isNullOrBlank() && clean.length == 4) {
                it[Keys.VAULT_PASSCODE] = clean
            } else {
                it.remove(Keys.VAULT_PASSCODE)
            }
        }
    }

    suspend fun setMoodAuraConfig(aura: MoodAura, note: String) {
        appContext.watsChatDataStore.edit {
            it[Keys.MOOD_AURA] = aura.name
            val clean = note.trim().take(80)
            if (clean.isNotBlank()) it[Keys.MOOD_NOTE] = clean else it.remove(Keys.MOOD_NOTE)
        }
    }

    suspend fun addTimeCapsule(
        title: String,
        secretText: String,
        durationMillis: Long,
        sealedLabel: String
    ): TimeCapsuleEntry {
        val now = System.currentTimeMillis()
        val entry = TimeCapsuleEntry(
            id = "cap_${UUID.randomUUID().toString().take(8)}",
            title = title.trim().take(80),
            secretText = secretText.trim().take(600),
            createdAtMillis = now,
            unlockAtMillis = now + durationMillis.coerceAtLeast(10_000L),
            sealedLabel = sealedLabel
        )
        appContext.watsChatDataStore.edit { prefs ->
            val current = decodeTimeCapsules(prefs[Keys.TIME_CAPSULES_JSON].orEmpty())
            val updated = (listOf(entry) + current).take(30)
            prefs[Keys.TIME_CAPSULES_JSON] = encodeTimeCapsules(updated)
        }
        return entry
    }

    suspend fun deleteTimeCapsule(capsuleId: String) {
        appContext.watsChatDataStore.edit { prefs ->
            val current = decodeTimeCapsules(prefs[Keys.TIME_CAPSULES_JSON].orEmpty())
            prefs[Keys.TIME_CAPSULES_JSON] = encodeTimeCapsules(current.filterNot { it.id == capsuleId })
        }
    }

    suspend fun registerAccount(profile: UserProfile, password: String): Result<UserProfile> {
        val cleanPassword = password.trim()
        if (cleanPassword.length < 6) {
            return Result.failure(IllegalArgumentException("كلمة المرور يجب أن تكون 6 أحرف على الأقل"))
        }
        val cleanPhone = profile.phoneNumber?.trim().orEmpty()
        val cleanHandle = profile.handle.trim().lowercase().removePrefix("@")
        val prefsSnapshot = appContext.watsChatDataStore.data.first()
        val existing = decodeAccountRecords(prefsSnapshot[Keys.REGISTERED_ACCOUNTS_JSON].orEmpty())

        if (cleanPhone.isNotBlank() && existing.any { it.profile.phoneNumber == cleanPhone }) {
            return Result.failure(IllegalStateException("يوجد حساب مسجّل بهذا الرقم بالفعل. انتقل إلى تسجيل الدخول."))
        }
        if (cleanHandle.isNotBlank() && existing.any { it.profile.handle.equals(cleanHandle, ignoreCase = true) }) {
            return Result.failure(IllegalStateException("اسم المستخدم @$cleanHandle مستخدم بالفعل."))
        }

        val salt = generateSaltHex()
        val hash = hashPassword(salt, cleanPassword)
        val record = StoredAccountRecord(
            profile = profile.copy(handle = cleanHandle, online = true),
            salt = salt,
            passwordHash = hash
        )
        val updatedList = (listOf(record) + existing).take(10)
        appContext.watsChatDataStore.edit { prefs ->
            prefs[Keys.REGISTERED_ACCOUNTS_JSON] = encodeAccountRecords(updatedList)
            prefs[Keys.LOCAL_SESSION_JSON] = encodeUserProfile(record.profile)
        }
        return Result.success(record.profile)
    }

    suspend fun signInWithAccount(identifier: String, password: String): Result<UserProfile> {
        val cleanId = identifier.trim()
        val cleanPassword = password.trim()
        if (cleanId.isEmpty() || cleanPassword.isEmpty()) {
            return Result.failure(IllegalArgumentException("أدخل رقم الهاتف أو المعرّف وكلمة المرور"))
        }
        val normalizedDigits = cleanId.filter { it.isDigit() }
        val normalizedHandle = cleanId.lowercase().removePrefix("@")

        val prefsSnapshot = appContext.watsChatDataStore.data.first()
        val accounts = decodeAccountRecords(prefsSnapshot[Keys.REGISTERED_ACCOUNTS_JSON].orEmpty())

        val matched = accounts.firstOrNull { rec ->
            val phone = rec.profile.phoneNumber.orEmpty()
            val phoneDigits = phone.filter { it.isDigit() }
            phone.equals(cleanId, ignoreCase = true) ||
                (normalizedDigits.length >= 7 && phoneDigits.endsWith(normalizedDigits.takeLast(9))) ||
                rec.profile.handle.equals(normalizedHandle, ignoreCase = true)
        } ?: return Result.failure(IllegalStateException("لا يوجد حساب مسجّل بهذه البيانات. يمكنك إنشاء حساب جديد."))

        val computed = hashPassword(matched.salt, cleanPassword)
        if (!constantTimeEquals(computed, matched.passwordHash)) {
            return Result.failure(IllegalStateException("كلمة المرور غير صحيحة"))
        }

        val activeProfile = matched.profile.copy(online = true)
        appContext.watsChatDataStore.edit { prefs ->
            prefs[Keys.LOCAL_SESSION_JSON] = encodeUserProfile(activeProfile)
        }
        return Result.success(activeProfile)
    }

    suspend fun saveLocalSession(profile: UserProfile) {
        appContext.watsChatDataStore.edit { prefs ->
            prefs[Keys.LOCAL_SESSION_JSON] = encodeUserProfile(profile)
            val existing = decodeAccountRecords(prefs[Keys.REGISTERED_ACCOUNTS_JSON].orEmpty())
            val idx = existing.indexOfFirst { it.profile.uid == profile.uid }
            if (idx >= 0) {
                val updated = existing.toMutableList().apply {
                    set(idx, existing[idx].copy(profile = profile))
                }
                prefs[Keys.REGISTERED_ACCOUNTS_JSON] = encodeAccountRecords(updated)
            }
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

    private fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(salt: String, password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    private fun encodeAccountRecords(records: List<StoredAccountRecord>): String {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(JSONObject().apply {
                put("profile", JSONObject(encodeUserProfile(rec.profile)))
                put("salt", rec.salt)
                put("passwordHash", rec.passwordHash)
            })
        }
        return arr.toString()
    }

    private fun decodeAccountRecords(raw: String): List<StoredAccountRecord> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                val profileJson = obj.optJSONObject("profile")?.toString().orEmpty()
                val profile = decodeUserProfile(profileJson) ?: return@List null
                val salt = obj.optString("salt")
                val hash = obj.optString("passwordHash")
                if (salt.isBlank() || hash.isBlank()) return@List null
                StoredAccountRecord(profile, salt, hash)
            }.filterNotNull()
        } catch (_: Exception) {
            emptyList()
        }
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
            displayName = json.optString("displayName").ifBlank { "مستخدم مدار" },
            email = json.optString("email").takeIf { it.isNotBlank() },
            phoneNumber = json.optString("phoneNumber").takeIf { it.isNotBlank() },
            handle = json.optString("handle").ifBlank { "user_01" },
            about = json.optString("about").ifBlank { "مرحباً! أستخدم مدار" },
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

    private fun encodeTimeCapsules(list: List<TimeCapsuleEntry>): String {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("title", c.title)
                put("secretText", c.secretText)
                put("createdAtMillis", c.createdAtMillis)
                put("unlockAtMillis", c.unlockAtMillis)
                put("sealedLabel", c.sealedLabel)
            })
        }
        return arr.toString()
    }

    private fun decodeTimeCapsules(raw: String): List<TimeCapsuleEntry> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TimeCapsuleEntry(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    secretText = o.optString("secretText"),
                    createdAtMillis = o.optLong("createdAtMillis"),
                    unlockAtMillis = o.optLong("unlockAtMillis"),
                    sealedLabel = o.optString("sealedLabel")
                )
            }.filter { it.id.isNotBlank() && it.title.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

object SmartMessageCrypto {
    fun generateSaltHex(): String {
        val bytes = ByteArray(12)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashSecretKey(salt: String, rawKey: String): String {
        val normalized = rawKey.trim().lowercase()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$normalized".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifySecretKey(salt: String, rawKey: String, expectedHash: String): Boolean {
        val actual = hashSecretKey(salt, rawKey)
        if (actual.length != expectedHash.length) return false
        var diff = 0
        for (i in actual.indices) {
            diff = diff or (actual[i].code xor expectedHash[i].code)
        }
        return diff == 0
    }
}
