package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SupplicationDao {
    @Query("SELECT * FROM supplications ORDER BY sortOrder ASC")
    fun observeSupplications(): Flow<List<SupplicationEntity>>

    @Query("SELECT * FROM supplications ORDER BY sortOrder ASC")
    suspend fun getSupplicationsOnce(): List<SupplicationEntity>

    @Query("SELECT * FROM supplication_sections WHERE supplicationId = :supplicationId ORDER BY sectionNumber ASC")
    fun observeSections(supplicationId: String): Flow<List<SupplicationSectionEntity>>

    @Query("SELECT * FROM supplication_sections WHERE supplicationId = :supplicationId ORDER BY sectionNumber ASC")
    suspend fun getSectionsOnce(supplicationId: String): List<SupplicationSectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupplications(items: List<SupplicationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSections(items: List<SupplicationSectionEntity>)

    @Query("DELETE FROM supplication_sections WHERE id = :sectionId")
    suspend fun deleteSection(sectionId: String)
}

@Dao
interface ReaderDao {
    @Query("SELECT * FROM readers ORDER BY featuredOrder ASC, name ASC")
    fun observeReaders(): Flow<List<ReaderEntity>>

    @Query("SELECT * FROM readers ORDER BY featuredOrder ASC, name ASC")
    suspend fun getReadersOnce(): List<ReaderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReaders(readers: List<ReaderEntity>)

    @Query("DELETE FROM readers WHERE id = :readerId")
    suspend fun deleteReader(readerId: String)

    @Query("SELECT * FROM audio_files ORDER BY sectionNumber ASC")
    fun observeAllAudioFiles(): Flow<List<AudioFileEntity>>

    @Query("SELECT * FROM audio_files WHERE readerId = :readerId AND supplicationId = :supplicationId ORDER BY sectionNumber ASC")
    suspend fun getAudioFilesForReaderAndSupplication(readerId: String, supplicationId: String): List<AudioFileEntity>

    @Query("SELECT * FROM audio_files WHERE id = :audioId LIMIT 1")
    suspend fun getAudioById(audioId: String): AudioFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudioFiles(files: List<AudioFileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudioFile(file: AudioFileEntity)

    @Query("DELETE FROM audio_files WHERE id = :audioId")
    suspend fun deleteAudioFile(audioId: String)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM memorization_progress WHERE userId = :userId")
    fun observeProgress(userId: String): Flow<List<LocalProgressEntity>>

    @Query("SELECT * FROM memorization_progress WHERE userId = :userId AND supplicationId = :supplicationId ORDER BY sectionNumber ASC")
    fun observeSupplicationProgress(userId: String, supplicationId: String): Flow<List<LocalProgressEntity>>

    @Query("SELECT * FROM memorization_progress WHERE userId = :userId AND pendingSync = 1")
    suspend fun getPendingProgress(userId: String): List<LocalProgressEntity>

    @Query("SELECT * FROM memorization_progress WHERE id = :id LIMIT 1")
    suspend fun getProgressById(id: String): LocalProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: LocalProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgressList(entities: List<LocalProgressEntity>)

    @Query("UPDATE memorization_progress SET pendingSync = 0 WHERE id = :id")
    suspend fun markProgressSynced(id: String)

    @Query("SELECT * FROM review_schedule WHERE userId = :userId ORDER BY nextReviewEpochMs ASC")
    fun observeReviews(userId: String): Flow<List<LocalReviewEntity>>

    @Query("SELECT * FROM review_schedule WHERE userId = :userId AND pendingSync = 1")
    suspend fun getPendingReviews(userId: String): List<LocalReviewEntity>

    @Query("SELECT * FROM review_schedule WHERE id = :id LIMIT 1")
    suspend fun getReviewById(id: String): LocalReviewEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReview(entity: LocalReviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReviews(entities: List<LocalReviewEntity>)

    @Query("UPDATE review_schedule SET pendingSync = 0 WHERE id = :id")
    suspend fun markReviewSynced(id: String)

    @Query("SELECT * FROM achievements WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observeAchievements(userId: String): Flow<List<LocalAchievementEntity>>

    @Query("SELECT * FROM achievements WHERE userId = :userId AND pendingSync = 1")
    suspend fun getPendingAchievements(userId: String): List<LocalAchievementEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementIfAbsent(entity: LocalAchievementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(entities: List<LocalAchievementEntity>)

    @Query("UPDATE achievements SET pendingSync = 0 WHERE id = :id")
    suspend fun markAchievementSynced(id: String)

    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observeNotifications(userId: String): Flow<List<LocalNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(entity: LocalNotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotifications(entities: List<LocalNotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: String)

    @Query("SELECT * FROM playback_settings WHERE userId = :userId LIMIT 1")
    fun observePlaybackState(userId: String): Flow<LocalPlaybackStateEntity?>

    @Query("SELECT * FROM playback_settings WHERE userId = :userId LIMIT 1")
    suspend fun getPlaybackStateOnce(userId: String): LocalPlaybackStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaybackState(state: LocalPlaybackStateEntity)

    @Query("DELETE FROM memorization_progress WHERE userId = :userId")
    suspend fun clearUserProgress(userId: String)

    @Query("DELETE FROM review_schedule WHERE userId = :userId")
    suspend fun clearUserReviews(userId: String)

    @Query("DELETE FROM achievements WHERE userId = :userId")
    suspend fun clearUserAchievements(userId: String)

    @Query("DELETE FROM notifications WHERE userId = :userId")
    suspend fun clearUserNotifications(userId: String)

    @Query("DELETE FROM playback_settings WHERE userId = :userId")
    suspend fun clearUserPlaybackState(userId: String)
}
