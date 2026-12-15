package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MemorizationStatus
import com.example.domain.model.RepeatMode

@Entity(tableName = "supplications")
data class SupplicationEntity(
    @PrimaryKey val id: String,
    val slug: String,
    val title: String,
    val subtitle: String,
    val sourceName: String,
    val sectionCount: Int,
    val sortOrder: Int
)

@Entity(tableName = "supplication_sections")
data class SupplicationSectionEntity(
    @PrimaryKey val id: String,
    val supplicationId: String,
    val sectionNumber: Int,
    val arabicTextWithTashkeel: String,
    val arabicTextPlain: String
)

@Entity(tableName = "readers")
data class ReaderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val groupType: String,
    val bio: String,
    val photoUrl: String,
    val featuredOrder: Int,
    val verifiedSource: String
)

@Entity(tableName = "audio_files")
data class AudioFileEntity(
    @PrimaryKey val id: String,
    val readerId: String,
    val readerName: String,
    val readerGroup: String,
    val supplicationId: String,
    val sectionNumber: Int, // 0 = full supplication audio, >=1 = specific section audio
    val title: String,
    val audioUrl: String,
    val localFilePath: String? = null,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadStatus: String = DownloadStatus.NOT_DOWNLOADED.name,
    val durationMs: Long = 0L,
    val verifiedPermission: Boolean = true
)

@Entity(tableName = "memorization_progress")
data class LocalProgressEntity(
    @PrimaryKey val id: String, // "${userId}_${supplicationId}_${sectionNumber}"
    val userId: String,
    val supplicationId: String,
    val sectionNumber: Int,
    val status: String = MemorizationStatus.UNREAD.name,
    val highestStage: Int = 0,
    val lastScorePercent: Int = 0,
    val bookmarked: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(tableName = "review_schedule")
data class LocalReviewEntity(
    @PrimaryKey val id: String, // "${userId}_${supplicationId}_${sectionNumber}"
    val userId: String,
    val supplicationId: String,
    val sectionNumber: Int,
    val intervalDays: Int = 1,
    val nextReviewEpochMs: Long,
    val completedReviews: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(tableName = "achievements")
data class LocalAchievementEntity(
    @PrimaryKey val id: String, // "${userId}_${code}"
    val userId: String,
    val code: String,
    val title: String,
    val message: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Entity(tableName = "notifications")
data class LocalNotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val type: String,
    val isRead: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playback_settings")
data class LocalPlaybackStateEntity(
    @PrimaryKey val userId: String,
    val preferredReaderId: String = SupplicationCatalog.READER_HAMAD_ID,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: String = RepeatMode.NONE.name,
    val repeatCount: Int = 1,
    val rangeStartSection: Int = 1,
    val rangeEndSection: Int = 5,
    val lastSupplicationId: String = SupplicationCatalog.DUA_SABAH_ID,
    val lastSectionNumber: Int = 1,
    val lastPositionMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)
