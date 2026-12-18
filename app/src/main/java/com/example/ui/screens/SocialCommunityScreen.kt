package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pages
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatThread
import com.example.data.model.Contact
import com.example.data.model.FriendNote
import com.example.data.model.FriendRequest
import com.example.data.model.MarketplaceItem
import com.example.data.model.MoodAura
import com.example.data.model.PostExtendedMeta
import com.example.data.model.SocialComment
import com.example.data.model.SocialFollow
import com.example.data.model.SocialGroup
import com.example.data.model.SocialPage
import com.example.data.model.SocialPost
import com.example.data.model.SocialStory
import com.example.data.model.StoryExtendedMeta
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.CreateSocialPostDialog
import com.example.ui.components.CrossSectionShareSheet
import com.example.ui.components.EditSocialPostDialog
import com.example.ui.components.EnhancedStoryViewerDialog
import com.example.ui.components.ExtendedStoryComposerDialog
import com.example.ui.components.FriendNotesStrip
import com.example.ui.components.FriendRequestsAndSuggestionsSheet
import com.example.ui.components.LiveAudioLoungeDialog
import com.example.ui.components.LiveStreamDialog
import com.example.ui.components.MarketplaceSheet
import com.example.ui.components.MoodAuraBadge
import com.example.ui.components.MoodAuraSelectorDialog
import com.example.ui.components.PagesDirectorySheet
import com.example.ui.components.SocialCommentsSheet
import com.example.ui.components.SocialPostCard
import com.example.ui.components.SocialStoriesStrip
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalWatsChatColors
import kotlinx.coroutines.flow.Flow

private data class SuggestedPerson(
    val uid: String,
    val name: String,
    val handle: String
)

