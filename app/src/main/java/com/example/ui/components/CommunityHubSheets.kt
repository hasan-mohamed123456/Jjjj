package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pages
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FriendNote
import com.example.data.model.FriendRequest
import com.example.data.model.MarketplaceItem
import com.example.data.model.SocialPage
import com.example.data.model.SocialPost
import com.example.ui.theme.LocalWatsChatColors
import java.util.UUID

@Composable
fun FriendNotesStrip(
    notes: List<FriendNote>,
    onPublishNote: (text: String, musicTitle: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showNoteDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "add_note") {
                Surface(
                    onClick = { showNoteDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("add_friend_note_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ملاحظة 24س", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(notes, key = { it.id }) { note ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("friend_note_${note.id}")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(note.authorName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(note.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (!note.musicTitle.isNullOrBlank()) {
                            Text("🎵 ${note.musicTitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        var noteText by remember { mutableStateOf("") }
        var noteMusic by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("ملاحظة جديدة (تختفي بعد 24 ساعة)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { if (it.length <= 60) noteText = it },
                        label = { Text("اكتب ملاحظة قصيرة (حتى 60 حرفاً)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("friend_note_text_input")
                    )
                    OutlinedTextField(
                        value = noteMusic,
                        onValueChange = { noteMusic = it },
                        label = { Text("🎵 أغنية مرفقة (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (noteText.isNotBlank()) {
                            onPublishNote(noteText.trim(), noteMusic.trim().takeIf { it.isNotEmpty() })
                            showNoteDialog = false
                        }
                    },
                    modifier = Modifier.testTag("publish_friend_note_confirm")
                ) { Text("نشر") }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun EditSocialPostDialog(
    post: SocialPost,
    onDismiss: () -> Unit,
    onSave: (newCaption: String, newCategory: String) -> Unit
) {
    var caption by remember(post.id) { mutableStateOf(post.caption) }
    var category by remember(post.id) { mutableStateOf(post.categoryTag) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل المنشور ✏️", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("النص المعدّل") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("edit_social_post_input")
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SocialCategories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(caption.trim(), category) },
                modifier = Modifier.testTag("save_edited_post_btn")
            ) { Text("حفظ التعديل") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendRequestsAndSuggestionsSheet(
    requests: List<FriendRequest>,
    closeFriendsUids: List<String>,
    restrictedUids: List<String>,
    mutedUids: List<String>,
    onRespondRequest: (id: String, accept: Boolean) -> Unit,
    onToggleCloseFriend: (uid: String) -> Unit,
    onToggleRestricted: (uid: String) -> Unit,
    onToggleMuted: (uid: String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("طلبات الصداقة والأصدقاء المقربون 👥", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (requests.isEmpty()) {
                Text("لا توجد طلبات صداقة معلّقة حالياً.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(requests, key = { it.id }) { req ->
                        val isClose = req.fromUid in closeFriendsUids
                        val isRestricted = req.fromUid in restrictedUids
                        val isMuted = req.fromUid in mutedUids
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    UserAvatar(name = req.fromName, size = 40.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(req.fromName, fontWeight = FontWeight.Bold)
                                        Text("@${req.fromHandle} • ${req.mutualCount} أصدقاء مشتركين", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (req.status == "pending") {
                                        IconButton(onClick = { onRespondRequest(req.id, true) }, modifier = Modifier.testTag("accept_req_${req.id}")) {
                                            Icon(Icons.Filled.Check, contentDescription = "قبول", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { onRespondRequest(req.id, false) }) {
                                            Icon(Icons.Filled.Close, contentDescription = "رفض")
                                        }
                                    } else {
                                        Text("صديق ✓", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = isClose,
                                        onClick = { onToggleCloseFriend(req.fromUid) },
                                        label = { Text("⭐ مقرب") },
                                        leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    )
                                    FilterChip(selected = isMuted, onClick = { onToggleMuted(req.fromUid) }, label = { Text("كتم المنشورات") })
                                    FilterChip(selected = isRestricted, onClick = { onToggleRestricted(req.fromUid) }, label = { Text("تقييد") })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagesDirectorySheet(
    currentUserId: String,
    pages: List<SocialPage>,
    onCreatePage: (SocialPage) -> Unit,
    onUpdatePage: (String, (SocialPage) -> SocialPage) -> Unit,
    onDismiss: () -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var reviewTarget by remember { mutableStateOf<SocialPage?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("الصفحات والأعمال الرسمية 📄", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = { showCreate = true }, modifier = Modifier.testTag("create_page_open_btn")) {
                    Text("+ صفحة")
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pages, key = { it.id }) { page ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.testTag("social_page_card_${page.id}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Pages, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(page.name, fontWeight = FontWeight.Bold)
                                    Text("${page.category} • ${page.followerCount} متابع • ★ ${page.ratingAvg}", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = {
                                    onUpdatePage(page.id) { p -> p.copy(followerCount = p.followerCount + 1) }
                                }) { Text("متابعة") }
                            }
                            if (page.description.isNotBlank()) {
                                Text(page.description, style = MaterialTheme.typography.bodySmall)
                            }
                            if (page.scheduledPosts.isNotEmpty()) {
                                Text("📅 مجدول: ${page.scheduledPosts.last()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { reviewTarget = page }) { Text("تقييم (${page.reviews.size})") }
                                TextButton(onClick = {
                                    onUpdatePage(page.id) { p ->
                                        p.copy(scheduledPosts = p.scheduledPosts + "منشور مجدول من الإدارة")
                                    }
                                }) { Text("جدولة منشور") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("تقنية وأعمال") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("إنشاء صفحة جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصفحة") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("new_page_name_input"))
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("الفئة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreatePage(
                                SocialPage(
                                    id = "pg_${UUID.randomUUID().toString().take(6)}",
                                    name = name.trim(),
                                    category = cat.trim(),
                                    description = desc.trim(),
                                    adminRoles = mapOf(currentUserId to "مسؤول"),
                                    createdBy = currentUserId
                                )
                            )
                            showCreate = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_page_btn")
                ) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("إلغاء") } }
        )
    }

    reviewTarget?.let { pg ->
        var review by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = { Text("إضافة مراجعة لصفحة ${pg.name}") },
            text = {
                OutlinedTextField(value = review, onValueChange = { review = it }, label = { Text("اكتب تقييمك") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    if (review.isNotBlank()) {
                        onUpdatePage(pg.id) { p -> p.copy(reviews = p.reviews + review.trim()) }
                        reviewTarget = null
                    }
                }) { Text("إرسال") }
            },
            dismissButton = { TextButton(onClick = { reviewTarget = null }) { Text("إلغاء") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketplaceSheet(
    userProfile: com.example.data.model.UserProfile?,
    itemsList: List<MarketplaceItem>,
    onAddItem: (MarketplaceItem) -> Unit,
    onContactSeller: (MarketplaceItem) -> Unit,
    onDismiss: () -> Unit
) {
    var filterType by remember { mutableStateOf("all") }
    var search by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = remember(itemsList, filterType, search) {
        val q = search.trim().lowercase()
        itemsList.filter { item ->
            val typeOk = filterType == "all" || item.itemType == filterType
            val qOk = q.isEmpty() || item.title.lowercase().contains(q) || item.location.lowercase().contains(q)
            typeOk && qOk
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("المتجر والوظائف والأخبار 🛍️", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = { showCreate = true }, modifier = Modifier.testTag("marketplace_add_item_btn")) {
                    Text("+ عرض")
                }
            }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث في المنتجات، الوظائف، والأخبار...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("all" to "الكل", "product" to "🛍️ منتجات", "job" to "💼 وظائف", "news" to "📰 أخبار محلية").forEach { (k, lbl) ->
                    FilterChip(selected = filterType == k, onClick = { filterType = k }, label = { Text(lbl) })
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.testTag("marketplace_card_${item.id}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (item.itemType == "job") Icons.Filled.Work else Icons.Filled.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, fontWeight = FontWeight.Bold)
                                    Text("${item.priceLabel} • 📍 ${item.location}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                OutlinedButton(
                                    onClick = { onContactSeller(item) },
                                    modifier = Modifier.testTag("contact_seller_${item.id}")
                                ) {
                                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("مراسلة")
                                }
                            }
                            if (item.description.isNotBlank()) {
                                Text(item.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf("بغداد") }
        var itemType by remember { mutableStateOf("product") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("إضافة عرض أو إعلان") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("product" to "منتج", "job" to "وظيفة", "news" to "خبر").forEach { (k, lbl) ->
                            FilterChip(selected = itemType == k, onClick = { itemType = k }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("new_market_title_input"))
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("السعر / الراتب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("المدينة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddItem(
                                MarketplaceItem(
                                    id = "mk_${UUID.randomUUID().toString().take(6)}",
                                    title = title.trim(),
                                    priceLabel = price.ifBlank { "مجاني" },
                                    location = loc.ifBlank { "بغداد" },
                                    sellerUid = userProfile?.uid ?: "u_me",
                                    sellerName = userProfile?.displayName ?: "بائع مدار",
                                    sellerHandle = userProfile?.handle ?: "seller",
                                    itemType = itemType
                                )
                            )
                            showCreate = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_add_market_item")
                ) { Text("نشر") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("إلغاء") } }
        )
    }
}
