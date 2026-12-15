package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ReaderGroup(val arabicTitle: String) {
    HAMAD_ABU_ALI("حمد أبو علي"),
    IRAQI("القراء العراقيون"),
    IRANIAN("القراء الإيرانيون");

    companion object {
        fun fromRaw(raw: String?): ReaderGroup =
            entries.firstOrNull { it.name == raw } ?: HAMAD_ABU_ALI
    }
}

enum class MemorizationStatus(val arabicLabel: String) {
    UNREAD("غير مقروء"),
    READ("مقروء"),
    MEMORIZED("محفوظ"),
    TESTED("مجتاز للاختبار");

    companion object {
        fun fromRaw(raw: String?): MemorizationStatus =
            entries.firstOrNull { it.name == raw } ?: UNREAD
    }
}

enum class RepeatMode(val arabicLabel: String) {
    NONE("بدون تكرار"),
    SINGLE_SECTION("تكرار مقطع واحد"),
    SECTION_RANGE("تكرار مجموعة مقاطع"),
    FULL_SUPPLICATION("تكرار الدعاء كاملاً"),
    INFINITE("تكرار مستمر");

    companion object {
        fun fromRaw(raw: String?): RepeatMode =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class ContinueMode(val arabicLabel: String) {
    FROM_START("البدء من أول الدعاء"),
    RESUME_LAST("الاستمرار من آخر موضع"),
    SPECIFIC_SECTION("اختيار مقطع معين"),
    AUTO_NEXT("الانتقال التلقائي للمقطع التالي"),
    REPLAY_CURRENT("إعادة المقطع الحالي")
}

enum class DownloadStatus(val arabicLabel: String) {
    NOT_DOWNLOADED("غير محمّل"),
    DOWNLOADING("جاري التحميل"),
    PAUSED("متوقف مؤقتاً"),
    COMPLETED("محمّل دون إنترنت"),
    FAILED("فشل التحميل");

    companion object {
        fun fromRaw(raw: String?): DownloadStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_DOWNLOADED
    }
}

enum class FriendRequestStatus {
    PENDING, ACCEPTED, REJECTED;

    companion object {
        fun fromRaw(raw: String?): FriendRequestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NotificationType(val arabicLabel: String) {
    ENCOURAGEMENT("تشجيع"),
    REMINDER("تذكير الورد"),
    SOCIAL("الرفقة"),
    ADMIN("إشعار الإدارة");

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: ENCOURAGEMENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val role: String = "USER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val bio: String = "",
    val inviteCode: String = "",
    val privateAccount: Boolean = true,
    val shareProgressWithFriends: Boolean = false,
    val totalMemorizedSections: Long = 0L,
    val completionPercent: Long = 0L,
    val weeklyGoalSections: Long = 5L,
    val weeklyCompletedSections: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UsernameDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequestModel(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val receiverUid: String = "",
    val senderUsername: String = "",
    val senderDisplayName: String = "",
    val receiverUsername: String = "",
    val status: String = FriendRequestStatus.PENDING.name,
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendshipModel(
    @DocumentId val id: String = "",
    val user1Uid: String = "",
    val user2Uid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockModel(
    @DocumentId val id: String = "",
    val blockerUid: String = "",
    val blockedUid: String = "",
    val blockedUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupModel(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val inviteCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupMemberModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val groupId: String = "",
    val groupOwnerUid: String = "",
    val displayName: String = "",
    val username: String = "",
    val role: String = "MEMBER",
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChallengeModel(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val supplicationId: String = "",
    val title: String = "",
    val targetSections: Long = 1L,
    val creatorUid: String = "",
    val memberUids: List<String> = emptyList(),
    val completedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvitationLinkModel(
    @DocumentId val id: String = "",
    val code: String = "",
    val ownerUid: String = "",
    val ownerUsername: String = "",
    val ownerDisplayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivacySettingsModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val privateAccount: Boolean = true,
    val shareProgressWithFriends: Boolean = false,
    val dailyWirdReminderEnabled: Boolean = true,
    val encouragementNotificationsEnabled: Boolean = true,
    val reminderHour: Long = 6L,
    val reminderMinute: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportModel(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetId: String = "",
    val targetType: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun deterministicPairId(uidA: String, uidB: String): String =
    if (uidA < uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"