@Composable
fun SocialCommunityScreen(
    currentUserId: String,
    userProfile: UserProfile?,
    postsState: UiState<List<SocialPost>>,
    storiesState: UiState<List<SocialStory>>,
    groupsState: UiState<List<SocialGroup>>,
    followsState: UiState<List<SocialFollow>>,
    contacts: List<Contact>,
    availableChats: List<ChatThread>,
    observeComments: (String) -> Flow<List<SocialComment>>,
    onCreatePost: (
        caption: String,
        imagesBase64: List<String>,
        videoUri: String?,
        group: SocialGroup?,
        category: String
    ) -> Unit,
    onToggleReaction: (SocialPost, String) -> Unit,
    onToggleSave: (SocialPost) -> Unit,
    onAddComment: (SocialPost, String) -> Unit,
    onShareToSection: (SocialPost, String) -> Unit,
    onShareToChat: (SocialPost, ChatThread) -> Unit,
    onDeletePost: (String) -> Unit,
    onCreateStory: (mediaType: String, text: String, bgHex: String, imageBase64: String?, videoUri: String?) -> Unit,
    onMarkStorySeen: (SocialStory) -> Unit,
    onDeleteStory: (String) -> Unit,
    onCreateGroup: (name: String, description: String, category: String) -> Unit,
    onToggleJoinGroup: (SocialGroup) -> Unit,
    onToggleFollow: (targetUid: String, targetName: String, targetHandle: String) -> Unit,
    moodAura: MoodAura = MoodAura.CLASSIC,
    moodNote: String = "",
    onSaveMoodAura: (MoodAura, String) -> Unit = { _, _ -> },
    friendNotes: List<FriendNote> = emptyList(),
    socialPages: List<SocialPage> = emptyList(),
    marketplaceItems: List<MarketplaceItem> = emptyList(),
    friendRequests: List<FriendRequest> = emptyList(),
    closeFriendsUids: List<String> = emptyList(),
    restrictedUids: List<String> = emptyList(),
    mutedUids: List<String> = emptyList(),
    offensiveKeywords: List<String> = emptyList(),
    onPublishNote: (String, String?) -> Unit = { _, _ -> },
    onCreateExtendedPost: ((String, List<String>, String?, SocialGroup?, String, PostExtendedMeta?) -> Unit)? = null,
    onEditPost: (SocialPost, String, String) -> Unit = { _, _, _ -> },
    onVotePostPoll: (SocialPost, Int) -> Unit = { _, _ -> },
    onPinPost: (SocialPost) -> Unit = {},
    onArchivePost: (SocialPost) -> Unit = {},
    onSaveToCollection: (SocialPost) -> Unit = {},
    onCreateExtendedStory: ((String, String, String, String?, String?, StoryExtendedMeta) -> Unit)? = null,
    onVoteStoryPoll: (String, Int) -> Unit = { _, _ -> },
    onSubmitStoryQa: (String, String) -> Unit = { _, _ -> },
    onSaveStoryToHighlight: (String, String, String) -> Unit = { _, _, _ -> },
    onCreatePage: (SocialPage) -> Unit = {},
    onUpdatePage: (String, (SocialPage) -> SocialPage) -> Unit = { _, _ -> },
    onAddMarketplaceItem: (MarketplaceItem) -> Unit = {},
    onContactMarketplaceSeller: (MarketplaceItem) -> Unit = {},
    onRespondFriendRequest: (String, Boolean) -> Unit = { _, _ -> },
    onToggleCloseFriend: (String) -> Unit = {},
    onToggleRestrictedUser: (String) -> Unit = {},
    onToggleMutedUser: (String) -> Unit = {}
) {
    val watsColors = LocalWatsChatColors.current
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var activeGroupFilter by remember { mutableStateOf<SocialGroup?>(null) }
    var sortTop by remember { mutableStateOf(false) }
    var showCreatePost by remember { mutableStateOf(false) }
    var showCreateStory by remember { mutableStateOf(false) }
    var showCreateGroup by remember { mutableStateOf(false) }
    var showAudioLounge by remember { mutableStateOf(false) }
    var showLiveStream by remember { mutableStateOf(false) }
    var showMoodDialog by remember { mutableStateOf(false) }
    var showPagesSheet by remember { mutableStateOf(false) }
    var showMarketplaceSheet by remember { mutableStateOf(false) }
    var showFriendRequestsSheet by remember { mutableStateOf(false) }
    var viewingStory by remember { mutableStateOf<SocialStory?>(null) }
    var editingPost by remember { mutableStateOf<SocialPost?>(null) }
    var commentingPost by remember { mutableStateOf<SocialPost?>(null) }
    var sharingPost by remember { mutableStateOf<SocialPost?>(null) }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val communityPosts = remember(allPosts, activeGroupFilter, mutedUids, sortTop) {
        val base = allPosts.filter { it.sectionType == "community" && !it.isArchived && !it.isDraft && it.authorId !in mutedUids }
            .filter { post -> activeGroupFilter == null || post.groupId == activeGroupFilter?.id }
        if (sortTop) base.sortedByDescending { it.likedBy.size + it.commentCount + it.shareCount } else base
    }
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val pendingRequestsCount = remember(friendRequests) { friendRequests.count { it.status == "pending" } }

    val myFollowingUids = remember(follows, currentUserId) {
        follows.filter { it.followerUid == currentUserId }.map { it.targetUid }.toSet()
    }
    val myFollowersUids = remember(follows, currentUserId) {
        follows.filter { it.targetUid == currentUserId }.map { it.followerUid }.toSet()
    }

    val discoverPeople = remember(contacts, allPosts, follows, currentUserId) {
        val map = linkedMapOf<String, SuggestedPerson>()
        contacts.filter { it.contactUid != currentUserId }.forEach {
            map[it.contactUid] = SuggestedPerson(it.contactUid, it.displayName, it.handle)
        }
        allPosts.filter { it.authorId != currentUserId }.forEach {
            map.putIfAbsent(it.authorId, SuggestedPerson(it.authorId, it.authorName, it.authorHandle))
        }
        follows.filter { it.followerUid == currentUserId && it.targetUid != currentUserId }.forEach {
            map.putIfAbsent(it.targetUid, SuggestedPerson(it.targetUid, it.targetName, it.targetHandle))
        }
        follows.filter { it.targetUid == currentUserId && it.followerUid != currentUserId }.forEach {
            map.putIfAbsent(it.followerUid, SuggestedPerson(it.followerUid, it.followerName, it.followerName.lowercase()))
        }
        map.values.toList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("social_community_screen")
    ) {
        Surface(
            color = watsColors.topBarContainer,
            tonalElevation = 0.dp
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column {
                        Text(
                            text = "المجتمع والتواصل",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "منشورات، صفحات، متجر، قصص، وأصدقاء",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            if (selectedSubTab == 1) showCreateGroup = true else showCreatePost = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("community_primary_action_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (selectedSubTab == 1) "مجموعة" else "منشور")
                    }
                }

                TabRow(
                    selectedTabIndex = selectedSubTab,
                    containerColor = watsColors.topBarContainer
                ) {
                    Tab(
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        text = { Text("المنشورات") },
                        modifier = Modifier.testTag("community_tab_feed")
                    )
                    Tab(
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        text = { Text("المجموعات (${groups.size})") },
                        modifier = Modifier.testTag("community_tab_groups")
                    )
                    Tab(
                        selected = selectedSubTab == 2,
                        onClick = { selectedSubTab = 2 },
                        text = { Text("الأصدقاء") },
                        modifier = Modifier.testTag("community_tab_friends")
                    )
                }
            }
        }

        when (selectedSubTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "stories_strip") {
                        SocialStoriesStrip(
                            currentUserId = currentUserId,
                            userProfile = userProfile,
                            stories = stories,
                            onCreateStory = { showCreateStory = true },
                            onOpenStory = { st ->
                                onMarkStorySeen(st)
                                viewingStory = st
                            }
                        )
                    }

                    item(key = "friend_notes_strip") {
                        FriendNotesStrip(
                            notes = friendNotes,
                            onPublishNote = onPublishNote
                        )
                    }

                    item(key = "community_hub_pills") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = { showPagesSheet = true },
                                label = { Text("الصفحات (${socialPages.size})") },
                                leadingIcon = { Icon(Icons.Filled.Pages, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("open_pages_directory_chip")
                            )
                            AssistChip(
                                onClick = { showMarketplaceSheet = true },
                                label = { Text("المتجر والوظائف") },
                                leadingIcon = { Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("open_marketplace_chip")
                            )
                            AssistChip(
                                onClick = { showFriendRequestsSheet = true },
                                label = { Text("طلبات الصداقة ($pendingRequestsCount)") },
                                leadingIcon = { Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("open_friend_requests_chip")
                            )
                            AssistChip(
                                onClick = { showLiveStream = true },
                                label = { Text("بث مباشر") },
                                leadingIcon = { Icon(Icons.Filled.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("open_community_live_chip")
                            )
                            FilterChip(
                                selected = sortTop,
                                onClick = { sortTop = !sortTop },
                                label = { Text(if (sortTop) "الأكثر تفاعلاً 🔥" else "الأحدث 🕒") }
                            )
                        }
                    }

                    item(key = "signature_lounge_strip") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Card(
                                onClick = { showAudioLounge = true },
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B162C)),
                                border = BorderStroke(1.dp, Color(0xFF1D4ED8)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_audio_lounge_card")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF1D4ED8)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.GraphicEq, contentDescription = "المسرح الصوتي", tint = Color.White)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "المسرح الصوتي المباشر • Live",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "انضم للنقاشات الصوتية الحية وأرسل تفاعلاتك الفورية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF93C5FD)
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF38BDF8)) {
                                        Text(
                                            text = "دخول",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF060D1E),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            MoodAuraBadge(
                                aura = moodAura,
                                moodNote = moodNote,
                                onClick = { showMoodDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item(key = "quick_composer") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { showCreatePost = true }
                                .testTag("community_quick_compose_card"),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, watsColors.divider)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                UserAvatar(
                                    name = userProfile?.displayName ?: "أنا",
                                    photoBase64 = userProfile?.photoBase64,
                                    size = 42.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "شارك فكرة، استطلاعاً، خلفية ملونة، أو لوحة رسم…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (activeGroupFilter != null) {
                        item(key = "group_filter_chip") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                FilterChip(
                                    selected = true,
                                    onClick = { activeGroupFilter = null },
                                    label = { Text("مجموعة: ${activeGroupFilter!!.name}") },
                                    trailingIcon = {
                                        Icon(Icons.Filled.Close, contentDescription = "إزالة الفلتر", modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                        }
                    }

                    if (communityPosts.isEmpty()) {
                        item(key = "empty_feed") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, watsColors.divider)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(28.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.primary,
                                                        MaterialTheme.colorScheme.secondary
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Public,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "مساحة المجتمع بانتظار أول منشور",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "انشر أفكارك وصورك أو انشئ مجموعة ليتفاعل معها الأصدقاء والمتابعون.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(onClick = { showCreatePost = true }) {
                                        Text("إنشاء أول منشور")
                                    }
                                }
                            }
                        }
                    } else {
                        items(communityPosts, key = { it.id }) { post ->
                            SocialPostCard(
                                post = post,
                                currentUserId = currentUserId,
                                onToggleReaction = onToggleReaction,
                                onOpenComments = { commentingPost = it },
                                onOpenShare = { sharingPost = it },
                                onToggleSave = onToggleSave,
                                onDeletePost = onDeletePost,
                                onVotePoll = onVotePostPoll,
                                onEditPost = { editingPost = it },
                                onPinPost = onPinPost,
                                onArchivePost = onArchivePost,
                                onSaveToCollection = onSaveToCollection,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "create_group_banner") {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "مجموعات الاهتمام المشترك",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "أنشئ مجموعة لنشر المقالات والصور والمناقشات",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Button(
                                    onClick = { showCreateGroup = true },
                                    modifier = Modifier.testTag("open_create_group_dialog_button")
                                ) {
                                    Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    if (groups.isEmpty()) {
                        item {
                            Text(
                                text = "لا توجد مجموعات بعد — أنشئ أول مجموعة الآن!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(groups, key = { it.id }) { group ->
                            val isMember = currentUserId in group.memberUids
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, watsColors.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("social_group_card_${group.id}")
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Groups,
                                                contentDescription = group.name,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = group.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${group.category} • ${group.memberCount} عضو",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isMember) {
                                            OutlinedButton(
                                                onClick = { onToggleJoinGroup(group) },
                                                modifier = Modifier.testTag("toggle_join_group_${group.id}")
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("منضم")
                                            }
                                        } else {
                                            Button(
                                                onClick = { onToggleJoinGroup(group) },
                                                modifier = Modifier.testTag("toggle_join_group_${group.id}")
                                            ) {
                                                Text("انضمام")
                                            }
                                        }
                                    }
                                    if (group.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = group.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = {
                                            activeGroupFilter = group
                                            selectedSubTab = 0
                                        }) {
                                            Text("عرض منشورات المجموعة")
                                        }
                                        TextButton(onClick = {
                                            activeGroupFilter = group
                                            showCreatePost = true
                                        }) {
                                            Text("نشر في المجموعة")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "follow_stats_banner") {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${myFollowersUids.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                        Text("المتابِعون", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${myFollowingUids.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                        Text("تُتابعهم", style = MaterialTheme.typography.labelMedium)
                                    }
                                    val mutualCount = myFollowingUids.intersect(myFollowersUids).size
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$mutualCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                        Text("أصدقاء", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                TextButton(
                                    onClick = { showFriendRequestsSheet = true },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text("إدارة طلبات الصداقة والأصدقاء المقربين ($pendingRequestsCount)")
                                }
                            }
                        }
                    }

                    if (discoverPeople.isEmpty()) {
                        item {
                            Text(
                                text = "أضف جهات اتصال في قسم الدردشة لتظهر هنا كأصدقاء ومتابعين.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        items(discoverPeople, key = { it.uid }) { person ->
                            val isFollowing = person.uid in myFollowingUids
                            val isMutual = isFollowing && (person.uid in myFollowersUids)
                            val isClose = person.uid in closeFriendsUids
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, watsColors.divider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    UserAvatar(name = person.name, size = 46.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isClose) "${person.name} ⭐" else person.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = buildString {
                                                if (person.handle.isNotBlank()) append("@${person.handle}")
                                                if (isMutual) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append("صديق متبادل")
                                                }
                                            }.ifBlank { "مستخدم مدار" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isFollowing) {
                                        OutlinedButton(
                                            onClick = { onToggleFollow(person.uid, person.name, person.handle) },
                                            modifier = Modifier.testTag("follow_button_${person.uid}")
                                        ) {
                                            Text("تُتابعه")
                                        }
                                    } else {
                                        Button(
                                            onClick = { onToggleFollow(person.uid, person.name, person.handle) },
                                            modifier = Modifier.testTag("follow_button_${person.uid}")
                                        ) {
                                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("متابعة")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePost) {
        CreateSocialPostDialog(
            sectionType = "community",
            groups = groups,
            defaultGroup = activeGroupFilter,
            onDismiss = { showCreatePost = false },
            onPublishExtended = { caption, images, videoUri, _, group, category, meta ->
                if (onCreateExtendedPost != null) {
                    onCreateExtendedPost(caption, images, videoUri, group, category, meta)
                } else {
                    onCreatePost(caption, images, videoUri, group, category)
                }
                showCreatePost = false
            }
        )
    }

    if (showCreateStory) {
        ExtendedStoryComposerDialog(
            onDismiss = { showCreateStory = false },
            onCreateStory = { mediaType, text, bgHex, img, vid, meta ->
                if (onCreateExtendedStory != null) {
                    onCreateExtendedStory(mediaType, text, bgHex, img, vid, meta)
                } else {
                    onCreateStory(mediaType, text, bgHex, img, vid)
                }
                showCreateStory = false
            }
        )
    }

    if (showCreateGroup) {
        var groupName by remember { mutableStateOf("") }
        var groupDesc by remember { mutableStateOf("") }
        var groupCat by remember { mutableStateOf("تقنية") }
        AlertDialog(
            onDismissRequest = { showCreateGroup = false },
            title = { Text("إنشاء مجموعة اجتماعية", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("اسم المجموعة") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_group_name_input")
                    )
                    OutlinedTextField(
                        value = groupDesc,
                        onValueChange = { groupDesc = it },
                        label = { Text("وصف المجموعة") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groupCat,
                        onValueChange = { groupCat = it },
                        label = { Text("التصنيف") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (groupName.isNotBlank()) {
                            onCreateGroup(groupName, groupDesc, groupCat)
                            showCreateGroup = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_group_button")
                ) {
                    Text("إنشاء")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroup = false }) { Text("إلغاء") }
            }
        )
    }

    viewingStory?.let { st ->
        EnhancedStoryViewerDialog(
            story = st,
            currentUserId = currentUserId,
            onDelete = onDeleteStory,
            onSaveToHighlight = onSaveStoryToHighlight,
            onVotePoll = onVoteStoryPoll,
            onSubmitQaAnswer = onSubmitStoryQa,
            onDismiss = { viewingStory = null }
        )
    }

    editingPost?.let { target ->
        EditSocialPostDialog(
            post = target,
            onDismiss = { editingPost = null },
            onSave = { newCaption, newCategory ->
                onEditPost(target, newCaption, newCategory)
                editingPost = null
            }
        )
    }

    commentingPost?.let { post ->
        SocialCommentsSheet(
            post = post,
            commentsFlow = observeComments(post.id),
            currentUserProfile = userProfile,
            offensiveKeywords = offensiveKeywords,
            onAddComment = { txt -> onAddComment(post, txt) },
            onDismiss = { commentingPost = null }
        )
    }

    sharingPost?.let { post ->
        CrossSectionShareSheet(
            post = post,
            currentUserId = currentUserId,
            chats = availableChats,
            onShareToSection = { targetSection ->
                onShareToSection(post, targetSection)
                sharingPost = null
            },
            onShareAsStory = {
                onCreateStory(
                    if (!post.videoUri.isNullOrBlank()) "video" else if (post.mediaImagesBase64.isNotEmpty()) "image" else "text",
                    post.caption.ifBlank { "مشاركة من ${post.authorName}" },
                    "#0B2559",
                    post.mediaImagesBase64.firstOrNull(),
                    post.videoUri
                )
                sharingPost = null
            },
            onShareToChat = { chat ->
                onShareToChat(post, chat)
                sharingPost = null
            },
            onDismiss = { sharingPost = null }
        )
    }

    if (showAudioLounge) {
        LiveAudioLoungeDialog(
            userProfile = userProfile,
            participantNames = contacts.map { it.displayName },
            onPublishInvitePost = { topic ->
                onCreatePost(
                    "🎙️ انضموا إليّ الآن في المسرح الصوتي المباشر على مدار!\nالموضوع: $topic",
                    emptyList(),
                    null,
                    activeGroupFilter,
                    "إبداع"
                )
                showAudioLounge = false
            },
            onDismiss = { showAudioLounge = false }
        )
    }

    if (showLiveStream) {
        LiveStreamDialog(
            userProfile = userProfile,
            onPublishSummary = { summary ->
                onCreatePost(summary, emptyList(), null, activeGroupFilter, "فيديو")
                showLiveStream = false
            },
            onDismiss = { showLiveStream = false }
        )
    }

    if (showPagesSheet) {
        PagesDirectorySheet(
            currentUserId = currentUserId,
            pages = socialPages,
            onCreatePage = onCreatePage,
            onUpdatePage = onUpdatePage,
            onDismiss = { showPagesSheet = false }
        )
    }

    if (showMarketplaceSheet) {
        MarketplaceSheet(
            userProfile = userProfile,
            itemsList = marketplaceItems,
            onAddItem = onAddMarketplaceItem,
            onContactSeller = { item ->
                showMarketplaceSheet = false
                onContactMarketplaceSeller(item)
            },
            onDismiss = { showMarketplaceSheet = false }
        )
    }

    if (showFriendRequestsSheet) {
        FriendRequestsAndSuggestionsSheet(
            requests = friendRequests,
            closeFriendsUids = closeFriendsUids,
            restrictedUids = restrictedUids,
            mutedUids = mutedUids,
            onRespondRequest = onRespondFriendRequest,
            onToggleCloseFriend = onToggleCloseFriend,
            onToggleRestricted = onToggleRestrictedUser,
            onToggleMuted = onToggleMutedUser,
            onDismiss = { showFriendRequestsSheet = false }
        )
    }

    if (showMoodDialog) {
        MoodAuraSelectorDialog(
            currentAura = moodAura,
            currentNote = moodNote,
            onDismiss = { showMoodDialog = false },
            onSave = { newAura, newNote ->
                onSaveMoodAura(newAura, newNote)
                showMoodDialog = false
            }
        )
    }
}
