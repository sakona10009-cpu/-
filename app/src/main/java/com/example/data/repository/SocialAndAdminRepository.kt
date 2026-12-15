package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.AudioFileEntity
import com.example.data.local.ReaderEntity
import com.example.data.local.RifqatDatabase
import com.example.data.local.SupplicationCatalog
import com.example.data.local.SupplicationEntity
import com.example.data.local.SupplicationSectionEntity
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.domain.model.BlockModel
import com.example.domain.model.ChallengeModel
import com.example.domain.model.FriendRequestModel
import com.example.domain.model.FriendRequestStatus
import com.example.domain.model.FriendshipModel
import com.example.domain.model.GroupMemberModel
import com.example.domain.model.GroupModel
import com.example.domain.model.InvitationLinkModel
import com.example.domain.model.ReaderGroup
import com.example.domain.model.ReportModel
import com.example.domain.model.UserProfile
import com.example.domain.model.UsernameDirectoryEntry
import com.example.domain.model.deterministicPairId
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

class SocialAndAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val localDb: RifqatDatabase
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = FirebaseAuth.getInstance(),
        localDb = RifqatDatabase.getInstance(context.applicationContext)
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("يجب تسجيل الدخول أولاً")

    // --- REALTIME STREAMS ---

    fun observeFriendRequests(userId: String): Flow<List<FriendRequestModel>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("friend_requests")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(FriendRequestModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr, OperationType.LIST, "friend_requests")
                    }
                    throw error
                }
        )
    }

    fun observeFriendships(userId: String): Flow<List<FriendshipModel>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("friendships")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(FriendshipModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr, OperationType.LIST, "friendships")
                    }
                    throw error
                }
        )
    }

    fun observeBlocks(userId: String): Flow<List<BlockModel>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("blocks")
                .whereEqualTo("blockerUid", userId)
                .snapshots()
                .map { snap -> snap.toObjects(BlockModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr, OperationType.LIST, "blocks")
                    }
                    throw error
                }
        )
    }

    fun observeGroups(userId: String): Flow<List<GroupModel>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("groups")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(GroupModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr, OperationType.LIST, "groups")
                    }
                    throw error
                }
        )
    }

    fun observeChallenges(userId: String): Flow<List<ChallengeModel>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("challenges")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(ChallengeModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr, OperationType.LIST, "challenges")
                    }
                    throw error
                }
        )
    }

    // --- FRIEND SEARCH, INVITES, REQUESTS & BLOCKS ---

    suspend fun searchByUsername(usernameInput: String): Result<UsernameDirectoryEntry?> = try {
        requireUserId()
        val key = usernameInput.trim().removePrefix("@").lowercase()
        if (key.length < 3) return Result.success(null)
        val snap = db.collection("username_directory").document(key).get().await()
        if (!snap.exists()) Result.success(null)
        else Result.success(snap.toObject(UsernameDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "username_directory")
        Result.failure(e)
    }

    suspend fun resolveInviteCode(code: String): Result<InvitationLinkModel?> = try {
        requireUserId()
        val clean = code.trim()
        if (clean.length < 4) return Result.success(null)
        val snap = db.collection("invitation_links").document(clean).get().await()
        if (!snap.exists()) Result.success(null)
        else Result.success(snap.toObject(InvitationLinkModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "invitation_links/$code")
        Result.failure(e)
    }

    suspend fun getFriendProfile(friendUid: String): Result<UserProfile?> = try {
        requireUserId()
        val snap = db.collection("profiles").document(friendUid).get().await()
        Result.success(snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "profiles/$friendUid")
        Result.failure(e)
    }

    suspend fun sendFriendRequest(
        senderProfile: UserProfile,
        receiverUid: String,
        receiverUsername: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(uid != receiverUid) { "لا يمكنك إرسال طلب صداقة إلى نفسك" }
        val reqId = "${uid}_to_${receiverUid}"
        db.collection("friend_requests").document(reqId).set(
            mapOf(
                "senderUid" to uid,
                "receiverUid" to receiverUid,
                "senderUsername" to senderProfile.username,
                "senderDisplayName" to senderProfile.displayName,
                "receiverUsername" to receiverUsername,
                "status" to FriendRequestStatus.PENDING.name,
                "participantUids" to listOf(uid, receiverUid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "friend_requests")
        Result.failure(e)
    }

    suspend fun respondToFriendRequest(request: FriendRequestModel, accept: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        require(request.receiverUid == uid) { "غير مصرح" }
        val status = if (accept) FriendRequestStatus.ACCEPTED.name else FriendRequestStatus.REJECTED.name
        db.collection("friend_requests").document(request.id).update(
            mapOf(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (accept) {
            val fId = deterministicPairId(request.senderUid, request.receiverUid)
            val u1 = minOf(request.senderUid, request.receiverUid)
            val u2 = maxOf(request.senderUid, request.receiverUid)
            db.collection("friendships").document(fId).set(
                mapOf(
                    "user1Uid" to u1,
                    "user2Uid" to u2,
                    "memberUids" to listOf(u1, u2),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "friend_requests/${request.id}")
        Result.failure(e)
    }

    suspend fun removeFriend(friendUid: String): Result<Unit> = try {
        val uid = requireUserId()
        val fId = deterministicPairId(uid, friendUid)
        db.collection("friendships").document(fId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "friendships")
        Result.failure(e)
    }

    suspend fun blockUser(blockedUid: String, blockedUsername: String): Result<Unit> = try {
        val uid = requireUserId()
        val blockId = "${uid}_${blockedUid}"
        db.collection("blocks").document(blockId).set(
            mapOf(
                "blockerUid" to uid,
                "blockedUid" to blockedUid,
                "blockedUsername" to blockedUsername,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        val fId = deterministicPairId(uid, blockedUid)
        runCatching { db.collection("friendships").document(fId).delete().await() }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "blocks")
        Result.failure(e)
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("blocks").document("${uid}_${blockedUid}").delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "blocks")
        Result.failure(e)
    }

    // --- GROUPS & CHALLENGES ---

    suspend fun createGroup(
        name: String,
        description: String,
        ownerProfile: UserProfile,
        invitedFriendUids: List<String>
    ): Result<String> = try {
        val uid = requireUserId()
        val cleanName = name.trim()
        require(cleanName.length in 2..80) { "اسم المجموعة غير صالح" }
        val groupId = "grp_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val inviteCode = "g_${groupId.takeLast(8)}"
        val members = (listOf(uid) + invitedFriendUids).distinct().take(50)

        db.collection("groups").document(groupId).set(
            mapOf(
                "name" to cleanName,
                "description" to description.trim().take(300),
                "ownerUid" to uid,
                "memberUids" to members,
                "inviteCode" to inviteCode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("groups").document(groupId).collection("members").document(uid).set(
            mapOf(
                "userId" to uid,
                "groupId" to groupId,
                "groupOwnerUid" to uid,
                "displayName" to ownerProfile.displayName,
                "username" to ownerProfile.username,
                "role" to "OWNER",
                "joinedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        Result.success(groupId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "groups")
        Result.failure(e)
    }

    suspend fun createGroupChallenge(
        group: GroupModel,
        supplicationId: String,
        title: String,
        targetSections: Int
    ): Result<Unit> = try {
        val uid = requireUserId()
        val challengeId = "chg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        db.collection("challenges").document(challengeId).set(
            mapOf(
                "groupId" to group.id,
                "supplicationId" to supplicationId,
                "title" to title.trim().take(120),
                "targetSections" to targetSections.coerceIn(1, 500).toLong(),
                "creatorUid" to uid,
                "memberUids" to group.memberUids,
                "completedUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "challenges")
        Result.failure(e)
    }

    suspend fun markChallengeCompleted(challenge: ChallengeModel): Result<Unit> = try {
        val uid = requireUserId()
        val nextCompleted = (challenge.completedUids + uid).distinct()
        db.collection("challenges").document(challenge.id).update(
            mapOf(
                "completedUids" to nextCompleted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "challenges/${challenge.id}")
        Result.failure(e)
    }

    suspend fun submitReport(targetId: String, targetType: String, reason: String): Result<Unit> = try {
        val uid = requireUserId()
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        db.collection("reports").document(reportId).set(
            mapOf(
                "reporterUid" to uid,
                "targetId" to targetId,
                "targetType" to targetType,
                "reason" to reason.trim().take(500),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "reports")
        Result.failure(e)
    }

    // --- ADMIN PANEL OPERATIONS ---

    suspend fun checkIsAdmin(): Boolean = try {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email == "dymaryh6@gmail.com") return true
        db.collection("admins").document(user.uid).get().await().exists()
    } catch (_: Exception) {
        false
    }

    suspend fun adminSaveReader(
        readerId: String?,
        name: String,
        group: ReaderGroup,
        bio: String,
        photoUrl: String,
        verifiedSource: String,
        featuredOrder: Int
    ): Result<String> = try {
        requireUserId()
        val id = readerId?.takeIf { it.isNotBlank() } ?: "rdr_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val docRef = db.collection("readers").document(id)
        val exists = docRef.get().await().exists()
        val payload = mutableMapOf<String, Any>(
            "name" to name.trim(),
            "groupType" to group.name,
            "bio" to bio.trim(),
            "photoUrl" to photoUrl.trim(),
            "featuredOrder" to featuredOrder.toLong(),
            "verifiedSource" to verifiedSource.trim(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!exists) payload["createdAt"] = FieldValue.serverTimestamp()
        if (exists) docRef.update(payload).await() else docRef.set(payload).await()

        withContext(Dispatchers.IO) {
            localDb.readerDao().upsertReaders(
                listOf(
                    ReaderEntity(
                        id = id,
                        name = name.trim(),
                        groupType = group.name,
                        bio = bio.trim(),
                        photoUrl = photoUrl.trim(),
                        featuredOrder = featuredOrder,
                        verifiedSource = verifiedSource.trim()
                    )
                )
            )
        }
        Result.success(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "readers")
        Result.failure(e)
    }

    suspend fun adminSaveAudioFile(
        reader: ReaderEntity,
        supplicationId: String,
        sectionNumber: Int,
        title: String,
        audioUrl: String,
        fileSizeBytes: Long
    ): Result<String> = try {
        requireUserId()
        val id = "aud_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val cleanUrl = audioUrl.trim()
        require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
            "يجب أن يكون رابط الملف الصوتي بصيغة http/https صحيحة"
        }
        db.collection("audio_files").document(id).set(
            mapOf(
                "readerId" to reader.id,
                "readerName" to reader.name,
                "readerGroup" to reader.groupType,
                "supplicationId" to supplicationId,
                "sectionNumber" to sectionNumber.toLong(),
                "title" to title.trim(),
                "audioUrl" to cleanUrl,
                "durationMs" to 0L,
                "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
                "verifiedPermission" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        withContext(Dispatchers.IO) {
            localDb.readerDao().upsertAudioFile(
                AudioFileEntity(
                    id = id,
                    readerId = reader.id,
                    readerName = reader.name,
                    readerGroup = reader.groupType,
                    supplicationId = supplicationId,
                    sectionNumber = sectionNumber,
                    title = title.trim(),
                    audioUrl = cleanUrl,
                    totalBytes = fileSizeBytes.coerceAtLeast(0L),
                    verifiedPermission = true
                )
            )
        }
        Result.success(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "audio_files")
        Result.failure(e)
    }

    suspend fun adminUpdateSupplicationSource(
        supplication: SupplicationEntity,
        newTitle: String,
        newSubtitle: String,
        newSource: String
    ): Result<Unit> = try {
        requireUserId()
        val docRef = db.collection("supplications").document(supplication.id)
        val exists = docRef.get().await().exists()
        val payload = mutableMapOf<String, Any>(
            "slug" to supplication.slug,
            "title" to newTitle.trim(),
            "subtitle" to newSubtitle.trim(),
            "sourceName" to newSource.trim(),
            "sectionCount" to supplication.sectionCount.toLong(),
            "sortOrder" to supplication.sortOrder.toLong(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!exists) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(payload).await()
        } else {
            docRef.update(payload).await()
        }
        withContext(Dispatchers.IO) {
            localDb.supplicationDao().upsertSupplications(
                listOf(supplication.copy(title = newTitle.trim(), subtitle = newSubtitle.trim(), sourceName = newSource.trim()))
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "supplications/${supplication.id}")
        Result.failure(e)
    }

    suspend fun adminCreateSupplication(
        title: String,
        subtitle: String,
        sourceName: String,
        firstSectionText: String
    ): Result<String> = try {
        requireUserId()
        val cleanTitle = title.trim()
        val cleanSource = sourceName.trim()
        val cleanFirstText = firstSectionText.trim()
        require(cleanTitle.length in 2..120) { "عنوان الدعاء غير صالح" }
        require(cleanSource.length in 2..200) { "المصدر الموثق مطلوب" }
        require(cleanFirstText.length >= 2) { "نص المقطع الأول مطلوب" }

        val supId = "sup_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val slug = supId
        val existingCount = withContext(Dispatchers.IO) { localDb.supplicationDao().getSupplicationsOnce().size }

        db.collection("supplications").document(supId).set(
            mapOf(
                "slug" to slug,
                "title" to cleanTitle,
                "subtitle" to subtitle.trim().take(200),
                "sourceName" to cleanSource,
                "sectionCount" to 1L,
                "sortOrder" to (existingCount + 1).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val secId = "${supId}_s1"
        val plain = SupplicationCatalog.stripTashkeel(cleanFirstText)
        db.collection("supplication_sections").document(secId).set(
            mapOf(
                "supplicationId" to supId,
                "sectionNumber" to 1L,
                "arabicTextWithTashkeel" to cleanFirstText,
                "arabicTextPlain" to plain,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        withContext(Dispatchers.IO) {
            localDb.supplicationDao().upsertSupplications(
                listOf(
                    SupplicationEntity(
                        id = supId,
                        slug = slug,
                        title = cleanTitle,
                        subtitle = subtitle.trim().take(200),
                        sourceName = cleanSource,
                        sectionCount = 1,
                        sortOrder = existingCount + 1
                    )
                )
            )
            localDb.supplicationDao().upsertSections(
                listOf(
                    SupplicationSectionEntity(
                        id = secId,
                        supplicationId = supId,
                        sectionNumber = 1,
                        arabicTextWithTashkeel = cleanFirstText,
                        arabicTextPlain = plain
                    )
                )
            )
        }
        Result.success(supId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "supplications")
        Result.failure(e)
    }

    suspend fun adminAddSection(
        supplication: SupplicationEntity,
        textWithTashkeel: String
    ): Result<Unit> = try {
        requireUserId()
        val cleanText = textWithTashkeel.trim()
        require(cleanText.length >= 2) { "نص المقطع مطلوب" }

        val nextNumber = withContext(Dispatchers.IO) {
            val currentMax = localDb.supplicationDao().getSectionsOnce(supplication.id)
                .maxOfOrNull { it.sectionNumber } ?: 0
            currentMax + 1
        }
        val secId = "${supplication.id}_s$nextNumber"
        val plain = SupplicationCatalog.stripTashkeel(cleanText)

        db.collection("supplication_sections").document(secId).set(
            mapOf(
                "supplicationId" to supplication.id,
                "sectionNumber" to nextNumber.toLong(),
                "arabicTextWithTashkeel" to cleanText,
                "arabicTextPlain" to plain,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val supRef = db.collection("supplications").document(supplication.id)
        val supExists = supRef.get().await().exists()
        val supPayload = mutableMapOf<String, Any>(
            "slug" to supplication.slug,
            "title" to supplication.title,
            "subtitle" to supplication.subtitle,
            "sourceName" to supplication.sourceName,
            "sectionCount" to nextNumber.toLong(),
            "sortOrder" to supplication.sortOrder.toLong(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!supExists) {
            supPayload["createdAt"] = FieldValue.serverTimestamp()
            supRef.set(supPayload).await()
        } else {
            supRef.update(supPayload).await()
        }

        withContext(Dispatchers.IO) {
            localDb.supplicationDao().upsertSections(
                listOf(
                    SupplicationSectionEntity(
                        id = secId,
                        supplicationId = supplication.id,
                        sectionNumber = nextNumber,
                        arabicTextWithTashkeel = cleanText,
                        arabicTextPlain = plain
                    )
                )
            )
            localDb.supplicationDao().upsertSupplications(
                listOf(supplication.copy(sectionCount = nextNumber))
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "supplication_sections")
        Result.failure(e)
    }

    suspend fun adminUpdateSectionText(section: SupplicationSectionEntity, newTextWithTashkeel: String): Result<Unit> = try {
        requireUserId()
        val plain = SupplicationCatalog.stripTashkeel(newTextWithTashkeel)
        val docRef = db.collection("supplication_sections").document(section.id)
        val exists = docRef.get().await().exists()
        val payload = mutableMapOf<String, Any>(
            "supplicationId" to section.supplicationId,
            "sectionNumber" to section.sectionNumber.toLong(),
            "arabicTextWithTashkeel" to newTextWithTashkeel,
            "arabicTextPlain" to plain,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!exists) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(payload).await()
        } else {
            docRef.update(payload).await()
        }
        withContext(Dispatchers.IO) {
            localDb.supplicationDao().upsertSections(
                listOf(section.copy(arabicTextWithTashkeel = newTextWithTashkeel, arabicTextPlain = plain))
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "supplication_sections/${section.id}")
        Result.failure(e)
    }

    suspend fun adminFetchReports(): Result<List<ReportModel>> = try {
        requireUserId()
        val snap = db.collection("reports").get().await()
        Result.success(snap.toObjects(ReportModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "reports")
        Result.failure(e)
    }

    suspend fun adminResolveReport(reportId: String): Result<Unit> = try {
        requireUserId()
        db.collection("reports").document(reportId).update(
            mapOf(
                "status" to "RESOLVED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
        Result.failure(e)
    }
}
