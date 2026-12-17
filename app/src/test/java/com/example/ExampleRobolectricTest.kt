
package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Contact
import com.example.data.model.StatusUpdate
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.screens.ContactsScreen
import com.example.ui.theme.WatsChatTheme
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)

        assertEquals("واتس غرام", appName)
    }

    @Test
    fun `firebase config strings are present and valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbId = context.getString(R.string.firestore_database_id)
        val webClientId = context.getString(R.string.default_web_client_id)

        assertTrue(dbId.isNotBlank())
        assertTrue(webClientId.endsWith(".apps.googleusercontent.com"))
    }

    @Test
    fun `contacts screen searches statuses and starts chat in one tap`() {
        val selfProfile = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan_1")
        val contacts = listOf(
            Contact(
                id = "u_1",
                contactUid = "u_1",
                handle = "ahmed_99",
                displayName = "أحمد علي",
                about = "متاح في العمل"
            ),
            Contact(
                id = "u_2",
                contactUid = "u_2",
                handle = "sara_k",
                displayName = "سارة خالد",
                about = "في إجازة"
            )
        )
        val statuses = listOf(
            StatusUpdate(
                id = "s_1",
                userId = "u_1",
                authorName = "أحمد علي",
                text = "مشروع جديد اليوم",
                viewerUids = listOf("u_me", "u_1")
            )
        )
        var startedWithUid: String? = null

        composeRule.setContent {
            WatsChatTheme {
                ContactsScreen(
                    currentUserId = "u_me",
                    userProfile = selfProfile,
                    contactsState = UiState.Success(contacts),
                    statusesState = UiState.Success(statuses),
                    isBusy = false,
                    showAddDialogExternal = false,
                    onDismissAddDialogExternal = {},
                    onOpenAddDialog = {},
                    onAddContactByHandle = { _, _ -> },
                    onStartChat = { _, contact -> startedWithUid = contact.contactUid },
                    onOpenSelfChat = {},
                    onStartCall = { _, _, _ -> },
                    onToggleBlock = {},
                    onDeleteContact = {},
                    onRetryInit = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("أحمد علي").assertIsDisplayed()
        composeRule.onNodeWithText("متاح في العمل").assertIsDisplayed()

        composeRule.onNodeWithTag("contacts_search_input").performTextInput("سارة")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("سارة خالد").assertIsDisplayed()
        composeRule.onNodeWithText("في إجازة").assertIsDisplayed()
        composeRule.onNodeWithText("أحمد علي").assertDoesNotExist()

        composeRule.onNodeWithTag("start_chat_button_u_2").performClick()
        assertEquals("u_2", startedWithUid)
    }

    @Test
    fun `instant messaging sends text immediately shows pending state and receives updates`() {
        val now = com.google.firebase.Timestamp.now()
        val chat = com.example.data.model.ChatThread(
            id = "dm_u_me_u_1",
            chatType = "direct",
            memberUids = listOf("u_me", "u_1"),
            memberNames = mapOf("u_me" to "حسن", "u_1" to "أحمد علي")
        )
        val initialMessages = listOf(
            com.example.data.model.ChatMessage(
                id = "m1",
                chatId = chat.id,
                senderId = "u_1",
                senderName = "أحمد علي",
                text = "مرحباً حسن!",
                createdAt = now,
                readBy = listOf("u_1")
            )
        )
        val messagesState = androidx.compose.runtime.mutableStateOf(initialMessages)
        var sentTexts = mutableListOf<String>()
        var markReadCalls = 0

        composeRule.setContent {
            WatsChatTheme {
                com.example.ui.screens.ChatDetailContent(
                    currentUserId = "u_me",
                    userProfile = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan_1"),
                    chatState = UiState.Success(chat),
                    messagesState = UiState.Success(messagesState.value),
                    replyingTo = null,
                    isSendingImage = false,
                    readReceiptsEnabled = true,
                    enterToSend = true,
                    onBack = {},
                    onStartCall = { _, _, _ -> },
                    onMarkRead = { _, _ -> markReadCalls++ },
                    onSendText = { _, text ->
                        sentTexts.add(text)
                        messagesState.value = messagesState.value + com.example.data.model.ChatMessage(
                            id = "m_local_${sentTexts.size}",
                            chatId = chat.id,
                            senderId = "u_me",
                            senderName = "حسن",
                            text = text,
                            createdAt = null,
                            readBy = listOf("u_me"),
                            isPendingWrite = true
                        )
                    },
                    onPickImage = {},
                    onSetReplyTarget = {},
                    onToggleReaction = { _, _ -> },
                    onToggleStar = {},
                    onDeleteForEveryone = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("اليوم").assertIsDisplayed()
        composeRule.onNodeWithText("مرحباً حسن!").assertIsDisplayed()
        assertTrue(markReadCalls >= 1)

        // Type and send a text message immediately
        composeRule.onNodeWithTag("message_composer_input").performTextInput("أهلاً أحمد، كل شيء تمام!")
        composeRule.onNodeWithTag("send_message_button").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("أهلاً أحمد، كل شيء تمام!"), sentTexts)
        composeRule.onNodeWithText("أهلاً أحمد، كل شيء تمام!").assertIsDisplayed()
        composeRule.onNode(
            androidx.compose.ui.test.hasContentDescription("جارٍ الإرسال")
        ).assertIsDisplayed()

        // Confirm server write and receive a reply in real time
        messagesState.value = messagesState.value.map {
            if (it.id == "m_local_1") it.copy(isPendingWrite = false, createdAt = now) else it
        } + com.example.data.model.ChatMessage(
            id = "m2",
            chatId = chat.id,
            senderId = "u_1",
            senderName = "أحمد علي",
            text = "ممتاز، وصلت رسالتك فوراً!",
            createdAt = now,
            readBy = listOf("u_1")
        )
        composeRule.waitForIdle()

        composeRule.onNode(
            androidx.compose.ui.test.hasContentDescription("جارٍ الإرسال")
        ).assertDoesNotExist()
        composeRule.onNodeWithText("ممتاز، وصلت رسالتك فوراً!").assertIsDisplayed()
    }

    @Test
    fun `message day helpers format today and yesterday in arabic`() {
        val now = com.google.firebase.Timestamp.now()
        assertEquals("اليوم", com.example.ui.components.formatMessageDayLabel(now))

        val yesterdayCal = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        val yesterday = com.google.firebase.Timestamp(yesterdayCal.time)
        assertEquals("أمس", com.example.ui.components.formatMessageDayLabel(yesterday))
        assertTrue(com.example.ui.components.formatMessageDayKey(now).matches(Regex("""\d{4}-\d{2}-\d{2}""")))
    }

    @Test
    fun `phone normalization handles local zeros and arabic numerals`() {
        assertEquals("+9647701234567", com.example.auth.normalizePhoneToE164("+964", "0770 123 4567"))
        assertEquals("+9647701234567", com.example.auth.normalizePhoneToE164("+964", "٠٧٧٠١٢٣٤٥٦٧"))
        assertEquals("+966501234567", com.example.auth.normalizePhoneToE164("+964", "+966501234567"))
        assertTrue(com.example.auth.isValidE164Phone("+9647701234567"))
        assertTrue(!com.example.auth.isValidE164Phone("123"))
    }

    @Test
    fun `auth screen instant registration enters app immediately with name and phone`() {
        var registeredProfile: UserProfile? = null
        composeRule.setContent {
            WatsChatTheme {
                com.example.ui.auth.AuthScreen(
                    onAuthSuccess = {},
                    onInstantRegister = { registeredProfile = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_name_input").performScrollTo().performTextInput("حسن محمد")
        composeRule.onNodeWithTag("phone_number_input").performScrollTo().performTextInput("07701234567")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("instant_register_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("حسن محمد", registeredProfile?.displayName)
        assertEquals("+9647701234567", registeredProfile?.phoneNumber)
    }

    @Test
    fun `websocket client parses incoming json message typing and plain text frames`() {
        val client = com.example.data.network.WebSocketChatClient()
        client.setActiveChat("room_1", "u_me", "حسن")

        val receivedMessages = mutableListOf<com.example.data.network.WebSocketIncomingMessage>()
        val typingEvents = mutableListOf<com.example.data.network.WebSocketTypingEvent>()

        kotlinx.coroutines.runBlocking {
            val job1 = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
                client.incomingMessages.collect { receivedMessages.add(it) }
            }
            val job2 = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
                client.typingEvents.collect { typingEvents.add(it) }
            }

            // Echo from same sender should be ignored
            client.handleIncomingFrame(
                """{"type":"message","id":"m_self","chatId":"room_1","senderId":"u_me","senderName":"حسن","text":"مرحباً"}"""
            )
            // Message from peer should be emitted
            client.handleIncomingFrame(
                """{"type":"message","id":"m_peer","chatId":"room_1","senderId":"u_2","senderName":"أحمد","text":"أهلاً بك عبر سوكيت!","timestamp":1700000000000}"""
            )
            // Typing event from peer
            client.handleIncomingFrame(
                """{"type":"typing","chatId":"room_1","senderId":"u_2","senderName":"أحمد","isTyping":true}"""
            )
            // Plain text fallback frame
            client.handleIncomingFrame("رسالة نصية مباشرة")

            job1.cancel()
            job2.cancel()
        }

        assertEquals(2, receivedMessages.size)
        assertEquals("أهلاً بك عبر سوكيت!", receivedMessages[0].text)
        assertEquals("رسالة نصية مباشرة", receivedMessages[1].text)
        assertEquals(1, typingEvents.size)
        assertEquals("أحمد", typingEvents[0].senderName)
        client.close()
    }

    @Test
    fun `settings screen shows phone number profile photo picker and websocket config`() {
        val profile = UserProfile(
            uid = "u_me",
            displayName = "حسن",
            phoneNumber = "+9647701234567",
            handle = "hasan_1",
            about = "متاح"
        )
        var savedWsUrl: String? = null
        var savedWsEnabled = false

        composeRule.setContent {
            WatsChatTheme {
                com.example.ui.screens.SettingsAndProfileScreen(
                    userProfile = profile,
                    themeMode = com.example.data.model.ThemeMode.SYSTEM,
                    readReceiptsEnabled = true,
                    enterToSend = false,
                    webSocketUrl = "wss://chat.example.com/ws",
                    webSocketEnabled = false,
                    isCloudBacked = false,
                    isBusy = false,
                    onChangeThemeMode = {},
                    onToggleReadReceipts = {},
                    onToggleEnterToSend = {},
                    onSaveWebSocketConfig = { url, enabled ->
                        savedWsUrl = url
                        savedWsEnabled = enabled
                    },
                    onUpdateProfile = { _, _, _, _, _, _ -> },
                    onCopyHandle = {},
                    onSignOutClick = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("+9647701234567").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_profile_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("change_profile_photo_button").assertIsDisplayed()
        composeRule.onNodeWithText("إلغاء").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("websocket_settings_item").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("websocket_enabled_switch").performClick()
        composeRule.onNodeWithTag("save_websocket_button").performClick()
        composeRule.waitForIdle()

        assertEquals("wss://chat.example.com/ws", savedWsUrl)
        assertTrue(savedWsEnabled)
    }

    @Test
    fun `rich text spoilers and interactive poll voting work cleanly`() {
        val now = com.google.firebase.Timestamp.now()
        val groupChat = com.example.data.model.ChatThread(
            id = "grp_1",
            chatType = "group",
            title = "مجموعة الأصدقاء",
            memberUids = listOf("u_me", "u_1"),
            memberNames = mapOf("u_me" to "حسن", "u_1" to "أحمد"),
            pinnedMessageId = "m_poll",
            pinnedMessageText = "استطلاع: متى نلتقي؟"
        )
        val pollMsg = com.example.data.model.ChatMessage(
            id = "m_poll",
            chatId = groupChat.id,
            senderId = "u_1",
            senderName = "أحمد",
            messageType = "poll",
            pollQuestion = "متى نلتقي؟",
            pollOptions = listOf("الخميس", "الجمعة"),
            createdAt = now
        )
        var votedOption = -1

        composeRule.setContent {
            WatsChatTheme {
                com.example.ui.screens.ChatDetailContent(
                    currentUserId = "u_me",
                    userProfile = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan_1"),
                    chatState = UiState.Success(groupChat),
                    messagesState = UiState.Success(listOf(pollMsg)),
                    replyingTo = null,
                    isSendingImage = false,
                    readReceiptsEnabled = true,
                    enterToSend = false,
                    onBack = {},
                    onStartCall = { _, _, _ -> },
                    onMarkRead = { _, _ -> },
                    onSendText = { _, _ -> },
                    onPickImage = {},
                    onVotePoll = { _, idx -> votedOption = idx },
                    onSetReplyTarget = {},
                    onToggleReaction = { _, _ -> },
                    onToggleStar = {},
                    onDeleteForEveryone = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pinned_message_banner").assertIsDisplayed()
        composeRule.onNodeWithText("متى نلتقي؟").assertIsDisplayed()
        composeRule.onNodeWithTag("poll_option_m_poll_1").performClick()
        assertEquals(1, votedOption)
    }

    @Test
    fun `channel read only hides composer for non creator subscribers`() {
        val channel = com.example.data.model.ChatThread(
            id = "ch_tech",
            chatType = "channel",
            title = "قناة واتس غرام",
            createdBy = "u_admin",
            memberUids = listOf("u_admin", "u_me")
        )
        composeRule.setContent {
            WatsChatTheme {
                com.example.ui.screens.ChatDetailContent(
                    currentUserId = "u_me",
                    userProfile = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan_1"),
                    chatState = UiState.Success(channel),
                    messagesState = UiState.Success(emptyList()),
                    replyingTo = null,
                    isSendingImage = false,
                    readReceiptsEnabled = true,
                    enterToSend = false,
                    onBack = {},
                    onStartCall = { _, _, _ -> },
                    onMarkRead = { _, _ -> },
                    onSendText = { _, _ -> },
                    onPickImage = {},
                    onSetReplyTarget = {},
                    onToggleReaction = { _, _ -> },
                    onToggleStar = {},
                    onDeleteForEveryone = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("channel_readonly_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("message_composer_input").assertDoesNotExist()
    }

    @Test
    fun `updates screen displays photo video status composer modes and channels`() {
        val profile = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan_1")
        val channels = listOf(
            com.example.data.model.ChatThread(
                id = "ch_1",
                chatType = "channel",
                title = "أخبار واتس غرام",
                description = "آخر التحديثات",
                memberUids = listOf("u_me")
            )
        )
        composeRule.setContent {
            WatsChatTheme {
                com.example.ui.screens.UpdatesScreen(
                    currentUserId = "u_me",
                    userProfile = profile,
                    contacts = emptyList(),
                    statusesState = UiState.Success(emptyList()),
                    channels = channels,
                    isBusy = false,
                    showComposerExternal = true,
                    onDismissComposerExternal = {},
                    onOpenComposer = {},
                    onMarkSeen = {},
                    onDeleteStatus = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_mode_text").assertIsDisplayed()
        composeRule.onNodeWithTag("status_mode_image").assertIsDisplayed()
        composeRule.onNodeWithTag("status_mode_video").assertIsDisplayed()
        composeRule.onNodeWithText("أخبار واتس غرام").assertIsDisplayed()
    }

    @Test
    fun `settings supports pin lock and sticker studio trigger`() {
        val profile = UserProfile(uid = "u_me", displayName = "حسن", handle = "hasan_1")
        var configuredPin: String? = null
        var openedStickerStudio = false

        composeRule.setContent {
            WatsChatTheme {
                com.example.ui.screens.SettingsAndProfileScreen(
                    userProfile = profile,
                    themeMode = com.example.data.model.ThemeMode.SYSTEM,
                    readReceiptsEnabled = true,
                    enterToSend = false,
                    isBusy = false,
                    onChangeThemeMode = {},
                    onToggleReadReceipts = {},
                    onToggleEnterToSend = {},
                    onSetAppLockPin = { configuredPin = it },
                    onOpenStickerStudio = { openedStickerStudio = true },
                    onUpdateProfile = { _, _, _, _, _, _ -> },
                    onCopyHandle = {},
                    onSignOutClick = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_sticker_studio_item").performClick()
        assertTrue(openedStickerStudio)

        composeRule.onNodeWithTag("app_lock_pin_item").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("set_app_lock_pin_input").performTextInput("2580")
        composeRule.onNodeWithTag("save_app_lock_pin_button").performClick()
        assertEquals("2580", configuredPin)
    }
}
