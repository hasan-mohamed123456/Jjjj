package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.ChatThread
import com.example.data.model.MadarUtilities
import com.example.data.model.MarketplaceItem
import com.example.data.model.SocialComment
import com.example.data.model.SocialFollow
import com.example.data.model.SocialGroup
import com.example.data.model.SocialPage
import com.example.data.model.SocialPost
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.CrossSectionShareSheet
import com.example.ui.components.SocialCategories
import com.example.ui.components.SocialCommentsSheet
import com.example.ui.components.SocialPostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.decodeBase64ToBitmap
import com.example.ui.theme.LocalWatsChatColors
import kotlinx.coroutines.flow.Flow

@Composable
fun ExploreScreen(
    currentUserId: String,
    userProfile: UserProfile?,
    postsState: UiState<List<SocialPost>>,
    groupsState: UiState<List<SocialGroup>>,
    followsState: UiState<List<SocialFollow>>,
    availableChats: List<ChatThread>,
    observeComments: (String) -> Flow<List<SocialComment>>,
    onToggleReaction: (SocialPost, String) -> Unit,
    onToggleSave: (SocialPost) -> Unit,
    onAddComment: (SocialPost, String) -> Unit,
    onShareToSection: (SocialPost, String) -> Unit,
    onShareAsStory: (SocialPost) -> Unit,
    onShareToChat: (SocialPost, ChatThread) -> Unit,
    onDeletePost: (String) -> Unit,
    onToggleJoinGroup: (SocialGroup) -> Unit,
    onToggleFollow: (targetUid: String, targetName: String, targetHandle: String) -> Unit,
    onOpenReels: () -> Unit,
    socialPages: List<SocialPage> = emptyList(),
    marketplaceItems: List<MarketplaceItem> = emptyList(),
    offensiveKeywords: List<String> = emptyList()
) {
    val watsColors = LocalWatsChatColors.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var selectedHashtag by remember { mutableStateOf<String?>(null) }
    var inspectingPost by remember { mutableStateOf<SocialPost?>(null) }
    var commentingPost by remember { mutableStateOf<SocialPost?>(null) }
    var sharingPost by remember { mutableStateOf<SocialPost?>(null) }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val myFollowingUids = remember(follows, currentUserId) {
        follows.filter { it.followerUid == currentUserId }.map { it.targetUid }.toSet()
    }

    val trendingHashtags = remember(allPosts) {
        allPosts.flatMap { MadarUtilities.extractHashtags(it.caption) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(8)
    }

    val filteredPosts = remember(allPosts, query, selectedCategory, selectedHashtag) {
        val q = query.trim().lowercase()
        allPosts.filter { post ->
            val visible = !post.isArchived && !post.isDraft
            val catOk = selectedCategory == "الكل" || post.categoryTag == selectedCategory
            val tagOk = selectedHashtag == null || selectedHashtag!! in MadarUtilities.extractHashtags(post.caption)
            val qOk = q.isEmpty() ||
                post.caption.lowercase().contains(q) ||
                post.authorName.lowercase().contains(q) ||
                post.categoryTag.lowercase().contains(q) ||
                (post.groupName?.lowercase()?.contains(q) == true)
            visible && catOk && tagOk && qOk
        }.sortedByDescending {
            it.likedBy.size + it.commentCount + it.shareCount
        }
    }

    val trendingReels = remember(allPosts) { allPosts.filter { it.sectionType == "reel" && !it.isArchived }.take(8) }
    val suggestedCreators = remember(allPosts, currentUserId) {
        allPosts.filter { it.authorId != currentUserId }
            .distinctBy { it.authorId }
            .take(8)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("explore_screen")
    ) {
        Surface(color = watsColors.topBarContainer, tonalElevation = 0.dp) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "استكشاف مدار",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث في المنشورات، الصور، #الوسوم، أو المجموعات…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("الكل") + SocialCategories).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("explore_category_$cat")
                        )
                    }
                }
                if (trendingHashtags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        trendingHashtags.forEach { tag ->
                            FilterChip(
                                selected = selectedHashtag == tag,
                                onClick = { selectedHashtag = if (selectedHashtag == tag) null else tag },
                                label = { Text(tag) },
                                leadingIcon = { Icon(Icons.Filled.Tag, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                modifier = Modifier.testTag("explore_hashtag_$tag")
                            )
                        }
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (trendingReels.isNotEmpty() && query.isBlank()) {
                item(span = { GridItemSpan(2) }) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "ريلز رائجة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "مشاهدة الكل",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenReels)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(trendingReels, key = { it.id }) { reel ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFF0B1938),
                                    modifier = Modifier
                                        .width(126.dp)
                                        .height(174.dp)
                                        .clickable { inspectingPost = reel }
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayCircle,
                                            contentDescription = "ريل",
                                            tint = Color(0xFF38BDF8),
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(38.dp)
                                        )
                                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                            Text(
                                                text = reel.authorName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = reel.caption.ifBlank { "ريل قصير" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF93C5FD),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if ((socialPages.isNotEmpty() || marketplaceItems.isNotEmpty()) && query.isBlank()) {
                item(span = { GridItemSpan(2) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "أبرز الصفحات وعروض المتجر",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(socialPages.take(4), key = { "pg_${it.id}" }) { pg ->
                                AssistChip(
                                    onClick = { query = pg.name },
                                    label = { Text("📄 ${pg.name} • ★${pg.ratingAvg}") }
                                )
                            }
                            items(marketplaceItems.take(4), key = { "mk_${it.id}" }) { mk ->
                                AssistChip(
                                    onClick = { query = mk.title },
                                    label = { Text("🛍️ ${mk.title} (${mk.priceLabel})") }
                                )
                            }
                        }
                    }
                }
            }

            if (suggestedCreators.isNotEmpty() || groups.isNotEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "مبدعون ومجموعات مقترحة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(suggestedCreators, key = { it.authorId }) { creator ->
                                val following = creator.authorId in myFollowingUids
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, watsColors.divider),
                                    modifier = Modifier.width(160.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        UserAvatar(name = creator.authorName, size = 44.dp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = creator.authorName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        if (following) {
                                            OutlinedButton(
                                                onClick = { onToggleFollow(creator.authorId, creator.authorName, creator.authorHandle) }
                                            ) { Text("تُتابعه") }
                                        } else {
                                            Button(
                                                onClick = { onToggleFollow(creator.authorId, creator.authorName, creator.authorHandle) }
                                            ) { Text("متابعة") }
                                        }
                                    }
                                }
                            }
                            items(groups.take(5), key = { it.id }) { grp ->
                                val joined = currentUserId in grp.memberUids
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, watsColors.divider),
                                    modifier = Modifier.width(180.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = grp.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${grp.memberCount} عضو",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        if (joined) {
                                            OutlinedButton(onClick = { onToggleJoinGroup(grp) }) { Text("منضم") }
                                        } else {
                                            Button(onClick = { onToggleJoinGroup(grp) }) { Text("انضمام") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (filteredPosts.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "لا توجد منشورات مطابقة للاستكشاف حالياً",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "انشر في أقسام المجتمع أو الصور أو الريلز لتظهر هنا فوراً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                item(span = { GridItemSpan(2) }) {
                    Text(
                        text = "اكتشف المحتوى (${filteredPosts.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(filteredPosts, key = { it.id }) { post ->
                    val bmp = remember(post.mediaImagesBase64.firstOrNull()) {
                        post.mediaImagesBase64.firstOrNull()?.let { decodeBase64ToBitmap(it) }
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, watsColors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(185.dp)
                            .clickable { inspectingPost = post }
                            .testTag("explore_post_card_${post.id}")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = post.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primaryContainer,
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                )
                                            )
                                        )
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = post.caption.ifBlank { "محتوى مرئي" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.align(Alignment.CenterStart)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                                color = Color(0xFF060D1E).copy(alpha = 0.78f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = post.authorName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "❤️ ${post.likedBy.size}",
                                        color = Color(0xFF38BDF8),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingPost?.let { post ->
        Dialog(onDismissRequest = { inspectingPost = null }) {
            SocialPostCard(
                post = post,
                currentUserId = currentUserId,
                onToggleReaction = onToggleReaction,
                onOpenComments = {
                    inspectingPost = null
                    commentingPost = it
                },
                onOpenShare = {
                    inspectingPost = null
                    sharingPost = it
                },
                onToggleSave = onToggleSave,
                onDeletePost = {
                    onDeletePost(it)
                    inspectingPost = null
                }
            )
        }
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
}
