package com.example.data.preferences

import com.example.data.model.ChatFolderConfig
import com.example.data.model.ChatManagementMeta
import com.example.data.model.ConnectedSession
import com.example.data.model.DeletedPostBackup
import com.example.data.model.FriendNote
import com.example.data.model.FriendRequest
import com.example.data.model.MarketplaceItem
import com.example.data.model.MessageExtendedMeta
import com.example.data.model.PostExtendedMeta
import com.example.data.model.PrivacySettings
import com.example.data.model.SavedCollection
import com.example.data.model.ScheduledEvent
import com.example.data.model.SocialPage
import com.example.data.model.StoryExtendedMeta
import com.example.data.model.StoryHighlight
import com.example.data.model.UserProfileExtras
import org.json.JSONArray
import org.json.JSONObject

internal object PreferencesCodecs {

    fun encodeStringMap(map: Map<String, String>): String = JSONObject().apply {
        map.forEach { (k, v) -> put(k, v) }
    }.toString()

    fun decodeStringMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k -> put(k, obj.optString(k)) }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encodeStringList(list: List<String>): String = JSONArray(list).toString()

    fun decodeStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodePrivacySettings(p: PrivacySettings): String = JSONObject().apply {
        put("hidePhoneNumber", p.hidePhoneNumber)
        put("lastSeenAudience", p.lastSeenAudience)
        put("profilePhotoAudience", p.profilePhotoAudience)
        put("callsAudience", p.callsAudience)
        put("groupsInviteAudience", p.groupsInviteAudience)
        put("hideActivityStatus", p.hideActivityStatus)
        put("twoFactorEnabled", p.twoFactorEnabled)
        put("twoFactorHint", p.twoFactorHint)
        put("passkeysEnabled", p.passkeysEnabled)
        put("biometricLockEnabled", p.biometricLockEnabled)
        put("muteUnknownCallers", p.muteUnknownCallers)
        put("protectIpInCalls", p.protectIpInCalls)
        put("scamAlertsEnabled", p.scamAlertsEnabled)
        put("sensitiveContentFilter", p.sensitiveContentFilter)
        put("autoDeleteAccountMonths", p.autoDeleteAccountMonths)
        put("commentControlMode", p.commentControlMode)
        put("messageRequestControl", p.messageRequestControl)
        put("reviewTagsBeforeShow", p.reviewTagsBeforeShow)
        put("profileVisibility", p.profileVisibility)
    }.toString()

    fun decodePrivacySettings(raw: String): PrivacySettings {
        if (raw.isBlank()) return PrivacySettings()
        return try {
            val o = JSONObject(raw)
            PrivacySettings(
                hidePhoneNumber = o.optBoolean("hidePhoneNumber", false),
                lastSeenAudience = o.optString("lastSeenAudience", "الكل"),
                profilePhotoAudience = o.optString("profilePhotoAudience", "الكل"),
                callsAudience = o.optString("callsAudience", "الكل"),
                groupsInviteAudience = o.optString("groupsInviteAudience", "الكل"),
                hideActivityStatus = o.optBoolean("hideActivityStatus", false),
                twoFactorEnabled = o.optBoolean("twoFactorEnabled", false),
                twoFactorHint = o.optString("twoFactorHint", ""),
                passkeysEnabled = o.optBoolean("passkeysEnabled", false),
                biometricLockEnabled = o.optBoolean("biometricLockEnabled", false),
                muteUnknownCallers = o.optBoolean("muteUnknownCallers", false),
                protectIpInCalls = o.optBoolean("protectIpInCalls", false),
                scamAlertsEnabled = o.optBoolean("scamAlertsEnabled", true),
                sensitiveContentFilter = o.optBoolean("sensitiveContentFilter", true),
                autoDeleteAccountMonths = o.optInt("autoDeleteAccountMonths", 12),
                commentControlMode = o.optString("commentControlMode", "الكل"),
                messageRequestControl = o.optString("messageRequestControl", "طلبات المراسلة"),
                reviewTagsBeforeShow = o.optBoolean("reviewTagsBeforeShow", false),
                profileVisibility = o.optString("profileVisibility", "عام")
            )
        } catch (_: Exception) {
            PrivacySettings()
        }
    }

    fun encodeSessions(list: List<ConnectedSession>): String = JSONArray().apply {
        list.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("deviceName", s.deviceName)
                put("platform", s.platform)
                put("locationLabel", s.locationLabel)
                put("lastActiveMillis", s.lastActiveMillis)
                put("isCurrent", s.isCurrent)
            })
        }
    }.toString()

    fun decodeSessions(raw: String): List<ConnectedSession> {
        if (raw.isBlank()) return defaultSessions()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ConnectedSession(
                    id = o.optString("id"),
                    deviceName = o.optString("deviceName"),
                    platform = o.optString("platform"),
                    locationLabel = o.optString("locationLabel"),
                    lastActiveMillis = o.optLong("lastActiveMillis"),
                    isCurrent = o.optBoolean("isCurrent", false)
                )
            }.filter { it.id.isNotBlank() }.ifEmpty { defaultSessions() }
        } catch (_: Exception) {
            defaultSessions()
        }
    }

    private fun defaultSessions(): List<ConnectedSession> {
        val now = System.currentTimeMillis()
        return listOf(
            ConnectedSession(
                id = "sess_current",
                deviceName = "هاتف مدار الحالي (Android)",
                platform = "Android 15 • تطبيق مدار",
                locationLabel = "الجلسة النشطة الآن",
                lastActiveMillis = now,
                isCurrent = true
            ),
            ConnectedSession(
                id = "sess_web",
                deviceName = "متصفح سطح المكتب (Madar Web)",
                platform = "Chrome • سطح المكتب",
                locationLabel = "متزامن سحابياً",
                lastActiveMillis = now - 3600_000L,
                isCurrent = false
            )
        )
    }

    fun encodeEvents(list: List<ScheduledEvent>): String = JSONArray().apply {
        list.forEach { e ->
            put(JSONObject().apply {
                put("id", e.id)
                put("scopeId", e.scopeId)
                put("title", e.title)
                put("description", e.description)
                put("location", e.location)
                put("eventAtMillis", e.eventAtMillis)
                put("rsvpGoingUids", JSONArray(e.rsvpGoingUids))
                put("eventType", e.eventType)
            })
        }
    }.toString()

    fun decodeEvents(raw: String): List<ScheduledEvent> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ScheduledEvent(
                    id = o.optString("id"),
                    scopeId = o.optString("scopeId"),
                    title = o.optString("title"),
                    description = o.optString("description"),
                    location = o.optString("location"),
                    eventAtMillis = o.optLong("eventAtMillis"),
                    rsvpGoingUids = jsonArrToList(o.optJSONArray("rsvpGoingUids")),
                    eventType = o.optString("eventType", "group_event")
                )
            }.filter { it.id.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodePages(list: List<SocialPage>): String = JSONArray().apply {
        list.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("category", p.category)
                put("description", p.description)
                put("adminRoles", JSONObject(p.adminRoles))
                put("followerCount", p.followerCount)
                put("ratingAvg", p.ratingAvg.toDouble())
                put("reviews", JSONArray(p.reviews))
                put("scheduledPosts", JSONArray(p.scheduledPosts))
                put("createdBy", p.createdBy)
            })
        }
    }.toString()

    fun decodePages(raw: String): List<SocialPage> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val rolesObj = o.optJSONObject("adminRoles")
                val roles = buildMap { rolesObj?.keys()?.forEach { k -> put(k, rolesObj.optString(k)) } }
                SocialPage(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    category = o.optString("category"),
                    description = o.optString("description"),
                    adminRoles = roles,
                    followerCount = o.optInt("followerCount", 1),
                    ratingAvg = o.optDouble("ratingAvg", 4.8).toFloat(),
                    reviews = jsonArrToList(o.optJSONArray("reviews")),
                    scheduledPosts = jsonArrToList(o.optJSONArray("scheduledPosts")),
                    createdBy = o.optString("createdBy")
                )
            }.filter { it.id.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeMarketplace(list: List<MarketplaceItem>): String = JSONArray().apply {
        list.forEach { m ->
            put(JSONObject().apply {
                put("id", m.id)
                put("title", m.title)
                put("priceLabel", m.priceLabel)
                put("category", m.category)
                put("location", m.location)
                put("description", m.description)
                put("sellerUid", m.sellerUid)
                put("sellerName", m.sellerName)
                put("sellerHandle", m.sellerHandle)
                put("imageBase64", m.imageBase64.orEmpty())
                put("itemType", m.itemType)
            })
        }
    }.toString()

    fun decodeMarketplace(raw: String): List<MarketplaceItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                MarketplaceItem(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    priceLabel = o.optString("priceLabel"),
                    category = o.optString("category"),
                    location = o.optString("location"),
                    description = o.optString("description"),
                    sellerUid = o.optString("sellerUid"),
                    sellerName = o.optString("sellerName"),
                    sellerHandle = o.optString("sellerHandle"),
                    imageBase64 = o.optString("imageBase64").takeIf { it.isNotBlank() },
                    itemType = o.optString("itemType", "product")
                )
            }.filter { it.id.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeNotes(list: List<FriendNote>): String = JSONArray().apply {
        list.forEach { n ->
            put(JSONObject().apply {
                put("id", n.id)
                put("authorUid", n.authorUid)
                put("authorName", n.authorName)
                put("text", n.text)
                put("musicTitle", n.musicTitle.orEmpty())
                put("createdAtMillis", n.createdAtMillis)
            })
        }
    }.toString()

    fun decodeNotes(raw: String): List<FriendNote> {
        if (raw.isBlank()) return emptyList()
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                FriendNote(
                    id = o.optString("id"),
                    authorUid = o.optString("authorUid"),
                    authorName = o.optString("authorName"),
                    text = o.optString("text"),
                    musicTitle = o.optString("musicTitle").takeIf { it.isNotBlank() },
                    createdAtMillis = o.optLong("createdAtMillis")
                )
            }.filter { it.id.isNotBlank() && it.createdAtMillis >= cutoff }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeCollections(list: List<SavedCollection>): String = JSONArray().apply {
        list.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("postIds", JSONArray(c.postIds))
            })
        }
    }.toString()

    fun decodeCollections(raw: String): List<SavedCollection> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                SavedCollection(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    postIds = jsonArrToList(o.optJSONArray("postIds"))
                )
            }.filter { it.id.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeHighlights(list: List<StoryHighlight>): String = JSONArray().apply {
        list.forEach { h ->
            put(JSONObject().apply {
                put("id", h.id)
                put("title", h.title)
                put("coverEmoji", h.coverEmoji)
                put("storyIds", JSONArray(h.storyIds))
            })
        }
    }.toString()

    fun decodeHighlights(raw: String): List<StoryHighlight> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                StoryHighlight(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    coverEmoji = o.optString("coverEmoji", "✨"),
                    storyIds = jsonArrToList(o.optJSONArray("storyIds"))
                )
            }.filter { it.id.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeDeletedPosts(list: List<DeletedPostBackup>): String = JSONArray().apply {
        list.forEach { d ->
            put(JSONObject().apply {
                put("id", d.id)
                put("sectionType", d.sectionType)
                put("caption", d.caption)
                put("categoryTag", d.categoryTag)
                put("deletedAtMillis", d.deletedAtMillis)
            })
        }
    }.toString()

    fun decodeDeletedPosts(raw: String): List<DeletedPostBackup> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                DeletedPostBackup(
                    id = o.optString("id"),
                    sectionType = o.optString("sectionType", "community"),
                    caption = o.optString("caption"),
                    categoryTag = o.optString("categoryTag", "عام"),
                    deletedAtMillis = o.optLong("deletedAtMillis")
                )
            }.filter { it.id.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeFriendRequests(list: List<FriendRequest>): String = JSONArray().apply {
        list.forEach { f ->
            put(JSONObject().apply {
                put("id", f.id)
                put("fromUid", f.fromUid)
                put("fromName", f.fromName)
                put("fromHandle", f.fromHandle)
                put("mutualCount", f.mutualCount)
                put("status", f.status)
            })
        }
    }.toString()

    fun decodeFriendRequests(raw: String): List<FriendRequest> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                FriendRequest(
                    id = o.optString("id"),
                    fromUid = o.optString("fromUid"),
                    fromName = o.optString("fromName"),
                    fromHandle = o.optString("fromHandle"),
                    mutualCount = o.optInt("mutualCount", 0),
                    status = o.optString("status", "pending")
                )
            }.filter { it.id.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeFolders(list: List<ChatFolderConfig>): String = JSONArray().apply {
        list.forEach { f ->
            put(JSONObject().apply {
                put("id", f.id)
                put("title", f.title)
                put("filterType", f.filterType)
            })
        }
    }.toString()

    fun decodeFolders(raw: String): List<ChatFolderConfig> {
        if (raw.isBlank()) return defaultFolders()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ChatFolderConfig(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    filterType = o.optString("filterType", "all")
                )
            }.filter { it.id.isNotBlank() }.ifEmpty { defaultFolders() }
        } catch (_: Exception) {
            defaultFolders()
        }
    }

    private fun defaultFolders(): List<ChatFolderConfig> = listOf(
        ChatFolderConfig("fld_all", "الكل", "all"),
        ChatFolderConfig("fld_unread", "غير مقروءة", "unread"),
        ChatFolderConfig("fld_groups", "المجموعات", "groups"),
        ChatFolderConfig("fld_channels", "القنوات", "channels"),
        ChatFolderConfig("fld_secret", "السرية", "secret")
    )

    fun encodeChatMetaMap(map: Map<String, ChatManagementMeta>): String = JSONObject().apply {
        map.forEach { (id, m) ->
            put(id, JSONObject().apply {
                put("chatId", m.chatId)
                put("topics", JSONArray(m.topics))
                put("pinnedTopics", JSONArray(m.pinnedTopics))
                put("hideMemberList", m.hideMemberList)
                put("joinRequests", JSONArray(m.joinRequests))
                put("adminsUids", JSONArray(m.adminsUids))
                put("welcomeMessage", m.welcomeMessage)
                put("linkedCommunityId", m.linkedCommunityId.orEmpty())
                put("memberCanPost", m.memberCanPost)
                put("memberCanInvite", m.memberCanInvite)
            })
        }
    }.toString()

    fun decodeChatMetaMap(raw: String): Map<String, ChatManagementMeta> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { id ->
                    val o = root.getJSONObject(id)
                    put(
                        id,
                        ChatManagementMeta(
                            chatId = id,
                            topics = jsonArrToList(o.optJSONArray("topics")),
                            pinnedTopics = jsonArrToList(o.optJSONArray("pinnedTopics")),
                            hideMemberList = o.optBoolean("hideMemberList", false),
                            joinRequests = jsonArrToList(o.optJSONArray("joinRequests")),
                            adminsUids = jsonArrToList(o.optJSONArray("adminsUids")),
                            welcomeMessage = o.optString("welcomeMessage"),
                            linkedCommunityId = o.optString("linkedCommunityId").takeIf { it.isNotBlank() },
                            memberCanPost = o.optBoolean("memberCanPost", true),
                            memberCanInvite = o.optBoolean("memberCanInvite", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encodeMessageMetaMap(map: Map<String, MessageExtendedMeta>): String = JSONObject().apply {
        map.forEach { (id, m) ->
            put(id, JSONObject().apply {
                put("messageId", id)
                put("topicTag", m.topicTag.orEmpty())
                put("isSilent", m.isSilent)
                m.scheduledAtMillis?.let { put("scheduledAtMillis", it) }
                put("messageEffect", m.messageEffect.orEmpty())
                put("isViewOnce", m.isViewOnce)
                put("viewedBy", JSONArray(m.viewedBy))
                put("isLiveLocation", m.isLiveLocation)
                put("voiceTranscript", m.voiceTranscript.orEmpty())
            })
        }
    }.toString()

    fun decodeMessageMetaMap(raw: String): Map<String, MessageExtendedMeta> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { id ->
                    val o = root.getJSONObject(id)
                    put(
                        id,
                        MessageExtendedMeta(
                            messageId = id,
                            topicTag = o.optString("topicTag").takeIf { it.isNotBlank() },
                            isSilent = o.optBoolean("isSilent", false),
                            scheduledAtMillis = o.optLong("scheduledAtMillis", -1L).takeIf { it > 0L },
                            messageEffect = o.optString("messageEffect").takeIf { it.isNotBlank() },
                            isViewOnce = o.optBoolean("isViewOnce", false),
                            viewedBy = jsonArrToList(o.optJSONArray("viewedBy")),
                            isLiveLocation = o.optBoolean("isLiveLocation", false),
                            voiceTranscript = o.optString("voiceTranscript").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encodePostMetaMap(map: Map<String, PostExtendedMeta>): String = JSONObject().apply {
        map.forEach { (id, m) ->
            put(id, JSONObject().apply {
                put("postId", id)
                put("feelingMood", m.feelingMood.orEmpty())
                put("backgroundHex", m.backgroundHex.orEmpty())
                put("taggedFriends", JSONArray(m.taggedFriends))
                put("pollQuestion", m.pollQuestion.orEmpty())
                put("pollOptions", JSONArray(m.pollOptions))
                put("pollVotes", JSONObject(m.pollVotes))
                put("collabHandle", m.collabHandle.orEmpty())
                put("isPinnedToProfile", m.isPinnedToProfile)
                put("isArchived", m.isArchived)
                put("isDraft", m.isDraft)
                m.scheduledAtMillis?.let { put("scheduledAtMillis", it) }
                put("edited", m.edited)
                put("viewsCount", m.viewsCount)
                put("locationLabel", m.locationLabel.orEmpty())
                put("externalLink", m.externalLink.orEmpty())
            })
        }
    }.toString()

    fun decodePostMetaMap(raw: String): Map<String, PostExtendedMeta> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { id ->
                    val o = root.getJSONObject(id)
                    val votesObj = o.optJSONObject("pollVotes")
                    val votes = buildMap { votesObj?.keys()?.forEach { k -> put(k, votesObj.optLong(k, 0L)) } }
                    put(
                        id,
                        PostExtendedMeta(
                            postId = id,
                            feelingMood = o.optString("feelingMood").takeIf { it.isNotBlank() },
                            backgroundHex = o.optString("backgroundHex").takeIf { it.isNotBlank() },
                            taggedFriends = jsonArrToList(o.optJSONArray("taggedFriends")),
                            pollQuestion = o.optString("pollQuestion").takeIf { it.isNotBlank() },
                            pollOptions = jsonArrToList(o.optJSONArray("pollOptions")),
                            pollVotes = votes,
                            collabHandle = o.optString("collabHandle").takeIf { it.isNotBlank() },
                            isPinnedToProfile = o.optBoolean("isPinnedToProfile", false),
                            isArchived = o.optBoolean("isArchived", false),
                            isDraft = o.optBoolean("isDraft", false),
                            scheduledAtMillis = o.optLong("scheduledAtMillis", -1L).takeIf { it > 0L },
                            edited = o.optBoolean("edited", false),
                            viewsCount = o.optLong("viewsCount", 0L),
                            locationLabel = o.optString("locationLabel").takeIf { it.isNotBlank() },
                            externalLink = o.optString("externalLink").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encodeStoryMetaMap(map: Map<String, StoryExtendedMeta>): String = JSONObject().apply {
        map.forEach { (id, m) ->
            put(id, JSONObject().apply {
                put("storyId", id)
                put("musicTitle", m.musicTitle.orEmpty())
                put("stickerEmoji", m.stickerEmoji.orEmpty())
                put("locationTag", m.locationTag.orEmpty())
                put("linkUrl", m.linkUrl.orEmpty())
                put("audienceType", m.audienceType)
                put("hiddenFromUids", JSONArray(m.hiddenFromUids))
                put("pollQuestion", m.pollQuestion.orEmpty())
                put("pollOptions", JSONArray(m.pollOptions))
                put("pollVotes", JSONObject(m.pollVotes))
                put("quizQuestion", m.quizQuestion.orEmpty())
                put("quizOptions", JSONArray(m.quizOptions))
                put("quizCorrectIdx", m.quizCorrectIdx)
                put("qaPrompt", m.qaPrompt.orEmpty())
                put("qaAnswers", JSONArray(m.qaAnswers))
                put("countdownTitle", m.countdownTitle.orEmpty())
                m.countdownMillis?.let { put("countdownMillis", it) }
                put("isDualCamera", m.isDualCamera)
            })
        }
    }.toString()

    fun decodeStoryMetaMap(raw: String): Map<String, StoryExtendedMeta> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { id ->
                    val o = root.getJSONObject(id)
                    val votesObj = o.optJSONObject("pollVotes")
                    val votes = buildMap { votesObj?.keys()?.forEach { k -> put(k, votesObj.optLong(k, 0L)) } }
                    put(
                        id,
                        StoryExtendedMeta(
                            storyId = id,
                            musicTitle = o.optString("musicTitle").takeIf { it.isNotBlank() },
                            stickerEmoji = o.optString("stickerEmoji").takeIf { it.isNotBlank() },
                            locationTag = o.optString("locationTag").takeIf { it.isNotBlank() },
                            linkUrl = o.optString("linkUrl").takeIf { it.isNotBlank() },
                            audienceType = o.optString("audienceType", "all"),
                            hiddenFromUids = jsonArrToList(o.optJSONArray("hiddenFromUids")),
                            pollQuestion = o.optString("pollQuestion").takeIf { it.isNotBlank() },
                            pollOptions = jsonArrToList(o.optJSONArray("pollOptions")),
                            pollVotes = votes,
                            quizQuestion = o.optString("quizQuestion").takeIf { it.isNotBlank() },
                            quizOptions = jsonArrToList(o.optJSONArray("quizOptions")),
                            quizCorrectIdx = o.optInt("quizCorrectIdx", 0),
                            qaPrompt = o.optString("qaPrompt").takeIf { it.isNotBlank() },
                            qaAnswers = jsonArrToList(o.optJSONArray("qaAnswers")),
                            countdownTitle = o.optString("countdownTitle").takeIf { it.isNotBlank() },
                            countdownMillis = o.optLong("countdownMillis", -1L).takeIf { it > 0L },
                            isDualCamera = o.optBoolean("isDualCamera", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encodeUserProfileExtras(u: UserProfileExtras): String = JSONObject().apply {
        put("uid", u.uid)
        put("coverColorHex", u.coverColorHex)
        put("workTitle", u.workTitle)
        put("educationTitle", u.educationTitle)
        put("bioLinks", JSONArray(u.bioLinks))
        put("profileSong", u.profileSong)
        put("hobbies", JSONArray(u.hobbies))
        put("isPrivateAccount", u.isPrivateAccount)
        put("isProfessionalAccount", u.isProfessionalAccount)
        put("isBusinessMode", u.isBusinessMode)
        put("isPremiumMember", u.isPremiumMember)
    }.toString()

    fun decodeUserProfileExtras(raw: String): UserProfileExtras {
        if (raw.isBlank()) return UserProfileExtras()
        return try {
            val o = JSONObject(raw)
            UserProfileExtras(
                uid = o.optString("uid"),
                coverColorHex = o.optString("coverColorHex", "#0B2559"),
                workTitle = o.optString("workTitle"),
                educationTitle = o.optString("educationTitle"),
                bioLinks = jsonArrToList(o.optJSONArray("bioLinks")),
                profileSong = o.optString("profileSong"),
                hobbies = jsonArrToList(o.optJSONArray("hobbies")),
                isPrivateAccount = o.optBoolean("isPrivateAccount", false),
                isProfessionalAccount = o.optBoolean("isProfessionalAccount", false),
                isBusinessMode = o.optBoolean("isBusinessMode", false),
                isPremiumMember = o.optBoolean("isPremiumMember", false)
            )
        } catch (_: Exception) {
            UserProfileExtras()
        }
    }

    private fun jsonArrToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
    }
}
