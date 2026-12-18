package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.firebase.MessageContentDraft
import com.example.data.local.LocalChatDataSource
import com.example.data.model.ChatMessage
import com.example.data.model.CustomSticker
import com.example.data.model.DeletedPostBackup
import com.example.data.model.MadarBotEngine
import com.example.data.model.MadarUtilities
import com.example.data.model.MarketplaceItem
import com.example.data.model.SocialPage
import com.example.data.model.UserProfile
import com.example.data.preferences.ThemePreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import com.example.data.model.ChatFolderConfig
import com.example.data.model.ChatManagementMeta
import com.example.data.model.ChatThread
import com.example.data.model.ConnectedSession
import com.example.data.model.FriendNote
import com.example.data.model.PrivacySettings
import com.example.data.model.SavedCollection
import com.example.data.model.ScheduledEvent
import com.example.data.model.SocialPost
import com.example.data.model.SocialStory
import com.example.data.model.StorageBreakdown
import com.example.data.model.StoryHighlight
import com.example.data.model.UiState
import com.example.data.model.UserProfileExtras
import com.example.ui.components.BotsAndMiniAppsSheet
import com.example.ui.components.EnhancedStoryViewerDialog
import com.example.ui.components.PrivacyMatrixSheet
import com.example.ui.components.ReelsStudioSheet
import com.example.ui.components.SecurityAndSessionsSheet
import com.example.ui.components.StorageAndBackupSheet
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatDetailContent
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.SocialCommunityScreen
import com.example.ui.screens.SocialProfileScreen
import com.example.ui.theme.WatsChatTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MadarPlatformFeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `utilities handle formatting hashtags translation keyword filter and storage breakdown`() {
        val formatted = MadarUtilities.formatMarkdownToken("أهلاً", "*", "مدار")
        assertEquals("أهلاً *مدار*", formatted)

        val tags = MadarUtilities.extractHashtags("مشروع جديد #مدار_2026 مع #تطوير و #مدار_2026")
        assertEquals(listOf("#مدار_2026", "#تطوير"), tags)

        val en = MadarUtilities.translateMessageText("مرحباً كيف حالك", "EN")
        assertTrue(en.contains("Hello") && en.contains("How are you?"))

        val ar = MadarUtilities.translateMessageText("good morning", "AR")
        assertTrue(ar.contains("صباح الخير"))

        assertTrue(MadarUtilities.containsBlockedKeyword("هذا نص مزعج", listOf("مزعج", "احتيال")))
        assertFalse(MadarUtilities.containsBlockedKeyword("رسالة لطيفة", listOf("مزعج")))

        val msg = ChatMessage(
            id = "m1",
            imageBase64 = "A".repeat(80_000),
            audioBase64 = "B".repeat(16_000),
            fileSizeBytes = 200_000L
        )
        val breakdown = MadarUtilities.estimateStorageBreakdown(
            messages = listOf(msg),
            posts = emptyList(),
            stickers = listOf(CustomSticker("s1", "C".repeat(4000), "ملصق"))
        )
        assertTrue(breakdown.totalKb > 0L)
        assertEquals(1, breakdown.largeItemsCount)
        assertTrue(MadarUtilities.generateInviteLink("group", "grp_123").startsWith("https://madar.app/g/"))
    }

    @Test
    fun `bot engine evaluates calc translate riddle dice and pick commands`() {
        assertTrue(MadarBotEngine.reply("madar_helper_bot", "/calc 25*4").contains("100"))
        assertTrue(MadarBotEngine.reply("translate_bot", "/en مرحباً").contains("Hello"))
        assertTrue(MadarBotEngine.reply("games_bot", "/riddle").contains("الحفرة"))
        assertTrue(MadarBotEngine.reply("games_bot", "/dice").contains("من 6"))
        val pick = MadarBotEngine.reply("poll_bot", "/pick القهوة, الشاي")
        assertTrue(pick.contains("القهوة") || pick.contains("الشاي"))
    }

    @Test
    fun `theme preferences persist privacy backup notes collections highlights and extended metadata`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ThemePreferences(context)

        prefs.setChatDraft("chat_1", "مسودة رسالة مهمة")
        assertEquals("مسودة رسالة مهمة", prefs.chatDrafts.first()["chat_1"])

        prefs.toggleLockedChat("chat_sec", true)
        prefs.setLockedChatsSecretCode("مدار99")
        assertTrue("chat_sec" in prefs.lockedChatIds.first())
        assertEquals("مدار99", prefs.lockedChatsSecretCode.first())

        prefs.updatePrivacySettings {
            it.copy(
                hidePhoneNumber = true,
                twoFactorEnabled = true,
                muteUnknownCallers = true,
                protectIpInCalls = true,
                commentControlMode = "المتابعون"
            )
        }
        val privacy = prefs.privacySettings.first()
        assertTrue(privacy.hidePhoneNumber)
        assertTrue(privacy.twoFactorEnabled)
        assertTrue(privacy.muteUnknownCallers)
        assertTrue(privacy.protectIpInCalls)
        assertEquals("المتابعون", privacy.commentControlMode)

        prefs.addConnectedSession("Madar Desktop", "macOS", "بغداد")
        assertTrue(prefs.connectedSessions.first().any { it.deviceName == "Madar Desktop" })
        prefs.terminateAllOtherSessions()
        assertEquals(1, prefs.connectedSessions.first().size)

        val evt = prefs.addScheduledEvent("chat_1", "اجتماع الفريق", "مناقشة التحديثات", "قاعة 1", System.currentTimeMillis() + 60_000L, "u1")
        prefs.toggleEventRsvp(evt.id, "u2")
        assertEquals(listOf("u1", "u2"), prefs.scheduledEvents.first().first { it.id == evt.id }.rsvpGoingUids)

        prefs.addSocialPage(SocialPage(id = "pg_1", name = "مجتمع المصممين", category = "تصميم", createdBy = "u1"))
        assertEquals("مجتمع المصممين", prefs.socialPages.first().first().name)

        prefs.addMarketplaceItem(MarketplaceItem(id = "mk_1", title = "سماعة لاسلكية", priceLabel = "45$", sellerUid = "u1", sellerName = "حسن"))
        assertEquals("سماعة لاسلكية", prefs.marketplaceItems.first().first().title)

        prefs.publishFriendNote("u1", "حسن", "أعمل على ميزة جديدة ⚡", "Lofi Orbit")
        assertEquals("أعمل على ميزة جديدة ⚡", prefs.friendNotes.first().first().text)

        prefs.savePostToCollection("تصاميم", "p_10")
        assertTrue("p_10" in prefs.savedCollections.first().first { it.name == "تصاميم" }.postIds)

        prefs.addStoryToHighlight("رحلاتي", "✈️", "st_1")
        assertTrue("st_1" in prefs.storyHighlights.first().first { it.title == "رحلاتي" }.storyIds)

        prefs.addDeletedPostBackup(DeletedPostBackup("del_1", "community", "منشور محذوف", "عام", System.currentTimeMillis()))
        assertEquals("del_1", prefs.recentlyDeletedPosts.first().first().id)

        prefs.updateUserProfileExtras {
            it.copy(workTitle = "مهندس تطبيقات", isProfessionalAccount = true, hobbies = listOf("برمجة", "تصوير"))
        }
        assertEquals("مهندس تطبيقات", prefs.userProfileExtras.first().workTitle)

        val backup = prefs.exportBackupJson()
        assertTrue(backup.contains("مهندس تطبيقات"))
        assertTrue(prefs.importBackupJson(backup).isSuccess)
    }

    @Test
    fun `local data source supports video note view once silent scheduled live location edit post and cache clean`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ThemePreferences(context)
        val profile = UserProfile(uid = "u_local_test", displayName = "حسن", handle = "hasan_test")
        val ds = LocalChatDataSource(context, prefs, profile)

        val chatId = ds.getOrCreateSelfChat(profile).getOrThrow()
        val chat = ds.observeChat(profile.uid, chatId).first()!!

        val resVideoNote = ds.sendRichMessage(
            chat = chat,
            senderName = profile.displayName,
            draft = MessageContentDraft(
                messageType = "video_note",
                text = "رسالة فيديو قصيرة #مدار",
                audioDurationSec = 7L,
                isSilent = true,
                messageEffect = "🎉",
                topicTag = "الإعلانات"
            )
        )
        assertTrue(resVideoNote.isSuccess)

        val resViewOnce = ds.sendRichMessage(
            chat = chat,
            senderName = profile.displayName,
            draft = MessageContentDraft(
                messageType = "image",
                text = "صورة خاصة",
                imageBase64 = "ZmFrZV9pbWFnZQ==",
                isViewOnce = true
            )
        )
        assertTrue(resViewOnce.isSuccess)

        val messages = ds.observeMessages(profile.uid, chatId).first()
        val videoNoteMsg = messages.firstOrNull { it.messageType == "video_note" }
        assertNotNull(videoNoteMsg)
        assertTrue(videoNoteMsg!!.isSilent)
        assertEquals("🎉", videoNoteMsg.messageEffect)
        assertEquals("الإعلانات", videoNoteMsg.topicTag)
        assertTrue("#مدار" in videoNoteMsg.hashtags)

        val viewOnceMsg = messages.first { it.isViewOnce }
        assertTrue(ds.markViewOnceViewed(chatId, viewOnceMsg).isSuccess)
        val updatedViewOnce = ds.observeMessages(profile.uid, chatId).first().first { it.id == viewOnceMsg.id }
        assertTrue(profile.uid in updatedViewOnce.viewedBy)

        val post = ds.createSocialPost(profile, "community", "أول منشور").getOrThrow()
        assertTrue(ds.editSocialPost(post, "منشور محدث", "تقنية").isSuccess)
        val edited = ds.observeSocialPosts().first().first { it.id == post.id }
        assertEquals("منشور محدث", edited.caption)
        assertTrue(edited.edited)

        val freedKb = ds.clearLocalCaches().getOrThrow()
        assertTrue(freedKb >= 12L)
    }

    @Test
    fun `chats list renders custom folders drafts and unlocks locked chats with secret code`() {
        val me = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan")
        val normalChat = ChatThread(
            id = "c_open",
            chatType = "direct",
            memberUids = listOf("u_me", "u_2"),
            memberNames = mapOf("u_me" to "حسن", "u_2" to "ليلى"),
            lastMessageText = "مرحباً"
        )
        val lockedChat = ChatThread(
            id = "c_secret",
            chatType = "direct",
            memberUids = listOf("u_me", "u_3"),
            memberNames = mapOf("u_me" to "حسن", "u_3" to "مروان"),
            lastMessageText = "مجلد سري"
        )
        val folders = listOf(ChatFolderConfig(id = "f1", title = "العمل", filterType = "all"))

        composeRule.setContent {
            WatsChatTheme {
                ChatsListScreen(
                    currentUserId = "u_me",
                    userProfileState = UiState.Success(me),
                    chatsState = UiState.Success(listOf(normalChat, lockedChat)),
                    onOpenChat = {},
                    onOpenSelfChat = {},
                    onOpenNewChatSheet = {},
                    onOpenNewGroupSheet = {},
                    onOpenSettings = {},
                    onTogglePin = {},
                    onToggleMute = {},
                    onToggleArchive = {},
                    chatFolders = folders,
                    lockedChatIds = listOf("c_secret"),
                    lockedChatsSecretCode = "7788",
                    chatDrafts = mapOf("c_open" to "نص غير مرسل")
                )
            }
        }

        composeRule.onNodeWithTag("custom_folder_chip_f1").assertIsDisplayed()
        composeRule.onNodeWithText("مسودة: نص غير مرسل").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_row_c_open").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_row_c_secret").assertDoesNotExist()

        composeRule.onNodeWithTag("locked_chats_folder_chip").performClick()
        composeRule.onNodeWithTag("locked_chats_code_input").performTextInput("7788")
        composeRule.onNodeWithTag("locked_chats_code_confirm").performClick()

        composeRule.onNodeWithTag("chat_row_c_secret").assertIsDisplayed()
    }

    @Test
    fun `chat detail supports formatting bar silent view once search filters video note and topics`() {
        val me = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan")
        val groupChat = ChatThread(
            id = "g1",
            chatType = "group",
            title = "فريق مدار",
            memberUids = listOf("u_me", "u_2"),
            memberNames = mapOf("u_me" to "حسن", "u_2" to "زيد")
        )
        val msgVideo = ChatMessage(
            id = "m_vid",
            chatId = "g1",
            senderId = "u_2",
            senderName = "زيد",
            messageType = "video_note",
            text = "ملخص اليوم #تحديث",
            audioDurationSec = 12L,
            topicTag = "التقنية"
        )
        val msgOnce = ChatMessage(
            id = "m_once",
            chatId = "g1",
            senderId = "u_2",
            senderName = "زيد",
            messageType = "text",
            text = "كود الدخول 4421",
            isViewOnce = true
        )

        var capturedSilent = false
        var capturedViewOnce = false
        var capturedText = ""

        composeRule.setContent {
            WatsChatTheme {
                ChatDetailContent(
                    currentUserId = "u_me",
                    userProfile = me,
                    chatState = UiState.Success(groupChat),
                    messagesState = UiState.Success(listOf(msgVideo, msgOnce)),
                    replyingTo = null,
                    isSendingImage = false,
                    readReceiptsEnabled = true,
                    enterToSend = false,
                    chatMeta = ChatManagementMeta(chatId = "g1", topics = listOf("التقنية")),
                    onBack = {},
                    onStartCall = { _, _, _ -> },
                    onMarkRead = { _, _ -> },
                    onSendText = { _, _ -> },
                    onPickImage = {},
                    onSetReplyTarget = {},
                    onToggleReaction = { _, _ -> },
                    onToggleStar = {},
                    onDeleteForEveryone = {},
                    onSendEnhancedText = { _, txt, _, silent, _, _, viewOnce ->
                        capturedText = txt
                        capturedSilent = silent
                        capturedViewOnce = viewOnce
                    }
                )
            }
        }

        composeRule.onNodeWithTag("topic_chip_التقنية").assertIsDisplayed()
        composeRule.onNodeWithTag("messages_lazy_list").performScrollToIndex(0)
        composeRule.onNodeWithTag("video_note_bubble_m_vid").assertIsDisplayed()
        composeRule.onNodeWithTag("messages_lazy_list").performScrollToIndex(1)
        composeRule.onNodeWithTag("view_once_card_m_once").assertIsDisplayed()

        composeRule.onNodeWithTag("toggle_formatting_bar_pill").performScrollTo().performClick()
        composeRule.onNodeWithTag("composer_formatting_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("send_option_silent").performScrollTo().performClick()
        composeRule.onNodeWithTag("send_option_view_once").performScrollTo().performClick()
        composeRule.onNodeWithTag("fmt_bold_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("send_message_button").performClick()

        assertTrue(capturedText.contains("*نص*"))
        assertTrue(capturedSilent)
        assertTrue(capturedViewOnce)
    }

    @Test
    fun `calls screen shows link creator group call schedule voice room and madar invite link`() {
        var copied = false
        var scheduledTitle = ""
        val evt = ScheduledEvent(
            id = "e1",
            scopeId = "global",
            title = "جلسة التصميم",
            location = "غرفة الصوت",
            rsvpGoingUids = listOf("u_me"),
            eventType = "voice_chat"
        )

        composeRule.setContent {
            WatsChatTheme {
                CallsScreen(
                    currentUserId = "u_me",
                    callsState = UiState.Success(emptyList()),
                    onCopiedCallLink = { copied = true },
                    onRedial = { _, _, _ -> },
                    onDeleteCall = {},
                    scheduledEvents = listOf(evt),
                    onCreateScheduledCall = { t, _ -> scheduledTitle = t },
                    protectIpInCalls = true
                )
            }
        }

        composeRule.onNodeWithTag("create_call_link_item").performClick()
        assertTrue(copied)
        composeRule.onNodeWithTag("start_group_call_button").assertIsDisplayed()
        composeRule.onNodeWithText("🎙️ جلسة التصميم").assertIsDisplayed()

        composeRule.onNodeWithTag("schedule_voice_chat_button").performClick()
        composeRule.onNodeWithTag("schedule_call_title_input").performTextInput("اجتماع أسبوعي")
        composeRule.onNodeWithTag("schedule_call_confirm_btn").performClick()
        assertEquals("اجتماع أسبوعي", scheduledTitle)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `community hub renders friend notes pages marketplace and interactive post poll`() {
        val me = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan")
        val note = FriendNote(id = "n1", authorUid = "u_2", authorName = "سارة", text = "أعمل على التصميم", musicTitle = "Lofi")
        val page = SocialPage(id = "pg1", name = "مختبر مدار", category = "تقنية", followerCount = 120)
        val item = MarketplaceItem(id = "mk1", title = "كاميرا احترافية", priceLabel = "350$", sellerUid = "u_2", sellerName = "سارة")
        val pollPost = SocialPost(
            id = "p_poll",
            authorId = "u_2",
            authorName = "سارة",
            sectionType = "community",
            caption = "ما رأيكم بالتحديث الجديد؟",
            pollQuestion = "أفضل ميزة في مدار؟",
            pollOptions = listOf("القوائم الزجاجية", "الدردشة الذكية"),
            pollVotes = mapOf("0" to 3L, "1" to 2L)
        )

        var votedOpt = -1
        var contactedSellerId = ""

        composeRule.setContent {
            WatsChatTheme(darkTheme = true) {
                SocialCommunityScreen(
                    currentUserId = "u_me",
                    userProfile = me,
                    postsState = UiState.Success(listOf(pollPost)),
                    storiesState = UiState.Success(emptyList()),
                    groupsState = UiState.Success(emptyList()),
                    followsState = UiState.Success(emptyList()),
                    contacts = emptyList(),
                    availableChats = emptyList(),
                    observeComments = { flowOf(emptyList()) },
                    onCreatePost = { _, _, _, _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onToggleSave = {},
                    onAddComment = { _, _ -> },
                    onShareToSection = { _, _ -> },
                    onShareToChat = { _, _ -> },
                    onDeletePost = {},
                    onCreateStory = { _, _, _, _, _ -> },
                    onMarkStorySeen = {},
                    onDeleteStory = {},
                    onCreateGroup = { _, _, _ -> },
                    onToggleJoinGroup = {},
                    onToggleFollow = { _, _, _ -> },
                    friendNotes = listOf(note),
                    socialPages = listOf(page),
                    marketplaceItems = listOf(item),
                    onVotePostPoll = { _, idx -> votedOpt = idx },
                    onContactMarketplaceSeller = { contactedSellerId = it.sellerUid }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("friend_note_n1").assertIsDisplayed()
        composeRule.onNodeWithTag("post_poll_opt_p_poll_0").performScrollTo().performClick()
        assertEquals(0, votedOpt)

        composeRule.onNodeWithTag("open_marketplace_chip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("contact_seller_mk1").performClick()
        assertEquals("u_2", contactedSellerId)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `enhanced story viewer displays dual camera music poll and saves to highlight`() {
        val story = SocialStory(
            id = "st1",
            authorId = "u_me",
            authorName = "حسن",
            text = "لحظة تصوير مزدوجة",
            musicTitle = "Skyline",
            pollQuestion = "تقييم الصورة؟",
            pollOptions = listOf("ممتازة", "جيدة"),
            isDualCamera = true
        )
        var savedHighlightTitle = ""
        var votedPoll = -1

        composeRule.setContent {
            WatsChatTheme(darkTheme = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    EnhancedStoryViewerDialog(
                        story = story,
                        currentUserId = "u_me",
                        onDelete = {},
                        onSaveToHighlight = { t, _, _ -> savedHighlightTitle = t },
                        onVotePoll = { _, idx -> votedPoll = idx },
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enhanced_story_viewer_st1").assertIsDisplayed()
        composeRule.onNodeWithText("Skyline").assertIsDisplayed()
        composeRule.onNodeWithTag("story_poll_opt_1").performScrollTo().performClick()
        assertEquals(1, votedPoll)

        composeRule.onNodeWithTag("story_save_highlight_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_save_highlight_btn").performClick()
        assertEquals("أجمل اللحظات", savedHighlightTitle)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `reels studio selects playback speed and applies ready template`() {
        var appliedTemplate = ""
        var selectedSpeed = 1f
        composeRule.setContent {
            WatsChatTheme(darkTheme = true) {
                ReelsStudioSheet(
                    reels = emptyList(),
                    selectedSpeed = 1f,
                    onSelectSpeed = { selectedSpeed = it },
                    onApplyTemplate = { caption, _, _ -> appliedTemplate = caption },
                    onLaunchLive = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reel_speed_1.5").performClick()
        assertEquals(1.5f, selectedSpeed)
        composeRule.onNodeWithTag("reel_template_0").performClick()
        assertTrue(appliedTemplate.contains("#مدار"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `explore screen filters posts by trending hashtags`() {
        val postA = SocialPost(id = "pa", authorId = "u_2", authorName = "سارة", caption = "مشروع #تطوير جديد")
        val postB = SocialPost(id = "pb", authorId = "u_2", authorName = "زيد", caption = "رحلة #سفر")
        composeRule.setContent {
            WatsChatTheme(darkTheme = true) {
                ExploreScreen(
                    currentUserId = "u_me",
                    userProfile = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan"),
                    postsState = UiState.Success(listOf(postA, postB)),
                    groupsState = UiState.Success(emptyList()),
                    followsState = UiState.Success(emptyList()),
                    availableChats = emptyList(),
                    observeComments = { flowOf(emptyList()) },
                    onToggleReaction = { _, _ -> },
                    onToggleSave = {},
                    onAddComment = { _, _ -> },
                    onShareToSection = { _, _ -> },
                    onShareAsStory = {},
                    onShareToChat = { _, _ -> },
                    onDeletePost = {},
                    onToggleJoinGroup = {},
                    onToggleFollow = { _, _, _ -> },
                    onOpenReels = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("explore_hashtag_#تطوير").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("explore_post_card_pa").assertIsDisplayed()
        composeRule.onNodeWithTag("explore_post_card_pb").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `social profile renders highlights collections and restores recently deleted post`() {
        val me = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan")
        val highlight = StoryHighlight(id = "hl1", title = "سفرياتي", coverEmoji = "✈️", storyIds = listOf("s1"))
        val collection = SavedCollection(name = "تصاميم", postIds = listOf("p1"))
        val deleted = DeletedPostBackup(
            id = "d1",
            sectionType = "community",
            caption = "منشور مؤرشف للاستعادة",
            categoryTag = "عام",
            deletedAtMillis = System.currentTimeMillis()
        )
        var restoredId = ""

        composeRule.setContent {
            WatsChatTheme(darkTheme = true) {
                SocialProfileScreen(
                    currentUserId = "u_me",
                    userProfile = me,
                    postsState = UiState.Success(emptyList()),
                    groupsState = UiState.Success(emptyList()),
                    followsState = UiState.Success(emptyList()),
                    availableChats = emptyList(),
                    observeComments = { flowOf(emptyList()) },
                    onCreatePost = { _, _, _, _, _, _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onToggleSave = {},
                    onAddComment = { _, _ -> },
                    onShareToSection = { _, _ -> },
                    onShareAsStory = {},
                    onShareToChat = { _, _ -> },
                    onDeletePost = {},
                    onOpenSettings = {},
                    userProfileExtras = UserProfileExtras(workTitle = "مهندس تطبيقات", isProfessionalAccount = true),
                    storyHighlights = listOf(highlight),
                    savedCollections = listOf(collection),
                    recentlyDeletedPosts = listOf(deleted),
                    onRestoreDeletedPost = { restoredId = it.id }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_highlight_hl1").assertIsDisplayed()
        composeRule.onNodeWithTag("open_recently_deleted_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("restore_deleted_d1").performClick()
        assertEquals("d1", restoredId)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `bots and mini apps sheet executes bot commands and split expense calculator`() {
        composeRule.setContent {
            WatsChatTheme(darkTheme = true) {
                BotsAndMiniAppsSheet(onDismiss = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bots_miniapps_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("bot_sample_cmd_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("🧮 النتيجة: 125+375 = 500").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tab_mini_apps").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mini_app_chip_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("split_result_text").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `privacy matrix toggles controls and adds offensive keyword filter`() {
        var latestPrivacy = PrivacySettings()
        var keywords = listOf("احتيال")

        composeRule.setContent {
            WatsChatTheme(darkTheme = true) {
                PrivacyMatrixSheet(
                    privacySettings = latestPrivacy,
                    offensiveKeywords = keywords,
                    restrictedUids = emptyList(),
                    mutedUids = emptyList(),
                    contacts = emptyList(),
                    onUpdatePrivacy = { latestPrivacy = it(latestPrivacy) },
                    onUpdateKeywords = { keywords = it },
                    onToggleRestricted = {},
                    onToggleMuted = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("privacy_hide_phone_switch").performScrollTo().performClick()
        assertTrue(latestPrivacy.hidePhoneNumber)

        composeRule.onNodeWithTag("offensive_keyword_input").performScrollTo().performTextInput("مزعج")
        composeRule.onNodeWithTag("add_offensive_keyword_btn").performScrollTo().performClick()
        assertTrue("مزعج" in keywords)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `security sessions and storage backup handle 2fa terminate cache clear and premium`() {
        var privacy = PrivacySettings()
        var terminatedId = ""

        composeRule.setContent {
            WatsChatTheme(darkTheme = true) {
                SecurityAndSessionsSheet(
                    privacySettings = privacy,
                    connectedSessions = listOf(
                        ConnectedSession("s_cur", "Android Phone", "Android", "بغداد", isCurrent = true),
                        ConnectedSession("s_web", "Chrome Web", "Web", "أربيل", isCurrent = false)
                    ),
                    onUpdatePrivacy = { privacy = it(privacy) },
                    onAddSession = { _, _, _ -> },
                    onTerminateSession = { terminatedId = it },
                    onTerminateAllOtherSessions = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("security_2fa_switch").performScrollTo().performClick()
        assertTrue(privacy.twoFactorEnabled)
        composeRule.onNodeWithTag("terminate_session_s_web").performScrollTo().performClick()
        assertEquals("s_web", terminatedId)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `storage and backup sheet triggers cache cleanup and premium toggle`() {
        var cacheCleared = false
        var premium = false
        composeRule.setContent {
            WatsChatTheme(darkTheme = true) {
                StorageAndBackupSheet(
                    storageBreakdown = StorageBreakdown(totalKb = 420L, mediaKb = 280L, audioKb = 60L, filesKb = 50L, stickersKb = 30L, largeItemsCount = 2),
                    isPremiumMember = premium,
                    registeredAccounts = emptyList(),
                    currentUserId = "u_me",
                    onClearCaches = { cacheCleared = true },
                    onExportBackupJson = { """{"ok":true}""" },
                    onImportBackupJson = {},
                    onTogglePremium = { premium = it },
                    onSwitchAccount = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("clear_cache_button").performScrollTo().performClick()
        assertTrue(cacheCleared)
        composeRule.onNodeWithTag("premium_member_switch").performScrollTo().performClick()
        assertTrue(premium)
    }
}
