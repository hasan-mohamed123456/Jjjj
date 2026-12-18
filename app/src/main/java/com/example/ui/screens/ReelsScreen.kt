package com.example.ui.screens

import android.net.Uri
import android.os.Build
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ChatThread
import com.example.data.model.SocialComment
import com.example.data.model.SocialPost
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.CreateSocialPostDialog
import com.example.ui.components.CrossSectionShareSheet
import com.example.ui.components.LiveStreamDialog
import com.example.ui.components.ReelsStudioSheet
import com.example.ui.components.SocialCommentsSheet
import com.example.ui.components.UserAvatar
import kotlinx.coroutines.flow.Flow

@Composable
fun ReelsScreen(
    currentUserId: String,
    userProfile: UserProfile?,
    postsState: UiState<List<SocialPost>>,
    availableChats: List<ChatThread>,
    observeComments: (String) -> Flow<List<SocialComment>>,
    onCreateReel: (caption: String, videoUri: String?, audioTitle: String?, category: String) -> Unit,
    onToggleReaction: (SocialPost, String) -> Unit,
    onToggleSave: (SocialPost) -> Unit,
    onAddComment: (SocialPost, String) -> Unit,
    onShareToSection: (SocialPost, String) -> Unit,
    onShareAsStory: (SocialPost) -> Unit,
    onShareToChat: (SocialPost, ChatThread) -> Unit,
    onDeleteReel: (String) -> Unit,
    offensiveKeywords: List<String> = emptyList()
) {
    var showCreateReel by remember { mutableStateOf(false) }
    var showStudioSheet by remember { mutableStateOf(false) }
    var showLiveStream by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var commentingPost by remember { mutableStateOf<SocialPost?>(null) }
    var sharingPost by remember { mutableStateOf<SocialPost?>(null) }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val reels = remember(allPosts) {
        allPosts.filter { it.sectionType == "reel" && !it.isArchived && !it.isDraft }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF040A1A), Color(0xFF0B1938), Color(0xFF060D1E))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("reels_screen")
    ) {
        if (reels.isEmpty()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1D4ED8).copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.VideoLibrary,
                        contentDescription = null,
                        tint = Color(0xFF569BFF),
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "قسم الريلز والفيديوهات القصيرة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "أنشئ أول مقطع قصير مع عنوان موسيقي أو استخدم قوالب الاستوديو الجاهزة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF93A8D1)
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { showCreateReel = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1D4ED8),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("reels_empty_create_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إنشاء ريل")
                    }
                    OutlinedButton(
                        onClick = { showStudioSheet = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("reels_empty_studio_button")
                    ) {
                        Text("القوالب والاستوديو", color = Color(0xFF93C5FD))
                    }
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { reels.size })
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val reel = reels[page]
                val liked = currentUserId in reel.likedBy
                val saved = currentUserId in reel.savedBy
                val likeCount = reel.reactionCounts.values.sum().coerceAtLeast(reel.likedBy.size.toLong())

                Box(modifier = Modifier.fillMaxSize()) {
                    if (!reel.videoUri.isNullOrBlank() && Build.FINGERPRINT != "robolectric") {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoURI(Uri.parse(reel.videoUri))
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFF14357A), Color(0xFF060D1E))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "تشغيل الريل",
                                        tint = Color.White,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "السرعة ${playbackSpeed}x • مقطع تفاعلي",
                                    color = Color(0xFF93C5FD),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xFF040A1A).copy(alpha = 0.92f))
                                )
                            )
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 28.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { onToggleReaction(reel, "❤️") },
                                modifier = Modifier.testTag("reel_like_${reel.id}")
                            ) {
                                Icon(
                                    imageVector = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "إعجاب بالريل",
                                    tint = if (liked) Color(0xFF38BDF8) else Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text("$likeCount", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { commentingPost = reel },
                                modifier = Modifier.testTag("reel_comment_${reel.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChatBubbleOutline,
                                    contentDescription = "التعليقات",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text("${reel.commentCount}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }

                        IconButton(
                            onClick = { onToggleSave(reel) },
                            modifier = Modifier.testTag("reel_save_${reel.id}")
                        ) {
                            Icon(
                                imageVector = if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "حفظ الريل",
                                tint = if (saved) Color(0xFF38BDF8) else Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { sharingPost = reel },
                                modifier = Modifier.testTag("reel_share_${reel.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "مشاركة الريل",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text("${reel.shareCount}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }

                        if (reel.authorId == currentUserId) {
                            IconButton(onClick = { onDeleteReel(reel.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "حذف الريل",
                                    tint = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, end = 84.dp, bottom = 28.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(
                                name = reel.authorName,
                                photoBase64 = reel.authorPhotoBase64,
                                size = 40.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = reel.authorName,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                if (reel.authorHandle.isNotBlank()) {
                                    Text(
                                        text = "@${reel.authorHandle}",
                                        color = Color(0xFF93C5FD),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                        if (reel.caption.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = reel.caption,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = reel.reelAudioTitle ?: "صوت أصلي • مدار #${reel.categoryTag}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "الريلز",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showLiveStream = true },
                    modifier = Modifier.testTag("reels_live_button")
                ) {
                    Icon(Icons.Filled.LiveTv, contentDescription = "بث مباشر", tint = Color(0xFF38BDF8))
                }
                IconButton(
                    onClick = { showStudioSheet = true },
                    modifier = Modifier.testTag("reels_studio_button")
                ) {
                    Icon(Icons.Filled.AutoFixHigh, contentDescription = "استوديو الريلز", tint = Color.White)
                }
                Button(
                    onClick = { showCreateReel = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1D4ED8),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("reels_create_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("نشر ريل")
                }
            }
        }
    }

    if (showCreateReel) {
        CreateSocialPostDialog(
            sectionType = "reel",
            groups = emptyList(),
            onDismiss = { showCreateReel = false },
            onPublish = { caption, _, videoUri, audioTitle, _, category ->
                onCreateReel(caption, videoUri, audioTitle, category)
                showCreateReel = false
            }
        )
    }

    if (showStudioSheet) {
        ReelsStudioSheet(
            reels = reels,
            selectedSpeed = playbackSpeed,
            onSelectSpeed = { playbackSpeed = it },
            onApplyTemplate = { caption, audioTitle, category ->
                onCreateReel(caption, null, audioTitle, category)
                showStudioSheet = false
            },
            onLaunchLive = {
                showStudioSheet = false
                showLiveStream = true
            },
            onDismiss = { showStudioSheet = false }
        )
    }

    if (showLiveStream) {
        LiveStreamDialog(
            userProfile = userProfile,
            onPublishSummary = { summary ->
                onCreateReel(summary, null, "بث مباشر • مدار", "فيديو")
                showLiveStream = false
            },
            onDismiss = { showLiveStream = false }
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
}
