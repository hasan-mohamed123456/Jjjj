package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.CallRecord
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.Contact
import com.example.data.model.PublicHandle
import com.example.data.model.StatusUpdate
import com.example.data.model.UserProfile
import com.example.data.preferences.ThemePreferences
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WatsChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val themePreferences: ThemePreferences? = null
) : ChatDataSource {
    override val isCloudBacked: Boolean = true

    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        themePreferences = ThemePreferences(context.applicationContext)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول قبل الوصول إلى البيانات السحابية.")
    }

    private fun <T> wrapFlow(
        path: String,
        uid: String,
        upstream: Flow<T>
    ): Flow<T> = upstream.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    // --- REALTIME STREAMS ---

    override fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch" }
        val path = "users/$uid"
        emitAll(
            wrapFlow(
                path = path,
                uid = uid,
                upstream = db.collection("users").document(uid)
                    .snapshots()
                    .map { snapshot ->
                        if (snapshot.exists()) {
                            snapshot.toObject(
                                UserProfile::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        } else null
                    }
            )
        )
    }

    override fun observeContacts(userId: String): Flow<List<Contact>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch" }
        val path = "users/$uid/contacts"
        emitAll(
            wrapFlow(
                path = path,
                uid = uid,
                upstream = db.collection("users").document(uid).collection("contacts")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            Contact::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.displayName.lowercase() }
                    }
            )
        )
    }

    override fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch" }
        val path = "chats"
        emitAll(
            wrapFlow(
                path = path,
                uid = uid,
                upstream = db.collection("chats")
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            ChatThread::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedWith(
                            compareByDescending<ChatThread> { uid in it.pinnedBy }
                                .thenByDescending { it.lastMessageAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                    }
            )
        )
    }

    override fun observeChat(userId: String, chatId: String): Flow<ChatThread?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch" }
        require(chatId.isNotBlank()) { "Chat ID required" }
        val path = "chats/$chatId"
        emitAll(
            wrapFlow(
                path = path,
                uid = uid,
                upstream = db.collection("chats").document(chatId)
                    .snapshots()
                    .map { snapshot ->
                        if (snapshot.exists()) {
                            snapshot.toObject(
                                ChatThread::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        } else null
                    }
            )
        )
    }

    override fun observeMessages(userId: String, chatId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch" }
        require(chatId.isNotBlank()) { "Chat ID required" }
        val path = "chats/$chatId/messages"
        emitAll(
            wrapFlow(
                path = path,
                uid = uid,
                upstream = db.collection("chats").document(chatId).collection("messages")
                    .whereArrayContains("memberUids", uid)
                    .snapshots(MetadataChanges.INCLUDE)
                    .map { snapshot ->
                        val nowMs = System.currentTimeMillis()
                        snapshot.documents.mapNotNull { doc ->
                            doc.toObject(
                                ChatMessage::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )?.copy(isPendingWrite = doc.metadata.hasPendingWrites())
                        }
                            .filter { it.expiresAtMillis == null || it.expiresAtMillis > nowMs }
                            .sortedWith(
                                compareBy<ChatMessage> {
                                    it.createdAt ?: Timestamp(Long.MAX_VALUE / 1000L, 0)
                                }.thenBy { it.id }
                            )
                    }
            )
        )
    }

    override fun observeStatuses(userId: String): Flow<List<StatusUpdate>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch" }
        val path = "statuses"
        val cutoffMillis = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        emitAll(
            wrapFlow(
                path = path,
                uid = uid,
                upstream = db.collection("statuses")
                    .whereArrayContains("viewerUids", uid)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            StatusUpdate::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                            .filter { status ->
                                val ts = status.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                                ts >= cutoffMillis
                            }
                            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    }
            )
        )
    }

    override fun observeCalls(userId: String): Flow<List<CallRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch" }
        val path = "calls"
        emitAll(
            wrapFlow(
                path = path,
                uid = uid,
                upstream = db.collection("calls")
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            CallRecord::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    }
            )
        )
    }

    // --- ACCOUNT & PROFILE ---

    override suspend fun ensureUserInitialized(): Result<UserProfile> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUser = auth.currentUser ?: error("المستخدم غير مسجل الدخول")
            val (pendingName, pendingPhone, pendingPhoto) = themePreferences?.consumePendingRegistration()
                ?: Triple(null, null, null)
            val phone = (currentUser.phoneNumber ?: pendingPhone)?.take(30)?.takeIf { it.isNotBlank() }

            val userRef = db.collection("users").document(currentUser.uid)
            val existing = userRef.get().await()
            if (existing.exists()) {
                val profile = existing.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(uid = currentUser.uid)
                val resolvedPhone = phone ?: profile.phoneNumber
                val resolvedPhoto = pendingPhoto?.takeIf { it.length <= 65_000 } ?: profile.photoBase64
                val resolvedName = pendingName?.take(80)?.takeIf { it.isNotBlank() && (profile.displayName == "مستخدم واتس شات" || profile.displayName == "مستخدم واتس غرام") }
                    ?: profile.displayName
                val updates = mutableMapOf<String, Any>(
                    "online" to true,
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!resolvedPhone.isNullOrBlank() && resolvedPhone != profile.phoneNumber) {
                    updates["phoneNumber"] = resolvedPhone
                }
                if (!resolvedPhoto.isNullOrBlank() && resolvedPhoto != profile.photoBase64) {
                    updates["photoBase64"] = resolvedPhoto
                }
                if (resolvedName != profile.displayName) {
                    updates["displayName"] = resolvedName
                }
                userRef.update(updates).await()
                if (profile.handle.isNotBlank()) {
                    val handleRef = db.collection("handles").document(profile.handle)
                    val handleSnap = handleRef.get().await()
                    if (handleSnap.exists()) {
                        val handleUpdates = mutableMapOf<String, Any>(
                            "online" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (!resolvedPhoto.isNullOrBlank() && resolvedPhoto != profile.photoBase64) {
                            handleUpdates["photoBase64"] = resolvedPhoto
                        }
                        if (resolvedName != profile.displayName) {
                            handleUpdates["displayName"] = resolvedName
                        }
                        handleRef.update(handleUpdates).await()
                    }
                }
                Result.success(
                    profile.copy(
                        displayName = resolvedName,
                        phoneNumber = resolvedPhone,
                        photoBase64 = resolvedPhoto,
                        online = true
                    )
                )
            } else {
                val rawName = pendingName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
                    ?: currentUser.displayName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
                    ?: currentUser.email?.substringBefore("@")?.take(80)?.takeIf { it.isNotEmpty() }
                    ?: phone?.take(30)?.takeIf { it.isNotEmpty() }
                    ?: "مستخدم واتس غرام"
                val baseHandle = sanitizeHandle(
                    currentUser.email?.substringBefore("@")
                        ?: currentUser.displayName
                        ?: pendingName
                        ?: phone?.let { "p_${it.filter { c -> c.isDigit() }.takeLast(6)}" }
                        ?: "user"
                )
                val suffix = currentUser.uid.lowercase().replace(Regex("[^a-z0-9]"), "").take(4)
                    .ifEmpty { "01" }
                var candidateHandle = "${baseHandle.take(20)}_$suffix"
                if (candidateHandle.length < 3) candidateHandle = "user_$suffix"
                val handleCheck = db.collection("handles").document(candidateHandle).get().await()
                if (handleCheck.exists() && handleCheck.getString("uid") != currentUser.uid) {
                    candidateHandle = "u_${currentUser.uid.lowercase().replace(Regex("[^a-z0-9]"), "").take(16)}"
                }
                val photoUrl = currentUser.photoUrl?.toString()?.take(500)?.takeIf { it.isNotBlank() }
                val photoBase64 = pendingPhoto?.takeIf { it.length <= 65_000 }
                val email = currentUser.email?.take(150)?.takeIf { it.isNotBlank() }
                val defaultAbout = "مرحباً! أستخدم واتس غرام"

                val userPayload = mutableMapOf<String, Any?>(
                    "uid" to currentUser.uid,
                    "displayName" to rawName,
                    "email" to email,
                    "phoneNumber" to phone,
                    "handle" to candidateHandle,
                    "about" to defaultAbout,
                    "photoUrl" to photoUrl,
                    "photoBase64" to photoBase64,
                    "online" to true,
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                val handlePayload = mutableMapOf<String, Any?>(
                    "uid" to currentUser.uid,
                    "handle" to candidateHandle,
                    "displayName" to rawName,
                    "about" to defaultAbout,
                    "photoUrl" to photoUrl,
                    "photoBase64" to photoBase64,
                    "online" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                val batch = db.batch()
                batch.set(userRef, userPayload)
                batch.set(db.collection("handles").document(candidateHandle), handlePayload)
                batch.commit().await()

                Result.success(
                    UserProfile(
                        id = currentUser.uid,
                        uid = currentUser.uid,
                        displayName = rawName,
                        email = email,
                        phoneNumber = phone,
                        handle = candidateHandle,
                        about = defaultAbout,
                        photoUrl = photoUrl,
                        photoBase64 = photoBase64,
                        online = true
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updatePresence(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid"
        return try {
            val userSnap = db.collection("users").document(uid).get().await()
            if (userSnap.exists()) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "online" to online,
                        "lastSeen" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val handle = userSnap.getString("handle").orEmpty()
                if (handle.isNotBlank()) {
                    val handleRef = db.collection("handles").document(handle)
                    if (handleRef.get().await().exists()) {
                        handleRef.update(
                            mapOf(
                                "online" to online,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(
        currentProfile: UserProfile,
        displayName: String,
        about: String,
        requestedHandle: String,
        photoBase64: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "الاسم لا يمكن أن يكون فارغاً" }
            val cleanAbout = about.trim().take(160)
            val cleanHandle = requestedHandle.trim().lowercase().removePrefix("@")
            require(HANDLE_REGEX.matches(cleanHandle)) {
                "المعرّف يجب أن يكون من 3 إلى 30 حرفاً إنجليزياً صغيراً أو أرقام أو _"
            }
            val normalizedPhoto = photoBase64?.takeIf { it.isNotBlank() } ?: ""
            require(normalizedPhoto.length <= 65_000) { "حجم الصورة كبير جداً" }

            val userRef = db.collection("users").document(activeUid)
            val oldHandle = currentProfile.handle
            if (cleanHandle != oldHandle) {
                val targetHandleRef = db.collection("handles").document(cleanHandle)
                val targetSnap = targetHandleRef.get().await()
                if (targetSnap.exists() && targetSnap.getString("uid") != activeUid) {
                    return Result.failure(IllegalStateException("هذا المعرّف مستخدم بالفعل، اختر معرّفاً آخر"))
                }
                val newHandlePayload = mutableMapOf<String, Any?>(
                    "uid" to activeUid,
                    "handle" to cleanHandle,
                    "displayName" to cleanName,
                    "about" to cleanAbout,
                    "photoUrl" to currentProfile.photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "photoBase64" to normalizedPhoto.takeIf { it.isNotBlank() },
                    "online" to currentProfile.online,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                val batch = db.batch()
                batch.set(targetHandleRef, newHandlePayload)
                if (oldHandle.isNotBlank()) {
                    batch.delete(db.collection("handles").document(oldHandle))
                }
                batch.update(
                    userRef,
                    mapOf(
                        "displayName" to cleanName,
                        "about" to cleanAbout,
                        "handle" to cleanHandle,
                        "photoBase64" to normalizedPhoto,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                val batch = db.batch()
                batch.update(
                    userRef,
                    mapOf(
                        "displayName" to cleanName,
                        "about" to cleanAbout,
                        "photoBase64" to normalizedPhoto,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (oldHandle.isNotBlank()) {
                    batch.update(
                        db.collection("handles").document(oldHandle),
                        mapOf(
                            "displayName" to cleanName,
                            "about" to cleanAbout,
                            "photoBase64" to normalizedPhoto,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CONTACTS ---

    override suspend fun addContactByHandle(rawHandle: String): Result<Contact> {
        val uid = auth.currentUser?.uid
        val normalized = rawHandle.trim().lowercase().removePrefix("@")
        val path = "handles/$normalized"
        return try {
            val activeUid = requireUserId()
            require(HANDLE_REGEX.matches(normalized)) {
                "أدخل معرّفاً صحيحاً (3 إلى 30 حرفاً إنجليزياً أو رقماً أو _)"
            }
            val snap = db.collection("handles").document(normalized).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("لم يتم العثور على مستخدم بالمعرّف @$normalized"))
            }
            val publicHandle = snap.toObject(
                PublicHandle::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("تعذر قراءة بيانات المستخدم"))

            if (publicHandle.uid == activeUid) {
                return Result.failure(IllegalArgumentException("هذا معرّفك الشخصي! استخدم 'راسل نفسك' لفتح ملاحظاتك."))
            }

            val contactRef = db.collection("users").document(activeUid)
                .collection("contacts").document(publicHandle.uid)
            val existingContact = contactRef.get().await()
            val safePhotoBase64 = publicHandle.photoBase64?.takeIf { it.isNotBlank() && it.length <= 65_000 }
            if (existingContact.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "handle" to publicHandle.handle,
                    "displayName" to publicHandle.displayName,
                    "about" to publicHandle.about,
                    "photoUrl" to publicHandle.photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "photoBase64" to safePhotoBase64,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                contactRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "contactUid" to publicHandle.uid,
                    "handle" to publicHandle.handle,
                    "displayName" to publicHandle.displayName,
                    "about" to publicHandle.about,
                    "photoUrl" to publicHandle.photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "photoBase64" to safePhotoBase64,
                    "blocked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                contactRef.set(payload).await()
            }

            Result.success(
                Contact(
                    id = publicHandle.uid,
                    contactUid = publicHandle.uid,
                    handle = publicHandle.handle,
                    displayName = publicHandle.displayName,
                    about = publicHandle.about,
                    photoUrl = publicHandle.photoUrl,
                    photoBase64 = safePhotoBase64,
                    blocked = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleBlockContact(contactId: String, blocked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/contacts/$contactId"
        return try {
            val activeUid = requireUserId()
            require(contactId.isNotBlank()) { "Contact ID required" }
            db.collection("users").document(activeUid)
                .collection("contacts").document(contactId)
                .update(
                    mapOf(
                        "blocked" to blocked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteContact(contactId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/contacts/$contactId"
        return try {
            val activeUid = requireUserId()
            require(contactId.isNotBlank()) { "Contact ID required" }
            db.collection("users").document(activeUid)
                .collection("contacts").document(contactId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CHATS ---

    override suspend fun getOrCreateSelfChat(userProfile: UserProfile): Result<String> {
        val uid = auth.currentUser?.uid
        val chatId = "self_${uid ?: "unauthenticated"}"
        val path = "chats/$chatId"
        return try {
            val activeUid = requireUserId()
            val validChatId = "self_$activeUid"
            val chatRef = db.collection("chats").document(validChatId)
            val snap = chatRef.get().await()
            if (!snap.exists()) {
                val memberPhotos = userProfile.photoUrl?.takeIf { it.isNotBlank() }
                    ?.let { mapOf(activeUid to it) } ?: emptyMap()
                val payload = mapOf(
                    "chatType" to "self",
                    "title" to "ملاحظاتي الشخصية",
                    "memberUids" to listOf(activeUid),
                    "memberNames" to mapOf(activeUid to userProfile.displayName.ifBlank { "أنا" }),
                    "memberPhotos" to memberPhotos,
                    "createdBy" to activeUid,
                    "lastMessageText" to "مساحتك الخاصة لحفظ الملاحظات والصور والروابط",
                    "lastMessageSenderId" to activeUid,
                    "lastMessageType" to "system",
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadCounts" to mapOf(activeUid to 0L),
                    "pinnedBy" to emptyList<String>(),
                    "mutedBy" to emptyList<String>(),
                    "archivedBy" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                chatRef.set(payload).await()
            }
            Result.success(validChatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun getOrCreateDirectChat(
        userProfile: UserProfile,
        contact: Contact
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val sorted = listOf(uid, contact.contactUid).sorted()
        val chatId = "dm_${sorted[0]}_${sorted[1]}"
        val path = "chats/$chatId"
        return try {
            val activeUid = requireUserId()
            val pair = listOf(activeUid, contact.contactUid).sorted()
            val deterministicId = "dm_${pair[0]}_${pair[1]}"
            val chatRef = db.collection("chats").document(deterministicId)
            val snap = chatRef.get().await()
            if (!snap.exists()) {
                val photos = buildMap {
                    userProfile.photoUrl?.takeIf { it.isNotBlank() }?.let { put(activeUid, it) }
                    contact.photoUrl?.takeIf { it.isNotBlank() }?.let { put(contact.contactUid, it) }
                }
                val payload = mapOf(
                    "chatType" to "direct",
                    "title" to "",
                    "memberUids" to listOf(activeUid, contact.contactUid),
                    "memberNames" to mapOf(
                        activeUid to userProfile.displayName.ifBlank { "أنا" },
                        contact.contactUid to contact.displayName
                    ),
                    "memberPhotos" to photos,
                    "createdBy" to activeUid,
                    "lastMessageText" to "بدأت المحادثة",
                    "lastMessageSenderId" to activeUid,
                    "lastMessageType" to "system",
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadCounts" to mapOf(activeUid to 0L, contact.contactUid to 0L),
                    "pinnedBy" to emptyList<String>(),
                    "mutedBy" to emptyList<String>(),
                    "archivedBy" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                chatRef.set(payload).await()
            }
            Result.success(deterministicId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun createSecretChat(
        userProfile: UserProfile,
        contact: Contact,
        disappearingSeconds: Long
    ): Result<String> {
        val path = "chats"
        return try {
            val activeUid = requireUserId()
            val safeTimer = disappearingSeconds.coerceIn(10L, 604800L)
            val docRef = db.collection("chats").document()
            val photos = buildMap {
                userProfile.photoUrl?.takeIf { it.isNotBlank() }?.let { put(activeUid, it) }
                contact.photoUrl?.takeIf { it.isNotBlank() }?.let { put(contact.contactUid, it) }
            }
            val payload = mapOf(
                "chatType" to "secret",
                "title" to contact.displayName.trim().take(80),
                "description" to "محادثة سرية ذاتية الاختفاء",
                "memberUids" to listOf(activeUid, contact.contactUid),
                "memberNames" to mapOf(
                    activeUid to userProfile.displayName.ifBlank { "أنا" },
                    contact.contactUid to contact.displayName
                ),
                "memberPhotos" to photos,
                "createdBy" to activeUid,
                "lastMessageText" to "🔒 بدأت المحادثة السرية (اختفاء تلقائي)",
                "lastMessageSenderId" to activeUid,
                "lastMessageType" to "system",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCounts" to mapOf(activeUid to 0L, contact.contactUid to 0L),
                "pinnedBy" to emptyList<String>(),
                "mutedBy" to emptyList<String>(),
                "archivedBy" to emptyList<String>(),
                "disappearingSeconds" to safeTimer,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun createGroupChat(
        userProfile: UserProfile,
        title: String,
        selectedContacts: List<Contact>,
        description: String
    ): Result<String> {
        val path = "chats"
        return try {
            val activeUid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "أدخل اسم المجموعة" }

            val memberUids = (listOf(activeUid) + selectedContacts.map { it.contactUid })
                .distinct()
                .take(25)
            val memberNames = buildMap {
                put(activeUid, userProfile.displayName.ifBlank { "أنا" })
                selectedContacts.forEach { put(it.contactUid, it.displayName) }
            }
            val memberPhotos = buildMap {
                userProfile.photoUrl?.takeIf { it.isNotBlank() }?.let { put(activeUid, it) }
                selectedContacts.forEach { c ->
                    c.photoUrl?.takeIf { it.isNotBlank() }?.let { put(c.contactUid, it) }
                }
            }
            val unreadCounts = memberUids.associateWith { 0L }
            val docRef = db.collection("chats").document()
            val payload = mapOf(
                "chatType" to "group",
                "title" to cleanTitle,
                "description" to description.trim().take(300),
                "memberUids" to memberUids,
                "memberNames" to memberNames,
                "memberPhotos" to memberPhotos,
                "createdBy" to activeUid,
                "lastMessageText" to "أنشأ ${userProfile.displayName} المجموعة",
                "lastMessageSenderId" to activeUid,
                "lastMessageType" to "system",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCounts" to unreadCounts,
                "pinnedBy" to emptyList<String>(),
                "mutedBy" to emptyList<String>(),
                "archivedBy" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun createChannelChat(
        userProfile: UserProfile,
        title: String,
        description: String,
        subscribers: List<Contact>
    ): Result<String> {
        val path = "chats"
        return try {
            val activeUid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "أدخل اسم القناة" }

            val memberUids = (listOf(activeUid) + subscribers.map { it.contactUid })
                .distinct()
                .take(25)
            val memberNames = buildMap {
                put(activeUid, userProfile.displayName.ifBlank { "أنا" })
                subscribers.forEach { put(it.contactUid, it.displayName) }
            }
            val docRef = db.collection("chats").document()
            val payload = mapOf(
                "chatType" to "channel",
                "title" to cleanTitle,
                "description" to description.trim().take(300),
                "memberUids" to memberUids,
                "memberNames" to memberNames,
                "memberPhotos" to emptyMap<String, String>(),
                "createdBy" to activeUid,
                "lastMessageText" to "تم إنشاء قناة \"$cleanTitle\"",
                "lastMessageSenderId" to activeUid,
                "lastMessageType" to "system",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "unreadCounts" to memberUids.associateWith { 0L },
                "pinnedBy" to emptyList<String>(),
                "mutedBy" to emptyList<String>(),
                "archivedBy" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addMembersToChat(chat: ChatThread, newContacts: List<Contact>): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            requireUserId()
            if (newContacts.isEmpty()) return Result.success(Unit)
            val updatedUids = (chat.memberUids + newContacts.map { it.contactUid }).distinct().take(25)
            val updatedNames = chat.memberNames.toMutableMap().apply {
                newContacts.forEach { put(it.contactUid, it.displayName) }
            }
            val updatedPhotos = chat.memberPhotos.toMutableMap().apply {
                newContacts.forEach { c ->
                    c.photoUrl?.takeIf { it.isNotBlank() }?.let { put(c.contactUid, it) }
                }
            }
            val updatedUnread = chat.unreadCounts.toMutableMap().apply {
                newContacts.forEach { putIfAbsent(it.contactUid, 0L) }
            }
            db.collection("chats").document(chat.id).update(
                mapOf(
                    "memberUids" to updatedUids,
                    "memberNames" to updatedNames,
                    "memberPhotos" to updatedPhotos,
                    "unreadCounts" to updatedUnread,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateChatMetadata(
        chat: ChatThread,
        title: String,
        description: String,
        disappearingSeconds: Long
    ): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            requireUserId()
            db.collection("chats").document(chat.id).update(
                mapOf(
                    "title" to title.trim().take(80),
                    "description" to description.trim().take(300),
                    "disappearingSeconds" to disappearingSeconds.coerceIn(0L, 604800L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setChatDisappearingTimer(chat: ChatThread, seconds: Long): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            requireUserId()
            db.collection("chats").document(chat.id).update(
                mapOf(
                    "disappearingSeconds" to seconds.coerceIn(0L, 604800L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun pinChatMessage(chat: ChatThread, message: ChatMessage?): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            requireUserId()
            val snippet = message?.let {
                when {
                    it.text.isNotBlank() -> it.text.take(180)
                    !it.pollQuestion.isNullOrBlank() -> "📊 ${it.pollQuestion}"
                    !it.audioBase64.isNullOrBlank() -> "🎤 رسالة صوتية"
                    !it.fileName.isNullOrBlank() -> "📎 ${it.fileName}"
                    !it.imageBase64.isNullOrBlank() -> if (it.messageType == "sticker") "✨ ملصق" else "📷 صورة"
                    else -> "رسالة مثبّتة"
                }
            } ?: ""
            db.collection("chats").document(chat.id).update(
                mapOf(
                    "pinnedMessageId" to (message?.id ?: ""),
                    "pinnedMessageText" to snippet.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun clearChatMessages(chat: ChatThread): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            val uid = requireUserId()
            val msgsSnap = db.collection("chats").document(chat.id)
                .collection("messages")
                .whereEqualTo("senderId", uid)
                .get()
                .await()
            val batch = db.batch()
            msgsSnap.documents.take(400).forEach { doc -> batch.delete(doc.reference) }
            batch.update(
                db.collection("chats").document(chat.id),
                mapOf(
                    "lastMessageText" to "تم مسح سجل الدردشة",
                    "lastMessageSenderId" to uid,
                    "lastMessageType" to "system",
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadCounts" to chat.memberUids.associateWith { 0L },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleChatFlag(
        chat: ChatThread,
        field: String,
        enabled: Boolean
    ): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            val uid = requireUserId()
            require(field in setOf("pinnedBy", "mutedBy", "archivedBy"))
            val currentList = when (field) {
                "pinnedBy" -> chat.pinnedBy
                "mutedBy" -> chat.mutedBy
                else -> chat.archivedBy
            }
            val updated = if (enabled) {
                (currentList + uid).distinct().take(25)
            } else {
                currentList.filter { it != uid }
            }
            db.collection("chats").document(chat.id).update(
                mapOf(
                    field to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun markChatRead(
        chat: ChatThread,
        messages: List<ChatMessage>,
        updateReadReceipts: Boolean
    ): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            val uid = requireUserId()
            val needsChatReset = chat.unreadCountFor(uid) > 0
            val unreadMessages = if (updateReadReceipts) {
                messages.filter { it.senderId != uid && uid !in it.readBy }.takeLast(20)
            } else {
                emptyList()
            }
            if (!needsChatReset && unreadMessages.isEmpty()) return Result.success(Unit)

            val batch = db.batch()
            if (needsChatReset) {
                val updatedCounts = chat.unreadCounts.toMutableMap()
                updatedCounts[uid] = 0L
                batch.update(
                    db.collection("chats").document(chat.id),
                    mapOf(
                        "unreadCounts" to updatedCounts,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            unreadMessages.forEach { msg ->
                val newReadBy = (msg.readBy + uid).distinct().take(25)
                batch.update(
                    db.collection("chats").document(chat.id)
                        .collection("messages").document(msg.id),
                    mapOf(
                        "readBy" to newReadBy,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MESSAGES ---

    override suspend fun sendMessage(
        chat: ChatThread,
        senderName: String,
        text: String,
        imageBase64: String?,
        replyTo: ChatMessage?,
        customMessageId: String?
    ): Result<Unit> = sendRichMessage(
        chat = chat,
        senderName = senderName,
        draft = MessageContentDraft(
            messageType = if (!imageBase64.isNullOrBlank()) "image" else "text",
            text = text,
            imageBase64 = imageBase64
        ),
        replyTo = replyTo,
        customMessageId = customMessageId
    )

    override suspend fun sendRichMessage(
        chat: ChatThread,
        senderName: String,
        draft: MessageContentDraft,
        replyTo: ChatMessage?,
        customMessageId: String?
    ): Result<Unit> {
        val path = "chats/${chat.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = draft.text.trim().take(4000)
            val cleanImage = draft.imageBase64?.takeIf { it.isNotBlank() && it.length <= 120_000 }
            val cleanAudio = draft.audioBase64?.takeIf { it.isNotBlank() && it.length <= 180_000 }
            val cleanFile = draft.fileName?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
            val cleanPollQ = draft.pollQuestion?.trim()?.take(250)?.takeIf { it.isNotEmpty() }
            val cleanPollOpts = draft.pollOptions.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(10)
            val cleanLocLabel = draft.locationLabel?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val cleanContactName = draft.sharedContactName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            val cleanContactHandle = draft.sharedContactHandle?.trim()?.take(35)?.takeIf { it.isNotEmpty() }

            val messageType = when {
                draft.messageType == "sticker" && cleanImage != null -> "sticker"
                cleanPollQ != null && cleanPollOpts.size >= 2 -> "poll"
                cleanAudio != null -> "audio"
                cleanFile != null -> "file"
                cleanLocLabel != null -> "location"
                cleanContactName != null -> "contact"
                cleanImage != null -> "image"
                else -> "text"
            }

            require(messageType != "text" || cleanText.isNotEmpty()) { "الرسالة فارغة" }

            val previewText = when (messageType) {
                "sticker" -> if (cleanText.isNotEmpty()) "✨ ملصق: $cleanText" else "✨ ملصق"
                "poll" -> "📊 استطلاع: $cleanPollQ"
                "audio" -> "🎤 رسالة صوتية (${draft.audioDurationSec} ث)"
                "file" -> "📎 ملف: $cleanFile"
                "location" -> "📍 موقع: $cleanLocLabel"
                "contact" -> "👤 جهة اتصال: $cleanContactName"
                "image" -> if (cleanText.isNotEmpty()) "📷 $cleanText" else "📷 صورة"
                else -> cleanText
            }.take(500)

            val expiresAt = if (chat.disappearingSeconds > 0L) {
                System.currentTimeMillis() + chat.disappearingSeconds * 1000L
            } else null

            val messagesCollection = db.collection("chats").document(chat.id).collection("messages")
            val msgRef = if (!customMessageId.isNullOrBlank()) {
                messagesCollection.document(customMessageId.take(128))
            } else {
                messagesCollection.document()
            }
            val msgPayload = mutableMapOf<String, Any?>(
                "chatId" to chat.id,
                "senderId" to uid,
                "senderName" to senderName.trim().take(80).ifEmpty { "أنا" },
                "memberUids" to chat.memberUids,
                "messageType" to messageType,
                "text" to cleanText,
                "imageBase64" to cleanImage,
                "audioBase64" to cleanAudio,
                "audioDurationSec" to if (cleanAudio != null) draft.audioDurationSec.coerceIn(0L, 300L) else null,
                "fileName" to cleanFile,
                "fileSizeBytes" to if (cleanFile != null) draft.fileSizeBytes.coerceIn(0L, 104_857_600L) else null,
                "pollQuestion" to cleanPollQ,
                "pollOptions" to if (cleanPollQ != null) cleanPollOpts else null,
                "pollVotes" to if (cleanPollQ != null) emptyMap<String, Long>() else null,
                "locationLabel" to cleanLocLabel,
                "locationLat" to draft.locationLat,
                "locationLng" to draft.locationLng,
                "sharedContactName" to cleanContactName,
                "sharedContactHandle" to cleanContactHandle,
                "forwardedFromName" to draft.forwardedFromName?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                "edited" to false,
                "expiresAtMillis" to expiresAt,
                "replyToMessageId" to replyTo?.id?.take(128),
                "replyToSenderName" to replyTo?.senderName?.take(80),
                "replyToText" to replyTo?.let {
                    when {
                        it.deleted -> "تم حذف هذه الرسالة"
                        it.text.isNotBlank() -> it.text.take(300)
                        !it.pollQuestion.isNullOrBlank() -> "📊 ${it.pollQuestion}"
                        !it.audioBase64.isNullOrBlank() -> "🎤 رسالة صوتية"
                        !it.fileName.isNullOrBlank() -> "📎 ${it.fileName}"
                        it.messageType == "sticker" -> "✨ ملصق"
                        else -> "📷 صورة"
                    }
                },
                "reactions" to emptyMap<String, String>(),
                "readBy" to listOf(uid),
                "starredBy" to emptyList<String>(),
                "deleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val updatedUnread = chat.memberUids.associateWith { memberId ->
                if (memberId == uid) 0L else (chat.unreadCountFor(memberId) + 1L)
            }

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                db.collection("chats").document(chat.id),
                mapOf(
                    "lastMessageText" to previewText,
                    "lastMessageSenderId" to uid,
                    "lastMessageType" to messageType,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadCounts" to updatedUnread,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun editMessage(chatId: String, message: ChatMessage, newText: String): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            check(message.senderId == uid) { "يمكنك تعديل رسائلك فقط" }
            val clean = newText.trim().take(4000)
            require(clean.isNotEmpty()) { "أدخل نصاً صالحاً" }
            db.collection("chats").document(chatId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "text" to clean,
                        "edited" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun votePoll(chatId: String, message: ChatMessage, optionIndex: Int): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            if (optionIndex !in message.pollOptions.indices) return Result.success(Unit)
            val updatedVotes = message.pollVotes.toMutableMap().apply {
                put(uid, optionIndex.toLong())
            }
            db.collection("chats").document(chatId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "pollVotes" to updatedVotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleReaction(chatId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val updated = message.reactions.toMutableMap()
            if (updated[uid] == emoji) updated.remove(uid) else updated[uid] = emoji
            db.collection("chats").document(chatId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "reactions" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleStarMessage(chatId: String, message: ChatMessage): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val updated = if (uid in message.starredBy) {
                message.starredBy.filter { it != uid }
            } else {
                (message.starredBy + uid).distinct().take(25)
            }
            db.collection("chats").document(chatId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "starredBy" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMessageForEveryone(chatId: String, message: ChatMessage): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            check(message.senderId == uid) { "يمكنك حذف رسائلك فقط" }
            db.collection("chats").document(chatId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "text" to "تم حذف هذه الرسالة",
                        "deleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- STATUS UPDATES ---

    override suspend fun postStatus(
        userProfile: UserProfile,
        text: String,
        backgroundColorHex: String,
        contacts: List<Contact>
    ): Result<Unit> = postRichStatus(
        userProfile = userProfile,
        text = text,
        backgroundColorHex = backgroundColorHex,
        contacts = contacts,
        mediaType = "text",
        mediaBase64 = null,
        videoUri = null
    )

    override suspend fun postRichStatus(
        userProfile: UserProfile,
        text: String,
        backgroundColorHex: String,
        contacts: List<Contact>,
        mediaType: String,
        mediaBase64: String?,
        videoUri: String?
    ): Result<Unit> {
        val path = "statuses"
        return try {
            val uid = requireUserId()
            val cleanMediaType = when (mediaType) {
                "image", "video" -> mediaType
                else -> "text"
            }
            val cleanMedia = mediaBase64?.takeIf { it.isNotBlank() && it.length <= 120_000 }
            val cleanVideo = videoUri?.takeIf { it.isNotBlank() }?.take(600)
            val fallbackText = when (cleanMediaType) {
                "video" -> "🎥 حالة فيديو"
                "image" -> "📷 حالة صورة"
                else -> ""
            }
            val cleanText = text.trim().take(500).ifEmpty { fallbackText }
            require(cleanText.isNotEmpty()) { "أدخل نص الحالة أو اختر وسائط" }
            val viewerUids = (listOf(uid) + contacts.filter { !it.blocked }.map { it.contactUid })
                .distinct()
                .take(50)
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to userProfile.displayName.trim().take(80).ifEmpty { "أنا" },
                "authorPhotoUrl" to userProfile.photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                "mediaType" to cleanMediaType,
                "mediaBase64" to cleanMedia,
                "videoUri" to cleanVideo,
                "text" to cleanText,
                "backgroundColorHex" to backgroundColorHex,
                "viewerUids" to viewerUids,
                "seenBy" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("statuses").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun markStatusSeen(status: StatusUpdate): Result<Unit> {
        val path = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            if (uid in status.seenBy) return Result.success(Unit)
            val updatedSeenBy = (status.seenBy + uid).distinct().take(50)
            db.collection("statuses").document(status.id).update(
                mapOf(
                    "seenBy" to updatedSeenBy,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteStatus(statusId: String): Result<Unit> {
        val path = "statuses/$statusId"
        return try {
            requireUserId()
            db.collection("statuses").document(statusId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CALLS ---

    override suspend fun startCall(
        callerProfile: UserProfile,
        receiverUid: String,
        receiverName: String,
        callType: String
    ): Result<CallRecord> {
        val path = "calls"
        return try {
            val uid = requireUserId()
            val cleanType = if (callType == "video") "video" else "voice"
            val memberUids = listOf(uid, receiverUid).distinct().take(2)
            val docRef = db.collection("calls").document()
            val payload = mapOf(
                "callerId" to uid,
                "callerName" to callerProfile.displayName.trim().take(80).ifEmpty { "أنا" },
                "receiverId" to receiverUid,
                "receiverName" to receiverName.trim().take(80).ifEmpty { "مستخدم" },
                "memberUids" to memberUids,
                "callType" to cleanType,
                "status" to "connected",
                "durationSeconds" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                CallRecord(
                    id = docRef.id,
                    callerId = uid,
                    callerName = callerProfile.displayName,
                    receiverId = receiverUid,
                    receiverName = receiverName,
                    memberUids = memberUids,
                    callType = cleanType,
                    status = "connected",
                    durationSeconds = 0L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun endCall(callId: String, durationSeconds: Long): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            val safeDuration = durationSeconds.coerceIn(0L, 86400L)
            db.collection("calls").document(callId).update(
                mapOf(
                    "status" to "ended",
                    "durationSeconds" to safeDuration,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteCall(callId: String): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            db.collection("calls").document(callId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeHandle(raw: String): String {
        val cleaned = raw.lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_')
        return cleaned.ifEmpty { "user" }
    }

    companion object {
        private val HANDLE_REGEX = Regex("^[a-z0-9_]{3,30}$")
    }
}
