package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.R
import com.example.data.local.AudioFileEntity
import com.example.data.local.LocalAchievementEntity
import com.example.data.local.LocalNotificationEntity
import com.example.data.local.LocalPlaybackStateEntity
import com.example.data.local.LocalProgressEntity
import com.example.data.local.LocalReviewEntity
import com.example.data.local.ProgressDao
import com.example.data.local.ReaderDao
import com.example.data.local.ReaderEntity
import com.example.data.local.RifqatDatabase
import com.example.data.local.SupplicationCatalog
import com.example.data.local.SupplicationDao
import com.example.data.local.SupplicationEntity
import com.example.data.local.SupplicationSectionEntity
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MemorizationStatus
import com.example.domain.model.NotificationType
import com.example.domain.model.PrivacySettingsModel
import com.example.domain.model.ReaderGroup
import com.example.domain.model.RepeatMode
import com.example.domain.model.UserProfile
import com.example.notifications.EncouragementMessages
import com.example.notifications.EncouragementNotifier
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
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

class RifqatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val localDb: RifqatDatabase,
    private val notifier: EncouragementNotifier
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = FirebaseAuth.getInstance(),
        localDb = RifqatDatabase.getInstance(context.applicationContext),
        notifier = EncouragementNotifier(context.applicationContext)
    )

    private val supplicationDao: SupplicationDao = localDb.supplicationDao()
    private val readerDao: ReaderDao = localDb.readerDao()
    private val progressDao: ProgressDao = localDb.progressDao()

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("يجب تسجيل الدخول أولاً")

    // --- OFFLINE-FIRST SEEDING & CATALOG ---

    suspend fun ensureLocalCatalogSeeded() = withContext(Dispatchers.IO) {
        if (supplicationDao.getSupplicationsOnce().isEmpty()) {
            supplicationDao.upsertSupplications(SupplicationCatalog.defaultSupplications())
            supplicationDao.upsertSections(SupplicationCatalog.defaultSections())
        }
        val existingReaders = readerDao.getReadersOnce()
        if (existingReaders.none { it.id == SupplicationCatalog.READER_HAMAD_ID }) {
            readerDao.upsertReaders(SupplicationCatalog.defaultReaders())
        }
    }

    suspend fun migrateGuestDataToUser(guestUserId: String, firebaseUid: String) = withContext(Dispatchers.IO) {
        if (guestUserId == firebaseUid) return@withContext
        val guestProgress = progressDao.getPendingProgress(guestUserId)
        if (guestProgress.isNotEmpty()) {
            progressDao.upsertProgressList(
                guestProgress.map { item ->
                    item.copy(
                        id = "${firebaseUid}_${item.supplicationId}_${item.sectionNumber}",
                        userId = firebaseUid,
                        pendingSync = true
                    )
                }
            )
            progressDao.clearUserProgress(guestUserId)
        }
        val guestReviews = progressDao.getPendingReviews(guestUserId)
        if (guestReviews.isNotEmpty()) {
            progressDao.upsertReviews(
                guestReviews.map { rev ->
                    rev.copy(
                        id = "${firebaseUid}_${rev.supplicationId}_${rev.sectionNumber}",
                        userId = firebaseUid,
                        pendingSync = true
                    )
                }
            )
            progressDao.clearUserReviews(guestUserId)
        }
        val guestAchievements = progressDao.getPendingAchievements(guestUserId)
        if (guestAchievements.isNotEmpty()) {
            progressDao.upsertAchievements(
                guestAchievements.map { ach ->
                    ach.copy(
                        id = "${firebaseUid}_${ach.code}",
                        userId = firebaseUid,
                        pendingSync = true
                    )
                }
            )
            progressDao.clearUserAchievements(guestUserId)
        }
        val guestPlayback = progressDao.getPlaybackStateOnce(guestUserId)
        if (guestPlayback != null && progressDao.getPlaybackStateOnce(firebaseUid) == null) {
            progressDao.upsertPlaybackState(guestPlayback.copy(userId = firebaseUid, pendingSync = true))
            progressDao.clearUserPlaybackState(guestUserId)
        }
    }

    fun observeSupplications(): Flow<List<SupplicationEntity>> = supplicationDao.observeSupplications()

    fun observeSections(supplicationId: String): Flow<List<SupplicationSectionEntity>> =
        supplicationDao.observeSections(supplicationId)

    fun observeReaders(): Flow<List<ReaderEntity>> = readerDao.observeReaders()

    fun observeAudioFiles(): Flow<List<AudioFileEntity>> = readerDao.observeAllAudioFiles()

    fun observeProgress(userId: String): Flow<List<LocalProgressEntity>> =
        progressDao.observeProgress(userId)

    fun observeSupplicationProgress(userId: String, supplicationId: String): Flow<List<LocalProgressEntity>> =
        progressDao.observeSupplicationProgress(userId, supplicationId)

    fun observeReviews(userId: String): Flow<List<LocalReviewEntity>> =
        progressDao.observeReviews(userId)

    fun observeAchievements(userId: String): Flow<List<LocalAchievementEntity>> =
        progressDao.observeAchievements(userId)

    fun observeNotifications(userId: String): Flow<List<LocalNotificationEntity>> =
        progressDao.observeNotifications(userId)

    fun observePlaybackState(userId: String): Flow<LocalPlaybackStateEntity?> =
        progressDao.observePlaybackState(userId)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("profiles").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr, OperationType.GET, "profiles/$userId")
                    }
                    throw error
                }
        )
    }

    fun observePrivacySettings(userId: String): Flow<PrivacySettingsModel?> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId)
                .collection("privacy_settings").document("default")
                .snapshots()
                .map { snap -> snap.toObject(PrivacySettingsModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr, OperationType.GET, "users/$userId/privacy_settings/default")
                    }
                    throw error
                }
        )
    }

    // --- USER INITIALIZATION & PROFILE ---

    suspend fun ensureUserInitialized(firebaseUser: FirebaseUser): Result<Unit> = try {
        val uid = firebaseUser.uid
        val email = firebaseUser.email.orEmpty()
        val displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "مستخدم رفقة الذكر"
        val photoUrl = firebaseUser.photoUrl?.toString().orEmpty()

        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        if (!userSnap.exists()) {
            userRef.set(
                mapOf(
                    "userId" to uid,
                    "email" to email,
                    "role" to "USER",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val profileRef = db.collection("profiles").document(uid)
        val profileSnap = profileRef.get().await()
        if (!profileSnap.exists()) {
            val baseSlug = (email.substringBefore('@').replace(Regex("[^a-zA-Z0-9_]"), "")
                .lowercase().ifBlank { "dhikr" }).take(14)
            val suffix = uid.take(6).lowercase()
            val username = "${baseSlug}_$suffix"
            val inviteCode = "ref_${uid.take(8).lowercase()}"

            profileRef.set(
                mapOf(
                    "userId" to uid,
                    "username" to username,
                    "usernameLower" to username.lowercase(),
                    "displayName" to displayName,
                    "photoUrl" to photoUrl,
                    "bio" to "اجعل الذكر رفيق يومك",
                    "inviteCode" to inviteCode,
                    "privateAccount" to true,
                    "shareProgressWithFriends" to false,
                    "totalMemorizedSections" to 0L,
                    "completionPercent" to 0L,
                    "weeklyGoalSections" to 5L,
                    "weeklyCompletedSections" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("username_directory").document(username.lowercase()).set(
                mapOf(
                    "userId" to uid,
                    "username" to username,
                    "usernameLower" to username.lowercase(),
                    "displayName" to displayName,
                    "photoUrl" to photoUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("invitation_links").document(inviteCode).set(
                mapOf(
                    "code" to inviteCode,
                    "ownerUid" to uid,
                    "ownerUsername" to username,
                    "ownerDisplayName" to displayName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val privacyRef = db.collection("users").document(uid).collection("privacy_settings").document("default")
        if (!privacyRef.get().await().exists()) {
            privacyRef.set(
                mapOf(
                    "userId" to uid,
                    "privateAccount" to true,
                    "shareProgressWithFriends" to false,
                    "dailyWirdReminderEnabled" to true,
                    "encouragementNotificationsEnabled" to true,
                    "reminderHour" to 6L,
                    "reminderMinute" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${firebaseUser.uid}")
        Result.failure(e)
    }

    suspend fun updateProfile(
        displayName: String,
        newUsername: String,
        bio: String,
        photoUrl: String,
        weeklyGoalSections: Int
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanDisplay = displayName.trim()
        val cleanUser = newUsername.trim().replace(" ", "_")
        val lower = cleanUser.lowercase()
        require(cleanDisplay.isNotEmpty() && cleanDisplay.length <= 80) { "الاسم غير صالح" }
        require(cleanUser.length in 3..32 && cleanUser.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            "اسم المستخدم يجب أن يتكون من ٣ إلى ٣٢ حرفاً إنجليزياً أو أرقاماً"
        }

        val profileRef = db.collection("profiles").document(uid)
        val currentProfile = profileRef.get().await().toObject(UserProfile::class.java)
        val oldLower = currentProfile?.usernameLower.orEmpty()

        if (lower != oldLower) {
            val dirSnap = db.collection("username_directory").document(lower).get().await()
            if (dirSnap.exists() && dirSnap.getString("userId") != uid) {
                return Result.failure(IllegalArgumentException("اسم المستخدم مستخدم بالفعل، اختر اسماً آخر"))
            }
        }

        profileRef.update(
            mapOf(
                "displayName" to cleanDisplay,
                "username" to cleanUser,
                "usernameLower" to lower,
                "bio" to bio.trim().take(300),
                "photoUrl" to photoUrl.trim().take(1000),
                "weeklyGoalSections" to weeklyGoalSections.coerceIn(1, 200).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (oldLower.isNotBlank() && oldLower != lower) {
            runCatching { db.collection("username_directory").document(oldLower).delete().await() }
        }

        val dirRef = db.collection("username_directory").document(lower)
        val dirSnap = dirRef.get().await()
        if (dirSnap.exists()) {
            dirRef.update(
                mapOf(
                    "username" to cleanUser,
                    "displayName" to cleanDisplay,
                    "photoUrl" to photoUrl.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            dirRef.set(
                mapOf(
                    "userId" to uid,
                    "username" to cleanUser,
                    "usernameLower" to lower,
                    "displayName" to cleanDisplay,
                    "photoUrl" to photoUrl.trim().take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "profiles/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun updatePrivacyAndNotifications(
        privateAccount: Boolean,
        shareProgressWithFriends: Boolean,
        dailyWirdReminderEnabled: Boolean,
        encouragementNotificationsEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    ): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid)
            .collection("privacy_settings").document("default")
            .set(
                mapOf(
                    "userId" to uid,
                    "privateAccount" to privateAccount,
                    "shareProgressWithFriends" to shareProgressWithFriends,
                    "dailyWirdReminderEnabled" to dailyWirdReminderEnabled,
                    "encouragementNotificationsEnabled" to encouragementNotificationsEnabled,
                    "reminderHour" to reminderHour.coerceIn(0, 23).toLong(),
                    "reminderMinute" to reminderMinute.coerceIn(0, 59).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()

        db.collection("profiles").document(uid).update(
            mapOf(
                "privateAccount" to privateAccount,
                "shareProgressWithFriends" to shareProgressWithFriends,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        notifier.scheduleDailyWirdReminder(dailyWirdReminderEnabled, reminderHour, reminderMinute)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/privacy_settings/default")
        Result.failure(e)
    }

    suspend fun deleteAccountCompletely(): Result<Unit> = try {
        val user = auth.currentUser ?: throw IllegalStateException("المستخدم غير مسجل")
        val uid = user.uid
        val profile = db.collection("profiles").document(uid).get().await().toObject(UserProfile::class.java)
        if (profile != null) {
            if (profile.usernameLower.isNotBlank()) {
                runCatching { db.collection("username_directory").document(profile.usernameLower).delete().await() }
            }
            if (profile.inviteCode.isNotBlank()) {
                runCatching { db.collection("invitation_links").document(profile.inviteCode).delete().await() }
            }
        }
        runCatching { db.collection("profiles").document(uid).delete().await() }
        runCatching { db.collection("users").document(uid).delete().await() }

        withContext(Dispatchers.IO) {
            progressDao.clearUserProgress(uid)
            progressDao.clearUserReviews(uid)
            progressDao.clearUserAchievements(uid)
            progressDao.clearUserNotifications(uid)
            progressDao.clearUserPlaybackState(uid)
        }

        user.delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    // --- CLOUD CATALOG & USER DATA SYNC ---

    suspend fun syncAllFromCloudIfOnline(userId: String) = withContext(Dispatchers.IO) {
        try {
            syncPendingOfflineData(userId)

            val remoteSups = db.collection("supplications").get().await()
            if (!remoteSups.isEmpty) {
                val list = remoteSups.documents.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    SupplicationEntity(
                        id = doc.id,
                        slug = doc.getString("slug") ?: doc.id,
                        title = title,
                        subtitle = doc.getString("subtitle").orEmpty(),
                        sourceName = doc.getString("sourceName").orEmpty(),
                        sectionCount = (doc.getLong("sectionCount") ?: 0L).toInt(),
                        sortOrder = (doc.getLong("sortOrder") ?: 0L).toInt()
                    )
                }
                if (list.isNotEmpty()) supplicationDao.upsertSupplications(list)
            }

            val remoteSections = db.collection("supplication_sections").get().await()
            if (!remoteSections.isEmpty) {
                val list = remoteSections.documents.mapNotNull { doc ->
                    val supId = doc.getString("supplicationId") ?: return@mapNotNull null
                    val textTashkeel = doc.getString("arabicTextWithTashkeel") ?: return@mapNotNull null
                    SupplicationSectionEntity(
                        id = doc.id,
                        supplicationId = supId,
                        sectionNumber = (doc.getLong("sectionNumber") ?: 1L).toInt(),
                        arabicTextWithTashkeel = textTashkeel,
                        arabicTextPlain = doc.getString("arabicTextPlain") ?: SupplicationCatalog.stripTashkeel(textTashkeel)
                    )
                }
                if (list.isNotEmpty()) supplicationDao.upsertSections(list)
            }

            val remoteReaders = db.collection("readers").get().await()
            if (!remoteReaders.isEmpty) {
                val list = remoteReaders.documents.mapNotNull { doc ->
                    val name = doc.getString("name") ?: return@mapNotNull null
                    ReaderEntity(
                        id = doc.id,
                        name = name,
                        groupType = ReaderGroup.fromRaw(doc.getString("groupType")).name,
                        bio = doc.getString("bio").orEmpty(),
                        photoUrl = doc.getString("photoUrl").orEmpty(),
                        featuredOrder = (doc.getLong("featuredOrder") ?: 99L).toInt(),
                        verifiedSource = doc.getString("verifiedSource").orEmpty()
                    )
                }
                if (list.isNotEmpty()) readerDao.upsertReaders(list)
            }

            val remoteAudio = db.collection("audio_files").get().await()
            if (!remoteAudio.isEmpty) {
                val existingLocalMap = readerDao.getAudioFilesForReaderAndSupplication("", "")
                    .associateBy { it.id }
                val merged = remoteAudio.documents.mapNotNull { doc ->
                    val readerId = doc.getString("readerId") ?: return@mapNotNull null
                    val url = doc.getString("audioUrl") ?: return@mapNotNull null
                    val existing = readerDao.getAudioById(doc.id)
                    AudioFileEntity(
                        id = doc.id,
                        readerId = readerId,
                        readerName = doc.getString("readerName").orEmpty(),
                        readerGroup = ReaderGroup.fromRaw(doc.getString("readerGroup")).name,
                        supplicationId = doc.getString("supplicationId").orEmpty(),
                        sectionNumber = (doc.getLong("sectionNumber") ?: 0L).toInt(),
                        title = doc.getString("title").orEmpty(),
                        audioUrl = url,
                        localFilePath = existing?.localFilePath,
                        downloadedBytes = existing?.downloadedBytes ?: 0L,
                        totalBytes = (doc.getLong("fileSizeBytes") ?: existing?.totalBytes ?: 0L),
                        downloadStatus = existing?.downloadStatus ?: DownloadStatus.NOT_DOWNLOADED.name,
                        durationMs = (doc.getLong("durationMs") ?: 0L),
                        verifiedPermission = doc.getBoolean("verifiedPermission") ?: true
                    )
                }
                if (merged.isNotEmpty()) readerDao.upsertAudioFiles(merged)
                existingLocalMap.size // no-op reference avoided
            }

            // Pull user's cloud progress/reviews/achievements if local is empty
            val remoteProgress = db.collection("users").document(userId)
                .collection("memorization_progress").get().await()
            if (!remoteProgress.isEmpty) {
                val entities = remoteProgress.documents.mapNotNull { doc ->
                    val supId = doc.getString("supplicationId") ?: return@mapNotNull null
                    val secNum = (doc.getLong("sectionNumber") ?: return@mapNotNull null).toInt()
                    LocalProgressEntity(
                        id = doc.id,
                        userId = userId,
                        supplicationId = supId,
                        sectionNumber = secNum,
                        status = MemorizationStatus.fromRaw(doc.getString("status")).name,
                        highestStage = (doc.getLong("highestStage") ?: 0L).toInt(),
                        lastScorePercent = (doc.getLong("lastScorePercent") ?: 0L).toInt(),
                        bookmarked = doc.getBoolean("bookmarked") ?: false,
                        updatedAtMs = doc.getTimestamp("updatedAt")?.toDate()?.time ?: System.currentTimeMillis(),
                        pendingSync = false
                    )
                }
                if (entities.isNotEmpty()) progressDao.upsertProgressList(entities)
            }

            val remoteReviews = db.collection("users").document(userId)
                .collection("review_schedule").get().await()
            if (!remoteReviews.isEmpty) {
                val entities = remoteReviews.documents.mapNotNull { doc ->
                    val supId = doc.getString("supplicationId") ?: return@mapNotNull null
                    val secNum = (doc.getLong("sectionNumber") ?: return@mapNotNull null).toInt()
                    LocalReviewEntity(
                        id = doc.id,
                        userId = userId,
                        supplicationId = supId,
                        sectionNumber = secNum,
                        intervalDays = (doc.getLong("intervalDays") ?: 1L).toInt(),
                        nextReviewEpochMs = doc.getLong("nextReviewEpochMs") ?: System.currentTimeMillis(),
                        completedReviews = (doc.getLong("completedReviews") ?: 0L).toInt(),
                        updatedAtMs = doc.getTimestamp("updatedAt")?.toDate()?.time ?: System.currentTimeMillis(),
                        pendingSync = false
                    )
                }
                if (entities.isNotEmpty()) progressDao.upsertReviews(entities)
            }

            val remoteNotifs = db.collection("users").document(userId)
                .collection("notifications").get().await()
            if (!remoteNotifs.isEmpty) {
                val entities = remoteNotifs.documents.mapNotNull { doc ->
                    LocalNotificationEntity(
                        id = doc.id,
                        userId = userId,
                        title = doc.getString("title") ?: return@mapNotNull null,
                        body = doc.getString("body") ?: return@mapNotNull null,
                        type = NotificationType.fromRaw(doc.getString("type")).name,
                        isRead = doc.getBoolean("read") ?: false,
                        createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
                if (entities.isNotEmpty()) progressDao.upsertNotifications(entities)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Safe offline fallback — local Room data stays active
            handleFirestoreError(e, OperationType.LIST, "syncAllFromCloudIfOnline")
        }
    }

    suspend fun syncPendingOfflineData(userId: String) = withContext(Dispatchers.IO) {
        if (auth.currentUser?.uid != userId) return@withContext
        try {
            val pendingProgress = progressDao.getPendingProgress(userId)
            for (item in pendingProgress) {
                val docRef = db.collection("users").document(userId)
                    .collection("memorization_progress").document(item.id)
                val snap = docRef.get().await()
                if (!snap.exists()) {
                    val createPayload = mapOf(
                        "userId" to userId,
                        "supplicationId" to item.supplicationId,
                        "sectionNumber" to item.sectionNumber.toLong(),
                        "status" to item.status,
                        "highestStage" to item.highestStage.toLong(),
                        "lastScorePercent" to item.lastScorePercent.toLong(),
                        "bookmarked" to item.bookmarked,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                } else {
                    val updatePayload = mapOf(
                        "status" to item.status,
                        "highestStage" to item.highestStage.toLong(),
                        "lastScorePercent" to item.lastScorePercent.toLong(),
                        "bookmarked" to item.bookmarked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updatePayload).await()
                }
                progressDao.markProgressSynced(item.id)
            }

            val pendingReviews = progressDao.getPendingReviews(userId)
            for (rev in pendingReviews) {
                val docRef = db.collection("users").document(userId)
                    .collection("review_schedule").document(rev.id)
                val snap = docRef.get().await()
                if (!snap.exists()) {
                    val createPayload = mapOf(
                        "userId" to userId,
                        "supplicationId" to rev.supplicationId,
                        "sectionNumber" to rev.sectionNumber.toLong(),
                        "intervalDays" to rev.intervalDays.toLong(),
                        "nextReviewEpochMs" to rev.nextReviewEpochMs,
                        "completedReviews" to rev.completedReviews.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                } else {
                    val updatePayload = mapOf(
                        "intervalDays" to rev.intervalDays.toLong(),
                        "nextReviewEpochMs" to rev.nextReviewEpochMs,
                        "completedReviews" to rev.completedReviews.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updatePayload).await()
                }
                progressDao.markReviewSynced(rev.id)
            }

            val pendingAchievements = progressDao.getPendingAchievements(userId)
            for (ach in pendingAchievements) {
                val docRef = db.collection("users").document(userId)
                    .collection("achievements").document(ach.id)
                if (!docRef.get().await().exists()) {
                    docRef.set(
                        mapOf(
                            "userId" to userId,
                            "code" to ach.code,
                            "title" to ach.title,
                            "message" to ach.message,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                progressDao.markAchievementSynced(ach.id)
            }

            val playback = progressDao.getPlaybackStateOnce(userId)
            if (playback != null && playback.pendingSync) {
                db.collection("users").document(userId)
                    .collection("playback_settings").document("default")
                    .set(
                        mapOf(
                            "userId" to userId,
                            "preferredReaderId" to playback.preferredReaderId,
                            "playbackSpeed" to playback.playbackSpeed.toDouble(),
                            "repeatMode" to playback.repeatMode,
                            "repeatCount" to playback.repeatCount.toLong(),
                            "rangeStartSection" to playback.rangeStartSection.toLong(),
                            "rangeEndSection" to playback.rangeEndSection.toLong(),
                            "lastSupplicationId" to playback.lastSupplicationId,
                            "lastSectionNumber" to playback.lastSectionNumber.toLong(),
                            "lastPositionMs" to playback.lastPositionMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                progressDao.upsertPlaybackState(playback.copy(pendingSync = false))
            }

            updateProfileSummaryStats(userId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Will retry automatically when network returns
        }
    }

    private suspend fun updateProfileSummaryStats(userId: String) {
        val allSectionsCount = supplicationDao.getSupplicationsOnce().sumOf { it.sectionCount }.coerceAtLeast(1)
        val progress = progressDao.getPendingProgress(userId) // We want all progress, let's check via query:
        // Wait: let's read directly from Firestore or keep Room count:
        val snap = db.collection("users").document(userId)
            .collection("memorization_progress").get().await()
        val memorizedCount = snap.documents.count {
            val st = it.getString("status")
            st == MemorizationStatus.MEMORIZED.name || st == MemorizationStatus.TESTED.name
        }
        val percent = ((memorizedCount * 100) / allSectionsCount).coerceIn(0, 100)
        db.collection("profiles").document(userId).update(
            mapOf(
                "totalMemorizedSections" to memorizedCount.toLong(),
                "completionPercent" to percent.toLong(),
                "weeklyCompletedSections" to memorizedCount.toLong().coerceAtMost(200L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- READING, MEMORIZATION & SPACED REPETITION (OFFLINE-FIRST) ---

    suspend fun toggleBookmark(userId: String, supplicationId: String, sectionNumber: Int) = withContext(Dispatchers.IO) {
        val docId = "${userId}_${supplicationId}_$sectionNumber"
        val current = progressDao.getProgressById(docId)
        val updated = (current ?: LocalProgressEntity(
            id = docId,
            userId = userId,
            supplicationId = supplicationId,
            sectionNumber = sectionNumber,
            status = MemorizationStatus.READ.name
        )).copy(
            bookmarked = !(current?.bookmarked ?: false),
            updatedAtMs = System.currentTimeMillis(),
            pendingSync = true
        )
        progressDao.upsertProgress(updated)
        syncPendingOfflineData(userId)
    }

    suspend fun markSectionRead(
        userId: String,
        supplicationId: String,
        sectionNumber: Int,
        encouragementEnabled: Boolean = true
    ): String? = withContext(Dispatchers.IO) {
        val docId = "${userId}_${supplicationId}_$sectionNumber"
        val current = progressDao.getProgressById(docId)
        val currentStatus = MemorizationStatus.fromRaw(current?.status)
        val nextStatus = if (currentStatus == MemorizationStatus.UNREAD) MemorizationStatus.READ else currentStatus
        val updated = (current ?: LocalProgressEntity(
            id = docId,
            userId = userId,
            supplicationId = supplicationId,
            sectionNumber = sectionNumber
        )).copy(
            status = nextStatus.name,
            updatedAtMs = System.currentTimeMillis(),
            pendingSync = true
        )
        progressDao.upsertProgress(updated)
        var msg = grantAchievementIfNew(
            userId = userId,
            code = EncouragementMessages.FIRST_SECTION_READ_CODE,
            title = EncouragementMessages.FIRST_SECTION_READ_TITLE,
            message = EncouragementMessages.FIRST_SECTION_READ_MSG,
            showPush = encouragementEnabled
        )
        val compMsg = checkSupplicationCompletionAchievement(userId, supplicationId, encouragementEnabled)
        if (compMsg != null) msg = compMsg
        syncPendingOfflineData(userId)
        msg
    }

    suspend fun recordMemorizationStage(
        userId: String,
        supplicationId: String,
        sectionNumber: Int,
        stageCompleted: Int,
        scorePercent: Int,
        encouragementEnabled: Boolean
    ): String? = withContext(Dispatchers.IO) {
        val docId = "${userId}_${supplicationId}_$sectionNumber"
        val current = progressDao.getProgressById(docId)
        val bestStage = maxOf(current?.highestStage ?: 0, stageCompleted)
        val nextStatus = when {
            stageCompleted >= 5 && scorePercent >= 70 -> MemorizationStatus.TESTED
            stageCompleted >= 4 -> MemorizationStatus.MEMORIZED
            else -> {
                val cur = MemorizationStatus.fromRaw(current?.status)
                if (cur == MemorizationStatus.UNREAD) MemorizationStatus.READ else cur
            }
        }

        val updated = (current ?: LocalProgressEntity(
            id = docId,
            userId = userId,
            supplicationId = supplicationId,
            sectionNumber = sectionNumber
        )).copy(
            status = nextStatus.name,
            highestStage = bestStage,
            lastScorePercent = scorePercent.coerceIn(0, 100),
            updatedAtMs = System.currentTimeMillis(),
            pendingSync = true
        )
        progressDao.upsertProgress(updated)

        var unlockedMessage: String? = null

        if (nextStatus == MemorizationStatus.MEMORIZED || nextStatus == MemorizationStatus.TESTED) {
            scheduleSpacedRepetition(userId, supplicationId, sectionNumber, isReviewCompletion = stageCompleted == 5)
            val firstMsg = grantAchievementIfNew(
                userId = userId,
                code = EncouragementMessages.FIRST_MEMORIZED_CODE,
                title = EncouragementMessages.FIRST_MEMORIZED_TITLE,
                message = EncouragementMessages.FIRST_MEMORIZED_MSG,
                showPush = encouragementEnabled
            )
            if (firstMsg != null) unlockedMessage = firstMsg
        }

        if (stageCompleted == 5 && scorePercent >= 70) {
            val revMsg = grantAchievementIfNew(
                userId = userId,
                code = EncouragementMessages.COMPLETED_REVIEW_CODE,
                title = EncouragementMessages.COMPLETED_REVIEW_TITLE,
                message = EncouragementMessages.COMPLETED_REVIEW_MSG,
                showPush = encouragementEnabled
            )
            if (revMsg != null) unlockedMessage = revMsg
        }

        val supMsg = checkSupplicationCompletionAchievement(userId, supplicationId, encouragementEnabled)
        if (supMsg != null) unlockedMessage = supMsg

        syncPendingOfflineData(userId)
        unlockedMessage
    }

    private suspend fun scheduleSpacedRepetition(
        userId: String,
        supplicationId: String,
        sectionNumber: Int,
        isReviewCompletion: Boolean
    ) {
        val intervals = listOf(1, 3, 7, 14, 30)
        val docId = "${userId}_${supplicationId}_$sectionNumber"
        val existing = progressDao.getReviewById(docId)
        val nextInterval = if (existing == null) {
            1
        } else if (isReviewCompletion) {
            val idx = intervals.indexOf(existing.intervalDays)
            if (idx in 0 until intervals.lastIndex) intervals[idx + 1] else 30
        } else {
            existing.intervalDays
        }
        val nextEpoch = System.currentTimeMillis() + nextInterval * 86_400_000L
        progressDao.upsertReview(
            LocalReviewEntity(
                id = docId,
                userId = userId,
                supplicationId = supplicationId,
                sectionNumber = sectionNumber,
                intervalDays = nextInterval,
                nextReviewEpochMs = nextEpoch,
                completedReviews = (existing?.completedReviews ?: 0) + if (isReviewCompletion) 1 else 0,
                updatedAtMs = System.currentTimeMillis(),
                pendingSync = true
            )
        )
    }

    suspend fun rescheduleReviewManually(
        userId: String,
        supplicationId: String,
        sectionNumber: Int,
        intervalDays: Int
    ) = withContext(Dispatchers.IO) {
        val validInterval = if (intervalDays in listOf(1, 3, 7, 14, 30)) intervalDays else 3
        val docId = "${userId}_${supplicationId}_$sectionNumber"
        val existing = progressDao.getReviewById(docId)
        val nextEpoch = System.currentTimeMillis() + validInterval * 86_400_000L
        progressDao.upsertReview(
            LocalReviewEntity(
                id = docId,
                userId = userId,
                supplicationId = supplicationId,
                sectionNumber = sectionNumber,
                intervalDays = validInterval,
                nextReviewEpochMs = nextEpoch,
                completedReviews = existing?.completedReviews ?: 0,
                updatedAtMs = System.currentTimeMillis(),
                pendingSync = true
            )
        )
        syncPendingOfflineData(userId)
    }

    private suspend fun checkSupplicationCompletionAchievement(
        userId: String,
        supplicationId: String,
        showPush: Boolean = true
    ): String? {
        val total = supplicationDao.getSectionsOnce(supplicationId).size
        if (total == 0) return null
        val snapList = progressDao.getPendingProgress(userId)
        // Also inspect all via direct DB? Let's add count check using getProgressById for 1..total
        var completedCount = 0
        for (sec in 1..total) {
            val item = progressDao.getProgressById("${userId}_${supplicationId}_$sec")
            if (item != null && item.status != MemorizationStatus.UNREAD.name) {
                completedCount++
            }
        }
        if (completedCount >= total) {
            return when (supplicationId) {
                SupplicationCatalog.DUA_SABAH_ID -> grantAchievementIfNew(
                    userId,
                    EncouragementMessages.COMPLETED_SABAH_CODE,
                    EncouragementMessages.COMPLETED_SABAH_TITLE,
                    EncouragementMessages.COMPLETED_SABAH_MSG,
                    showPush
                )
                SupplicationCatalog.DUA_KUMAYL_ID -> grantAchievementIfNew(
                    userId,
                    EncouragementMessages.COMPLETED_KUMAYL_CODE,
                    EncouragementMessages.COMPLETED_KUMAYL_TITLE,
                    EncouragementMessages.COMPLETED_KUMAYL_MSG,
                    showPush
                )
                else -> null
            }
        }
        return null
    }

    suspend fun grantWeeklyGoalAchievementIfReached(
        userId: String,
        memorizedTotal: Int,
        weeklyGoal: Int,
        showPush: Boolean
    ): String? = withContext(Dispatchers.IO) {
        if (memorizedTotal >= weeklyGoal) {
            val msg = grantAchievementIfNew(
                userId,
                EncouragementMessages.WEEKLY_GOAL_CODE,
                EncouragementMessages.WEEKLY_GOAL_TITLE,
                EncouragementMessages.WEEKLY_GOAL_MSG,
                showPush
            )
            syncPendingOfflineData(userId)
            msg
        } else null
    }

    private suspend fun grantAchievementIfNew(
        userId: String,
        code: String,
        title: String,
        message: String,
        showPush: Boolean
    ): String? {
        val achId = "${userId}_$code"
        val inserted = progressDao.insertAchievementIfAbsent(
            LocalAchievementEntity(
                id = achId,
                userId = userId,
                code = code,
                title = title,
                message = message,
                createdAtMs = System.currentTimeMillis(),
                pendingSync = true
            )
        )
        if (inserted != -1L) {
            val notifId = UUID.randomUUID().toString().replace("-", "").take(20)
            progressDao.upsertNotification(
                LocalNotificationEntity(
                    id = notifId,
                    userId = userId,
                    title = title,
                    body = message,
                    type = NotificationType.ENCOURAGEMENT.name,
                    isRead = false,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            if (showPush) {
                notifier.showLocalNotification(achId.hashCode(), title, message)
            }
            return message
        }
        return null
    }

    suspend fun savePlaybackState(state: LocalPlaybackStateEntity) = withContext(Dispatchers.IO) {
        progressDao.upsertPlaybackState(state.copy(updatedAtMs = System.currentTimeMillis(), pendingSync = true))
    }

    suspend fun markNotificationsRead(userId: String) = withContext(Dispatchers.IO) {
        progressDao.markAllNotificationsRead(userId)
    }

    suspend fun recordDownloadInCloud(audio: AudioFileEntity) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val docRef = db.collection("users").document(uid)
                .collection("downloads").document(audio.id)
            val snap = docRef.get().await()
            val statusStr = if (audio.downloadStatus == DownloadStatus.COMPLETED.name) "COMPLETED" else "PAUSED"
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "audioId" to audio.id,
                        "supplicationId" to audio.supplicationId,
                        "readerId" to audio.readerId,
                        "sectionNumber" to audio.sectionNumber.toLong(),
                        "fileSizeBytes" to audio.totalBytes,
                        "status" to statusStr,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "fileSizeBytes" to audio.totalBytes,
                        "status" to statusStr,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Offline-safe
        }
    }

    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun registerConnectivitySync(context: Context, onConnected: () -> Unit): ConnectivityManager.NetworkCallback {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onConnected()
            }
        }
        runCatching { cm.registerDefaultNetworkCallback(callback) }
        return callback
    }
}
