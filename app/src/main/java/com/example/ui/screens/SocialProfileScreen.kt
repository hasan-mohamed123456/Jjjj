package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatThread
import com.example.data.model.DeletedPostBackup
import com.example.data.model.MoodAura
import com.example.data.model.SavedCollection
import com.example.data.model.SocialComment
import com.example.data.model.SocialFollow
import com.example.data.model.SocialGroup
import com.example.data.model.SocialPost
import com.example.data.model.SocialStory
import com.example.data.model.StoryHighlight
import com.example.data.model.TimeCapsuleEntry
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserProfileExtras
import com.example.ui.components.CreateSocialPostDialog
import com.example.ui.components.CrossSectionShareSheet
import com.example.ui.components.EditSocialPostDialog
import com.example.ui.components.EnhancedStoryViewerDialog
import com.example.ui.components.MadarDigitalPassDialog
import com.example.ui.components.MoodAuraBadge
import com.example.ui.components.MoodAuraSelectorDialog
import com.example.ui.components.SocialCommentsSheet
import com.example.ui.components.SocialPostCard
import com.example.ui.components.TimeCapsuleSheet
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalWatsChatColors
import kotlinx.coroutines.flow.Flow

@Composable
fun SocialProfileScreen(
    currentUserId: String,
    userProfile: UserProfile?,
    postsState: UiState<List<SocialPost>>,
    groupsState: UiState<List<SocialGroup>>,
    followsState: UiState<List<SocialFollow>>,
    availableChats: List<ChatThread>,
    observeComments: (String) -> Flow<List<SocialComment>>,
    onCreatePost: (
        sectionType: String,
        caption: String,
        imagesBase64: List<String>,
        videoUri: String?,
        audioTitle: String?,
        group: SocialGroup?,
        category: String
    ) -> Unit,
    onToggleReaction: (SocialPost, String) -> Unit,
    onToggleSave: (SocialPost) -> Unit,
    onAddComment: (SocialPost, String) -> Unit,
    onShareToSection: (SocialPost, String) -> Unit,
    onShareAsStory: (SocialPost) -> Unit,
    onShareToChat: (SocialPost, ChatThread) -> Unit,
    onDeletePost: (String) -> Unit,
    onOpenSettings: () -> Unit,
    moodAura: MoodAura = MoodAura.CLASSIC,
    moodNote: String = "",
    timeCapsules: List<TimeCapsuleEntry> = emptyList(),
    onSaveMoodAura: (MoodAura, String) -> Unit = { _, _ -> },
    onCreateTimeCapsule: (String, String, Long, String) -> Unit = { _, _, _, _ -> },
    onDeleteTimeCapsule: (String) -> Unit = {},
    onCopyHandle: (String) -> Unit = {},
    userProfileExtras: UserProfileExtras = UserProfileExtras(),
    storyHighlights: List<StoryHighlight> = emptyList(),
    savedCollections: List<SavedCollection> = emptyList(),
    recentlyDeletedPosts: List<DeletedPostBackup> = emptyList(),
    allStories: List<SocialStory> = emptyList(),
    offensiveKeywords: List<String> = emptyList(),
    onUpdateProfileExtras: ((UserProfileExtras) -> UserProfileExtras) -> Unit = {},
    onEditPost: (SocialPost, String, String) -> Unit = { _, _, _ -> },
    onRestoreDeletedPost: (DeletedPostBackup) -> Unit = {},
    onSaveToCollection: (String, String) -> Unit = { _, _ -> },
    onPinPost: (SocialPost) -> Unit = {},
    onArchivePost: (SocialPost) -> Unit = {},
    onVotePostPoll: (SocialPost, Int) -> Unit = { _, _ -> }
) {
    val watsColors = LocalWatsChatColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var composeSection by remember { mutableStateOf<String?>(null) }
    var editingPost by remember { mutableStateOf<SocialPost?>(null) }
    var commentingPost by remember { mutableStateOf<SocialPost?>(null) }
    var sharingPost by remember { mutableStateOf<SocialPost?>(null) }
    var showMoodDialog by remember { mutableStateOf(false) }
    var showCapsulesSheet by remember { mutableStateOf(false) }
    var showDigitalPass by remember { mutableStateOf(false) }
    var showExtrasDialog by remember { mutableStateOf(false) }
    var showInsightsDialog by remember { mutableStateOf(false) }
    var showDeletedDialog by remember { mutableStateOf(false) }
    var showCollectionsDialog by remember { mutableStateOf(false) }
    var viewingHighlightStory by remember { mutableStateOf<SocialStory?>(null) }
    var collectionTargetPost by remember { mutableStateOf<SocialPost?>(null) }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val follows = (followsState as? UiState.Success)?.data.orEmpty()

    val myPosts = remember(allPosts, currentUserId) {
        allPosts.filter { it.authorId == currentUserId && it.sectionType == "community" && !it.isArchived }
            .sortedByDescending { it.isPinnedToProfile }
    }
    val myMedia = remember(allPosts, currentUserId) {
        allPosts.filter { it.authorId == currentUserId && it.sectionType == "media" && !it.isArchived }
    }
    val myReels = remember(allPosts, currentUserId) {
        allPosts.filter { it.authorId == currentUserId && it.sectionType == "reel" && !it.isArchived }
    }
    val mySaved = remember(allPosts, currentUserId) {
        allPosts.filter { currentUserId in it.savedBy }
    }

    val followersCount = remember(follows, currentUserId) {
        follows.count { it.targetUid == currentUserId }
    }
    val followingCount = remember(follows, currentUserId) {
        follows.count { it.followerUid == currentUserId }
    }
    val totalMyPosts = remember(allPosts, currentUserId) {
        allPosts.count { it.authorId == currentUserId }
    }

    val displayedPosts = when (selectedTab) {
        0 -> myPosts
        1 -> myMedia
        2 -> myReels
        else -> mySaved
    }

    val coverBaseColor = remember(userProfileExtras.coverColorHex) {
        try { Color(android.graphics.Color.parseColor(userProfileExtras.coverColorHex)) } catch (_: Exception) { Color(0xFF0B2559) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("social_profile_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "profile_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF060D1E),
                                    coverBaseColor,
                                    Color(0xFF1D4ED8)
                                )
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "ملفي الاجتماعي",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                if (userProfileExtras.isProfessionalAccount) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF38BDF8)) {
                                        Text(
                                            text = if (userProfileExtras.isBusinessMode) "أعمال" else "مبدع",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF060D1E),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (userProfileExtras.isPrivateAccount) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = Color.White.copy(alpha = 0.2f)) {
                                        Text("خاص 🔒", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { showExtrasDialog = true },
                                    modifier = Modifier.testTag("profile_edit_extras_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "تعديل البيانات الاحترافية", tint = Color.White)
                                }
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier.testTag("profile_open_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = "الإعدادات وإدارة الحساب",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(3.dp, Color(moodAura.accentHex), CircleShape)
                                    .padding(3.dp)
                            ) {
                                UserAvatar(
                                    name = userProfile?.displayName ?: "حسابي",
                                    photoUrl = userProfile?.photoUrl,
                                    photoBase64 = userProfile?.photoBase64,
                                    size = 68.dp
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userProfile?.displayName?.ifBlank { "مستخدم مدار" } ?: "مستخدم مدار",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (!userProfile?.handle.isNullOrBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.AlternateEmail,
                                            contentDescription = null,
                                            tint = Color(0xFF93C5FD),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = userProfile?.handle.orEmpty(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color(0xFF93C5FD)
                                        )
                                    }
                                }
                                if (!userProfile?.about.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = userProfile?.about.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (userProfileExtras.workTitle.isNotBlank() || userProfileExtras.educationTitle.isNotBlank() || userProfileExtras.profileSong.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                if (userProfileExtras.workTitle.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Work, contentDescription = null, tint = Color(0xFF93C5FD), modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(userProfileExtras.workTitle, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (userProfileExtras.educationTitle.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.School, contentDescription = null, tint = Color(0xFF93C5FD), modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(userProfileExtras.educationTitle, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (userProfileExtras.profileSong.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("أغنية الملف: ${userProfileExtras.profileSong}", color = Color(0xFFBFDBFE), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        if (userProfileExtras.bioLinks.isNotEmpty() || userProfileExtras.hobbies.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                userProfileExtras.bioLinks.forEach { link ->
                                    Surface(shape = RoundedCornerShape(10.dp), color = Color.White.copy(alpha = 0.16f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                            Icon(Icons.Filled.Link, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(link, color = Color.White, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                userProfileExtras.hobbies.forEach { hobby ->
                                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF1D4ED8).copy(alpha = 0.5f)) {
                                        Text("#$hobby", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                ProfileStatItem(count = totalMyPosts, label = "منشوراتي")
                                ProfileStatItem(count = followersCount, label = "المتابِعون")
                                ProfileStatItem(count = followingCount, label = "أُتابعهم")
                                ProfileStatItem(count = mySaved.size, label = "المحفوظات")
                            }
                        }
                    }
                }
            }

            if (storyHighlights.isNotEmpty()) {
                item(key = "story_highlights_strip") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text("أبرز القصص المثبّتة ✨", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            storyHighlights.forEach { hl ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            viewingHighlightStory = allStories.firstOrNull { it.id in hl.storyIds }
                                                ?: SocialStory(
                                                    id = hl.id,
                                                    authorId = currentUserId,
                                                    authorName = userProfile?.displayName ?: "أنا",
                                                    text = "${hl.coverEmoji} ${hl.title} (${hl.storyIds.size} قصة)"
                                                )
                                        }
                                        .padding(4.dp)
                                        .testTag("profile_highlight_${hl.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(hl.coverEmoji, style = MaterialTheme.typography.titleMedium)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(hl.title, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "signature_profile_tools") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoodAuraBadge(
                        aura = moodAura,
                        moodNote = moodNote,
                        onClick = { showMoodDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        AssistChip(
                            onClick = { showCapsulesSheet = true },
                            label = { Text("كبسولات الزمن (${timeCapsules.size})") },
                            leadingIcon = { Icon(Icons.Filled.HourglassBottom, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("open_time_capsules_button")
                        )
                        AssistChip(
                            onClick = { showDigitalPass = true },
                            label = { Text("بطاقتي الرقمية") },
                            leadingIcon = { Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("open_digital_pass_button")
                        )
                        AssistChip(
                            onClick = { showCollectionsDialog = true },
                            label = { Text("مجموعات الحفظ (${savedCollections.size})") },
                            leadingIcon = { Icon(Icons.Filled.FolderSpecial, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("open_collections_button")
                        )
                        AssistChip(
                            onClick = { showInsightsDialog = true },
                            label = { Text("التحليلات والنشاط") },
                            leadingIcon = { Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("open_insights_button")
                        )
                        AssistChip(
                            onClick = { showDeletedDialog = true },
                            label = { Text("المحذوفات (${recentlyDeletedPosts.size})") },
                            leadingIcon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("open_recently_deleted_button")
                        )
                        AssistChip(
                            onClick = { showMoodDialog = true },
                            label = { Text("تحديث المزاج") },
                            leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("open_mood_aura_button")
                        )
                    }
                }
            }

            item(key = "quick_actions") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    AssistChip(
                        onClick = { composeSection = "community" },
                        label = { Text("منشور") },
                        leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                    AssistChip(
                        onClick = { composeSection = "media" },
                        label = { Text("ألبوم") },
                        leadingIcon = { Icon(Icons.Filled.Collections, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                    AssistChip(
                        onClick = { composeSection = "reel" },
                        label = { Text("ريل") },
                        leadingIcon = { Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "profile_tabs") {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("منشورات (${myPosts.size})") },
                        modifier = Modifier.testTag("profile_tab_posts")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("ألبومات (${myMedia.size})") },
                        modifier = Modifier.testTag("profile_tab_media")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("ريلز (${myReels.size})") },
                        modifier = Modifier.testTag("profile_tab_reels")
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("محفوظة (${mySaved.size})") },
                        modifier = Modifier.testTag("profile_tab_saved")
                    )
                }
            }

            if (displayedPosts.isEmpty()) {
                item(key = "empty_profile_tab") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, watsColors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when (selectedTab) {
                                    1 -> "لم تنشر ألبومات صور بعد"
                                    2 -> "لم تنشر مقاطع ريلز بعد"
                                    3 -> "لا توجد منشورات محفوظة بعد"
                                    else -> "لم تنشر في المجتمع بعد"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "جميع منشوراتك عبر الأقسام مرتبطة بحسابك الموحد وتظهر هنا فوراً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(displayedPosts, key = { it.id }) { post ->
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
                        onSaveToCollection = { collectionTargetPost = it },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    composeSection?.let { sec ->
        CreateSocialPostDialog(
            sectionType = sec,
            groups = groups,
            onDismiss = { composeSection = null },
            onPublish = { caption, images, videoUri, audioTitle, group, category ->
                onCreatePost(sec, caption, images, videoUri, audioTitle, group, category)
                composeSection = null
            }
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

    collectionTargetPost?.let { target ->
        var colName by remember { mutableStateOf("إلهام وتصميم") }
        AlertDialog(
            onDismissRequest = { collectionTargetPost = null },
            title = { Text("حفظ في مجموعة مخصصة 📁") },
            text = {
                OutlinedTextField(value = colName, onValueChange = { colName = it }, label = { Text("اسم المجموعة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    if (colName.isNotBlank()) {
                        onSaveToCollection(colName.trim(), target.id)
                        collectionTargetPost = null
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { collectionTargetPost = null }) { Text("إلغاء") } }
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
                onShareAsStory(post)
                sharingPost = null
            },
            onShareToChat = { chat ->
                onShareToChat(post, chat)
                sharingPost = null
            },
            onDismiss = { sharingPost = null }
        )
    }

    viewingHighlightStory?.let { st ->
        EnhancedStoryViewerDialog(
            story = st,
            currentUserId = currentUserId,
            onDelete = {},
            onDismiss = { viewingHighlightStory = null }
        )
    }

    if (showExtrasDialog) {
        var work by remember(userProfileExtras) { mutableStateOf(userProfileExtras.workTitle) }
        var edu by remember(userProfileExtras) { mutableStateOf(userProfileExtras.educationTitle) }
        var song by remember(userProfileExtras) { mutableStateOf(userProfileExtras.profileSong) }
        var links by remember(userProfileExtras) { mutableStateOf(userProfileExtras.bioLinks.joinToString(", ")) }
        var hobbies by remember(userProfileExtras) { mutableStateOf(userProfileExtras.hobbies.joinToString(", ")) }
        var isPrivate by remember(userProfileExtras) { mutableStateOf(userProfileExtras.isPrivateAccount) }
        var isProf by remember(userProfileExtras) { mutableStateOf(userProfileExtras.isProfessionalAccount) }
        var isBiz by remember(userProfileExtras) { mutableStateOf(userProfileExtras.isBusinessMode) }
        var coverHex by remember(userProfileExtras) { mutableStateOf(userProfileExtras.coverColorHex) }

        AlertDialog(
            onDismissRequest = { showExtrasDialog = false },
            title = { Text("تخصيص الملف والوضع الاحترافي 🎨", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(value = work, onValueChange = { work = it }, label = { Text("العمل / المسمى الوظيفي") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("profile_work_input"))
                    OutlinedTextField(value = edu, onValueChange = { edu = it }, label = { Text("التعليم / الجامعة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = song, onValueChange = { song = it }, label = { Text("🎵 أغنية الملف الشخصي") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = links, onValueChange = { links = it }, label = { Text("روابط السيرة (افصل بفاصلة)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = hobbies, onValueChange = { hobbies = it }, label = { Text("الهوايات (افصل بفاصلة)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("#0B2559", "#1E3A8A", "#0369A1", "#312E81").forEach { hex ->
                            FilterChip(selected = coverHex == hex, onClick = { coverHex = hex }, label = { Text(if (hex == "#0B2559") "كحلي" else if (hex == "#1E3A8A") "ملكي" else if (hex == "#0369A1") "سماوي" else "بنفسجي") })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("حساب خاص 🔒")
                        Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("حساب منشئ محتوى احترافي ✨")
                        Switch(checked = isProf, onCheckedChange = { isProf = it }, modifier = Modifier.testTag("profile_pro_switch"))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("وضع الأعمال التجارية 💼")
                        Switch(checked = isBiz, onCheckedChange = { isBiz = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfileExtras { cur ->
                            cur.copy(
                                workTitle = work.trim(),
                                educationTitle = edu.trim(),
                                profileSong = song.trim(),
                                bioLinks = links.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() },
                                hobbies = hobbies.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() },
                                isPrivateAccount = isPrivate,
                                isProfessionalAccount = isProf,
                                isBusinessMode = isBiz,
                                coverColorHex = coverHex
                            )
                        }
                        showExtrasDialog = false
                    },
                    modifier = Modifier.testTag("save_profile_extras_btn")
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showExtrasDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showInsightsDialog) {
        val myAll = allPosts.filter { it.authorId == currentUserId }
        val totalLikes = myAll.sumOf { it.likedBy.size }
        val totalComments = myAll.sumOf { it.commentCount }
        val totalShares = myAll.sumOf { it.shareCount }
        val reachEstimate = (myAll.size * 120) + (totalLikes * 9) + (followersCount * 15)
        AlertDialog(
            onDismissRequest = { showInsightsDialog = false },
            title = { Text("إحصائيات الحساب وسجل النشاط 📊", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إجمالي الوصول التقديري: $reachEstimate مشاهدة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("• عدد المنشورات الكلي: ${myAll.size}")
                    Text("• إجمالي التفاعلات والإعجابات: $totalLikes")
                    Text("• إجمالي التعليقات المستلمة: $totalComments")
                    Text("• إجمالي المشاركات: $totalShares")
                    Text("• عدد المتابعين: $followersCount • تتابعهم: $followingCount")
                }
            },
            confirmButton = { Button(onClick = { showInsightsDialog = false }) { Text("حسناً") } }
        )
    }

    if (showDeletedDialog) {
        AlertDialog(
            onDismissRequest = { showDeletedDialog = false },
            title = { Text("المحذوفات مؤخراً ♻️", fontWeight = FontWeight.Bold) },
            text = {
                if (recentlyDeletedPosts.isEmpty()) {
                    Text("لا توجد منشورات محذوفة لاستعادتها.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentlyDeletedPosts.forEach { backup ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(backup.caption.ifBlank { "منشور ${backup.sectionType}" }, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                                        Text("#${backup.categoryTag}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(
                                        onClick = { onRestoreDeletedPost(backup) },
                                        modifier = Modifier.testTag("restore_deleted_${backup.id}")
                                    ) {
                                        Icon(Icons.Filled.Restore, contentDescription = "استعادة المنشور", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { showDeletedDialog = false }) { Text("إغلاق") } }
        )
    }

    if (showCollectionsDialog) {
        AlertDialog(
            onDismissRequest = { showCollectionsDialog = false },
            title = { Text("مجموعات الحفظ المخصصة 📁", fontWeight = FontWeight.Bold) },
            text = {
                if (savedCollections.isEmpty()) {
                    Text("استخدم خيار \"حفظ في مجموعة مخصصة\" من قائمة أي منشور لتنظيم محفوظاتك هنا.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        savedCollections.forEach { col ->
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Text(col.name, fontWeight = FontWeight.Bold)
                                    Text("${col.postIds.size} عنصر", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { showCollectionsDialog = false }) { Text("إغلاق") } }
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

    if (showCapsulesSheet) {
        TimeCapsuleSheet(
            capsules = timeCapsules,
            onCreateCapsule = onCreateTimeCapsule,
            onDeleteCapsule = onDeleteTimeCapsule,
            onShareUnlockedToCommunity = { capsule ->
                onCreatePost(
                    "community",
                    "⏳ فُتحت كبسولة الزمن الخاصة بي: ${capsule.title}\n\n${capsule.secretText}",
                    emptyList(),
                    null,
                    null,
                    null,
                    "إبداع"
                )
                showCapsulesSheet = false
            },
            onDismiss = { showCapsulesSheet = false }
        )
    }

    if (showDigitalPass) {
        MadarDigitalPassDialog(
            userProfile = userProfile,
            moodAura = moodAura,
            postsCount = totalMyPosts,
            followersCount = followersCount,
            onCopyHandle = onCopyHandle,
            onShareCardToCommunity = { rankLabel ->
                val handle = userProfile?.handle?.ifBlank { "madar_member" } ?: "madar_member"
                onCreatePost(
                    "community",
                    "🪪 بطاقتي الرقمية في منصة مدار\nالرتبة: $rankLabel\nالحالة الآن: ${moodAura.emoji} ${moodAura.labelAr}\nتواصلوا معي عبر @$handle ✨",
                    emptyList(),
                    null,
                    null,
                    null,
                    "عام"
                )
                showDigitalPass = false
            },
            onDismiss = { showDigitalPass = false }
        )
    }
}

@Composable
private fun ProfileStatItem(count: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFBFDBFE)
        )
    }
}
