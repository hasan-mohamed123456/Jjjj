package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ChatFolderConfig
import com.example.data.model.ChatManagementMeta
import com.example.data.model.ChatWallpaperPreset
import com.example.data.model.ConnectedSession
import com.example.data.model.CustomSticker
import com.example.data.model.DeletedPostBackup
import com.example.data.model.FriendNote
import com.example.data.model.FriendRequest
import com.example.data.model.MarketplaceItem
import com.example.data.model.MessageExtendedMeta
import com.example.data.model.MoodAura
import com.example.data.model.PostExtendedMeta
import com.example.data.model.PrivacySettings
import com.example.data.model.SavedCollection
import com.example.data.model.ScheduledEvent
import com.example.data.model.SmartDndMode
import com.example.data.model.SocialPage
import com.example.data.model.StoryExtendedMeta
import com.example.data.model.StoryHighlight
import com.example.data.model.ThemeMode
import com.example.data.model.TimeCapsuleEntry
import com.example.data.model.UserProfile
import com.example.data.model.UserProfileExtras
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
        // Unified 4-Platform extended keys
        val CHAT_DRAFTS_JSON = stringPreferencesKey("chat_drafts_json")
        val LOCKED_CHAT_IDS_JSON = stringPreferencesKey("locked_chat_ids_json")
        val LOCKED_CHATS_SECRET_CODE = stringPreferencesKey("locked_chats_secret_code")
        val CLOSE_FRIENDS_JSON = stringPreferencesKey("close_friends_json")
        val RESTRICTED_UIDS_JSON = stringPreferencesKey("restricted_uids_json")
        val MUTED_UIDS_JSON = stringPreferencesKey("muted_uids_json")
        val OFFENSIVE_KEYWORDS_JSON = stringPreferencesKey("offensive_keywords_json")
        val PRIVACY_SETTINGS_JSON = stringPreferencesKey("privacy_settings_json")
        val CONNECTED_SESSIONS_JSON = stringPreferencesKey("connected_sessions_json")
        val SCHEDULED_EVENTS_JSON = stringPreferencesKey("scheduled_events_json")
        val SOCIAL_PAGES_JSON = stringPreferencesKey("social_pages_json")
        val MARKETPLACE_ITEMS_JSON = stringPreferencesKey("marketplace_items_json")
        val FRIEND_NOTES_JSON = stringPreferencesKey("friend_notes_json")
        val SAVED_COLLECTIONS_JSON = stringPreferencesKey("saved_collections_json")
        val STORY_HIGHLIGHTS_JSON = stringPreferencesKey("story_highlights_json")
        val RECENTLY_DELETED_POSTS_JSON = stringPreferencesKey("recently_deleted_posts_json")
        val FRIEND_REQUESTS_JSON = stringPreferencesKey("friend_requests_json")
        val CHAT_FOLDERS_JSON = stringPreferencesKey("chat_folders_json")
        val CHAT_META_MAP_JSON = stringPreferencesKey("chat_meta_map_json")
        val MESSAGE_META_MAP_JSON = stringPreferencesKey("message_meta_map_json")
        val POST_META_MAP_JSON = stringPreferencesKey("post_meta_map_json")
        val STORY_META_MAP_JSON = stringPreferencesKey("story_meta_map_json")
        val USER_PROFILE_EXTRAS_JSON = stringPreferencesKey("user_profile_extras_json")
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

    val chatDrafts: Flow<Map<String, String>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeStringMap(prefs[Keys.CHAT_DRAFTS_JSON].orEmpty())
    }

    val lockedChatIds: Flow<List<String>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeStringList(prefs[Keys.LOCKED_CHAT_IDS_JSON].orEmpty())
    }

    val lockedChatsSecretCode: Flow<String?> = appContext.watsChatDataStore.data.map { prefs ->
        prefs[Keys.LOCKED_CHATS_SECRET_CODE]?.takeIf { it.isNotBlank() }
    }

    val closeFriendsUids: Flow<List<String>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeStringList(prefs[Keys.CLOSE_FRIENDS_JSON].orEmpty())
    }

    val restrictedUids: Flow<List<String>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeStringList(prefs[Keys.RESTRICTED_UIDS_JSON].orEmpty())
    }

    val mutedUids: Flow<List<String>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeStringList(prefs[Keys.MUTED_UIDS_JSON].orEmpty())
    }

    val offensiveKeywords: Flow<List<String>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeStringList(prefs[Keys.OFFENSIVE_KEYWORDS_JSON].orEmpty())
    }

    val privacySettings: Flow<PrivacySettings> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodePrivacySettings(prefs[Keys.PRIVACY_SETTINGS_JSON].orEmpty())
    }

    val connectedSessions: Flow<List<ConnectedSession>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeSessions(prefs[Keys.CONNECTED_SESSIONS_JSON].orEmpty())
    }

    val scheduledEvents: Flow<List<ScheduledEvent>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeEvents(prefs[Keys.SCHEDULED_EVENTS_JSON].orEmpty())
    }

    val socialPages: Flow<List<SocialPage>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodePages(prefs[Keys.SOCIAL_PAGES_JSON].orEmpty())
    }

    val marketplaceItems: Flow<List<MarketplaceItem>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeMarketplace(prefs[Keys.MARKETPLACE_ITEMS_JSON].orEmpty())
    }

    val friendNotes: Flow<List<FriendNote>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeNotes(prefs[Keys.FRIEND_NOTES_JSON].orEmpty())
    }

    val savedCollections: Flow<List<SavedCollection>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeCollections(prefs[Keys.SAVED_COLLECTIONS_JSON].orEmpty())
    }

    val storyHighlights: Flow<List<StoryHighlight>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeHighlights(prefs[Keys.STORY_HIGHLIGHTS_JSON].orEmpty())
    }

    val recentlyDeletedPosts: Flow<List<DeletedPostBackup>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeDeletedPosts(prefs[Keys.RECENTLY_DELETED_POSTS_JSON].orEmpty())
    }

    val friendRequests: Flow<List<FriendRequest>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeFriendRequests(prefs[Keys.FRIEND_REQUESTS_JSON].orEmpty())
    }

    val chatFolders: Flow<List<ChatFolderConfig>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeFolders(prefs[Keys.CHAT_FOLDERS_JSON].orEmpty())
    }

    val chatManagementMap: Flow<Map<String, ChatManagementMeta>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeChatMetaMap(prefs[Keys.CHAT_META_MAP_JSON].orEmpty())
    }

    val messageExtendedMap: Flow<Map<String, MessageExtendedMeta>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeMessageMetaMap(prefs[Keys.MESSAGE_META_MAP_JSON].orEmpty())
    }

    val postExtendedMap: Flow<Map<String, PostExtendedMeta>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodePostMetaMap(prefs[Keys.POST_META_MAP_JSON].orEmpty())
    }

    val storyExtendedMap: Flow<Map<String, StoryExtendedMeta>> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeStoryMetaMap(prefs[Keys.STORY_META_MAP_JSON].orEmpty())
    }

    val userProfileExtras: Flow<UserProfileExtras> = appContext.watsChatDataStore.data.map { prefs ->
        PreferencesCodecs.decodeUserProfileExtras(prefs[Keys.USER_PROFILE_EXTRAS_JSON].orEmpty())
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

    suspend fun setChatDraft(chatId: String, draftText: String) {
        if (chatId.isBlank()) return
        appContext.watsChatDataStore.edit { prefs ->
            val map = PreferencesCodecs.decodeStringMap(prefs[Keys.CHAT_DRAFTS_JSON].orEmpty()).toMutableMap()
            val clean = draftText.take(2000)
            if (clean.isBlank()) map.remove(chatId) else map[chatId] = clean
            prefs[Keys.CHAT_DRAFTS_JSON] = PreferencesCodecs.encodeStringMap(map)
        }
    }

    suspend fun toggleLockedChat(chatId: String, lock: Boolean) {
        appContext.watsChatDataStore.edit { prefs ->
            val list = PreferencesCodecs.decodeStringList(prefs[Keys.LOCKED_CHAT_IDS_JSON].orEmpty())
            val next = if (lock) (list + chatId).distinct() else list.filterNot { it == chatId }
            prefs[Keys.LOCKED_CHAT_IDS_JSON] = PreferencesCodecs.encodeStringList(next)
        }
    }

    suspend fun setLockedChatsSecretCode(code: String?) {
        appContext.watsChatDataStore.edit { prefs ->
            val clean = code?.trim()?.take(20)
            if (clean.isNullOrBlank()) prefs.remove(Keys.LOCKED_CHATS_SECRET_CODE)
            else prefs[Keys.LOCKED_CHATS_SECRET_CODE] = clean
        }
    }

    suspend fun toggleCloseFriend(uid: String) {
        toggleUidInKey(Keys.CLOSE_FRIENDS_JSON, uid)
    }

    suspend fun toggleRestrictedUser(uid: String) {
        toggleUidInKey(Keys.RESTRICTED_UIDS_JSON, uid)
    }

    suspend fun toggleMutedUser(uid: String) {
        toggleUidInKey(Keys.MUTED_UIDS_JSON, uid)
    }

    private suspend fun toggleUidInKey(key: Preferences.Key<String>, uid: String) {
        if (uid.isBlank()) return
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeStringList(prefs[key].orEmpty())
            val next = if (uid in cur) cur.filterNot { it == uid } else (cur + uid).distinct()
            prefs[key] = PreferencesCodecs.encodeStringList(next)
        }
    }

    suspend fun updateOffensiveKeywords(keywords: List<String>) {
        appContext.watsChatDataStore.edit { prefs ->
            val clean = keywords.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(40)
            prefs[Keys.OFFENSIVE_KEYWORDS_JSON] = PreferencesCodecs.encodeStringList(clean)
        }
    }

    suspend fun updatePrivacySettings(transform: (PrivacySettings) -> PrivacySettings) {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodePrivacySettings(prefs[Keys.PRIVACY_SETTINGS_JSON].orEmpty())
            prefs[Keys.PRIVACY_SETTINGS_JSON] = PreferencesCodecs.encodePrivacySettings(transform(cur))
        }
    }

    suspend fun addConnectedSession(deviceName: String, platform: String, locationLabel: String) {
        val entry = ConnectedSession(
            id = "sess_${UUID.randomUUID().toString().take(8)}",
            deviceName = deviceName.trim().take(60),
            platform = platform.trim().take(60),
            locationLabel = locationLabel.trim().take(60),
            lastActiveMillis = System.currentTimeMillis(),
            isCurrent = false
        )
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeSessions(prefs[Keys.CONNECTED_SESSIONS_JSON].orEmpty())
            prefs[Keys.CONNECTED_SESSIONS_JSON] = PreferencesCodecs.encodeSessions((listOf(entry) + cur).take(12))
        }
    }

    suspend fun terminateSession(sessionId: String) {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeSessions(prefs[Keys.CONNECTED_SESSIONS_JSON].orEmpty())
            prefs[Keys.CONNECTED_SESSIONS_JSON] = PreferencesCodecs.encodeSessions(
                cur.filter { it.isCurrent || it.id != sessionId }
            )
        }
    }

    suspend fun terminateAllOtherSessions() {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeSessions(prefs[Keys.CONNECTED_SESSIONS_JSON].orEmpty())
            prefs[Keys.CONNECTED_SESSIONS_JSON] = PreferencesCodecs.encodeSessions(cur.filter { it.isCurrent })
        }
    }

    suspend fun addScheduledEvent(
        scopeId: String,
        title: String,
        description: String,
        location: String,
        eventAtMillis: Long,
        creatorUid: String,
        eventType: String = "group_event"
    ): ScheduledEvent {
        val event = ScheduledEvent(
            id = "evt_${UUID.randomUUID().toString().take(8)}",
            scopeId = scopeId,
            title = title.trim().take(80),
            description = description.trim().take(240),
            location = location.trim().take(120),
            eventAtMillis = eventAtMillis,
            rsvpGoingUids = listOf(creatorUid).filter { it.isNotBlank() },
            eventType = eventType
        )
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeEvents(prefs[Keys.SCHEDULED_EVENTS_JSON].orEmpty())
            prefs[Keys.SCHEDULED_EVENTS_JSON] = PreferencesCodecs.encodeEvents((listOf(event) + cur).take(40))
        }
        return event
    }

    suspend fun toggleEventRsvp(eventId: String, uid: String) {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeEvents(prefs[Keys.SCHEDULED_EVENTS_JSON].orEmpty())
            val next = cur.map { evt ->
                if (evt.id != eventId) evt
                else {
                    val rsvp = if (uid in evt.rsvpGoingUids) evt.rsvpGoingUids.filterNot { it == uid } else (evt.rsvpGoingUids + uid).distinct()
                    evt.copy(rsvpGoingUids = rsvp)
                }
            }
            prefs[Keys.SCHEDULED_EVENTS_JSON] = PreferencesCodecs.encodeEvents(next)
        }
    }

    suspend fun addSocialPage(page: SocialPage) {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodePages(prefs[Keys.SOCIAL_PAGES_JSON].orEmpty())
            prefs[Keys.SOCIAL_PAGES_JSON] = PreferencesCodecs.encodePages((listOf(page) + cur).take(30))
        }
    }

    suspend fun updateSocialPage(pageId: String, transform: (SocialPage) -> SocialPage) {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodePages(prefs[Keys.SOCIAL_PAGES_JSON].orEmpty())
            prefs[Keys.SOCIAL_PAGES_JSON] = PreferencesCodecs.encodePages(
                cur.map { if (it.id == pageId) transform(it) else it }
            )
        }
    }

    suspend fun addMarketplaceItem(item: MarketplaceItem) {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeMarketplace(prefs[Keys.MARKETPLACE_ITEMS_JSON].orEmpty())
            prefs[Keys.MARKETPLACE_ITEMS_JSON] = PreferencesCodecs.encodeMarketplace((listOf(item) + cur).take(60))
        }
    }

    suspend fun publishFriendNote(authorUid: String, authorName: String, text: String, musicTitle: String? = null) {
        val note = FriendNote(
            id = "note_${UUID.randomUUID().toString().take(8)}",
            authorUid = authorUid,
            authorName = authorName.trim().take(60),
            text = text.trim().take(120),
            musicTitle = musicTitle?.trim()?.take(60)?.takeIf { it.isNotBlank() },
            createdAtMillis = System.currentTimeMillis()
        )
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeNotes(prefs[Keys.FRIEND_NOTES_JSON].orEmpty())
                .filterNot { it.authorUid == authorUid }
            prefs[Keys.FRIEND_NOTES_JSON] = PreferencesCodecs.encodeNotes((listOf(note) + cur).take(30))
        }
    }

    suspend fun savePostToCollection(collectionName: String, postId: String) {
        val clean = collectionName.trim().take(50).ifEmpty { "عام" }
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeCollections(prefs[Keys.SAVED_COLLECTIONS_JSON].orEmpty()).toMutableList()
            val idx = cur.indexOfFirst { it.name.equals(clean, ignoreCase = true) }
            if (idx >= 0) {
                val existing = cur[idx]
                val nextIds = (existing.postIds + postId).distinct()
                cur[idx] = existing.copy(postIds = nextIds)
            } else {
                cur.add(0, SavedCollection(id = "col_${UUID.randomUUID().toString().take(8)}", name = clean, postIds = listOf(postId)))
            }
            prefs[Keys.SAVED_COLLECTIONS_JSON] = PreferencesCodecs.encodeCollections(cur.take(20))
        }
    }

    suspend fun addStoryToHighlight(title: String, emoji: String, storyId: String) {
        val clean = title.trim().take(40).ifEmpty { "لحظات مميزة" }
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeHighlights(prefs[Keys.STORY_HIGHLIGHTS_JSON].orEmpty()).toMutableList()
            val idx = cur.indexOfFirst { it.title.equals(clean, ignoreCase = true) }
            if (idx >= 0) {
                val existing = cur[idx]
                cur[idx] = existing.copy(storyIds = (existing.storyIds + storyId).distinct())
            } else {
                cur.add(0, StoryHighlight(id = "hl_${UUID.randomUUID().toString().take(8)}", title = clean, coverEmoji = emoji.ifBlank { "✨" }, storyIds = listOf(storyId)))
            }
            prefs[Keys.STORY_HIGHLIGHTS_JSON] = PreferencesCodecs.encodeHighlights(cur.take(20))
        }
    }

    suspend fun addDeletedPostBackup(backup: DeletedPostBackup) {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeDeletedPosts(prefs[Keys.RECENTLY_DELETED_POSTS_JSON].orEmpty())
            prefs[Keys.RECENTLY_DELETED_POSTS_JSON] = PreferencesCodecs.encodeDeletedPosts((listOf(backup) + cur).take(25))
        }
    }

    suspend fun removeDeletedPostBackup(backupId: String) {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeDeletedPosts(prefs[Keys.RECENTLY_DELETED_POSTS_JSON].orEmpty())
            prefs[Keys.RECENTLY_DELETED_POSTS_JSON] = PreferencesCodecs.encodeDeletedPosts(cur.filterNot { it.id == backupId })
        }
    }

    suspend fun upsertFriendRequests(list: List<FriendRequest>) {
        appContext.watsChatDataStore.edit { prefs ->
            prefs[Keys.FRIEND_REQUESTS_JSON] = PreferencesCodecs.encodeFriendRequests(list.take(30))
        }
    }

    suspend fun respondFriendRequest(requestId: String, accept: Boolean) {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeFriendRequests(prefs[Keys.FRIEND_REQUESTS_JSON].orEmpty())
            val next = if (accept) {
                cur.map { if (it.id == requestId) it.copy(status = "accepted") else it }
            } else {
                cur.filterNot { it.id == requestId }
            }
            prefs[Keys.FRIEND_REQUESTS_JSON] = PreferencesCodecs.encodeFriendRequests(next)
        }
    }

    suspend fun addCustomChatFolder(title: String, filterType: String) {
        val clean = title.trim().take(30)
        if (clean.isEmpty()) return
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeFolders(prefs[Keys.CHAT_FOLDERS_JSON].orEmpty())
            val entry = ChatFolderConfig("fld_${UUID.randomUUID().toString().take(6)}", clean, filterType)
            prefs[Keys.CHAT_FOLDERS_JSON] = PreferencesCodecs.encodeFolders((cur + entry).take(10))
        }
    }

    suspend fun updateChatManagementMeta(chatId: String, transform: (ChatManagementMeta) -> ChatManagementMeta) {
        appContext.watsChatDataStore.edit { prefs ->
            val map = PreferencesCodecs.decodeChatMetaMap(prefs[Keys.CHAT_META_MAP_JSON].orEmpty()).toMutableMap()
            val current = map[chatId] ?: ChatManagementMeta(chatId = chatId)
            map[chatId] = transform(current)
            prefs[Keys.CHAT_META_MAP_JSON] = PreferencesCodecs.encodeChatMetaMap(map)
        }
    }

    suspend fun setMessageExtendedMeta(messageId: String, meta: MessageExtendedMeta) {
        appContext.watsChatDataStore.edit { prefs ->
            val map = PreferencesCodecs.decodeMessageMetaMap(prefs[Keys.MESSAGE_META_MAP_JSON].orEmpty()).toMutableMap()
            map[messageId] = meta.copy(messageId = messageId)
            prefs[Keys.MESSAGE_META_MAP_JSON] = PreferencesCodecs.encodeMessageMetaMap(map)
        }
    }

    suspend fun updatePostExtendedMeta(postId: String, transform: (PostExtendedMeta) -> PostExtendedMeta) {
        appContext.watsChatDataStore.edit { prefs ->
            val map = PreferencesCodecs.decodePostMetaMap(prefs[Keys.POST_META_MAP_JSON].orEmpty()).toMutableMap()
            val current = map[postId] ?: PostExtendedMeta(postId = postId)
            map[postId] = transform(current)
            prefs[Keys.POST_META_MAP_JSON] = PreferencesCodecs.encodePostMetaMap(map)
        }
    }

    suspend fun updateStoryExtendedMeta(storyId: String, transform: (StoryExtendedMeta) -> StoryExtendedMeta) {
        appContext.watsChatDataStore.edit { prefs ->
            val map = PreferencesCodecs.decodeStoryMetaMap(prefs[Keys.STORY_META_MAP_JSON].orEmpty()).toMutableMap()
            val current = map[storyId] ?: StoryExtendedMeta(storyId = storyId)
            map[storyId] = transform(current)
            prefs[Keys.STORY_META_MAP_JSON] = PreferencesCodecs.encodeStoryMetaMap(map)
        }
    }

    suspend fun updateUserProfileExtras(transform: (UserProfileExtras) -> UserProfileExtras) {
        appContext.watsChatDataStore.edit { prefs ->
            val cur = PreferencesCodecs.decodeUserProfileExtras(prefs[Keys.USER_PROFILE_EXTRAS_JSON].orEmpty())
            prefs[Keys.USER_PROFILE_EXTRAS_JSON] = PreferencesCodecs.encodeUserProfileExtras(transform(cur))
        }
    }

    suspend fun switchRegisteredAccount(targetUid: String): UserProfile? {
        val snap = appContext.watsChatDataStore.data.first()
        val accounts = decodeAccountRecords(snap[Keys.REGISTERED_ACCOUNTS_JSON].orEmpty())
        val match = accounts.firstOrNull { it.profile.uid == targetUid }?.profile ?: return null
        val active = match.copy(online = true)
        appContext.watsChatDataStore.edit { prefs ->
            prefs[Keys.LOCAL_SESSION_JSON] = encodeUserProfile(active)
        }
        return active
    }

    suspend fun exportBackupJson(): String {
        val snap = appContext.watsChatDataStore.data.first()
        return JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("themeMode", snap[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            put("chatWallpaper", snap[Keys.CHAT_WALLPAPER] ?: ChatWallpaperPreset.CLASSIC.name)
            put("privacySettings", snap[Keys.PRIVACY_SETTINGS_JSON].orEmpty())
            put("userProfileExtras", snap[Keys.USER_PROFILE_EXTRAS_JSON].orEmpty())
            put("timeCapsules", snap[Keys.TIME_CAPSULES_JSON].orEmpty())
            put("savedCollections", snap[Keys.SAVED_COLLECTIONS_JSON].orEmpty())
            put("storyHighlights", snap[Keys.STORY_HIGHLIGHTS_JSON].orEmpty())
            put("chatDrafts", snap[Keys.CHAT_DRAFTS_JSON].orEmpty())
            put("offensiveKeywords", snap[Keys.OFFENSIVE_KEYWORDS_JSON].orEmpty())
            put("socialPages", snap[Keys.SOCIAL_PAGES_JSON].orEmpty())
        }.toString()
    }

    suspend fun importBackupJson(rawJson: String): Result<Unit> {
        return try {
            val obj = JSONObject(rawJson)
            appContext.watsChatDataStore.edit { prefs ->
                obj.optString("themeMode").takeIf { it.isNotBlank() }?.let { prefs[Keys.THEME_MODE] = it }
                obj.optString("chatWallpaper").takeIf { it.isNotBlank() }?.let { prefs[Keys.CHAT_WALLPAPER] = it }
                obj.optString("privacySettings").takeIf { it.isNotBlank() }?.let { prefs[Keys.PRIVACY_SETTINGS_JSON] = it }
                obj.optString("userProfileExtras").takeIf { it.isNotBlank() }?.let { prefs[Keys.USER_PROFILE_EXTRAS_JSON] = it }
                obj.optString("timeCapsules").takeIf { it.isNotBlank() }?.let { prefs[Keys.TIME_CAPSULES_JSON] = it }
                obj.optString("savedCollections").takeIf { it.isNotBlank() }?.let { prefs[Keys.SAVED_COLLECTIONS_JSON] = it }
                obj.optString("storyHighlights").takeIf { it.isNotBlank() }?.let { prefs[Keys.STORY_HIGHLIGHTS_JSON] = it }
                obj.optString("chatDrafts").takeIf { it.isNotBlank() }?.let { prefs[Keys.CHAT_DRAFTS_JSON] = it }
                obj.optString("offensiveKeywords").takeIf { it.isNotBlank() }?.let { prefs[Keys.OFFENSIVE_KEYWORDS_JSON] = it }
                obj.optString("socialPages").takeIf { it.isNotBlank() }?.let { prefs[Keys.SOCIAL_PAGES_JSON] = it }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("صيغة ملف النسخ الاحتياطي غير صالحة"))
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
