package com.cong.smartalarm.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.cong.smartalarm.core.database.entity.ContributionClipEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ContributionDao {
    @Insert
    suspend fun insert(clip: ContributionClipEntity): Long

    @Query("SELECT * FROM contribution_clips ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ContributionClipEntity>>

    @Query("SELECT dirName FROM contribution_clips")
    suspend fun allDirNames(): List<String>

    @Query("SELECT * FROM contribution_clips WHERE clipId = :clipId")
    suspend fun get(clipId: Int): ContributionClipEntity?

    @Query("DELETE FROM contribution_clips WHERE clipId = :clipId")
    suspend fun delete(clipId: Int)

    @Query("SELECT * FROM contribution_clips WHERE uploaded = 0 ORDER BY createdAt")
    suspend fun unsent(): List<ContributionClipEntity>

    @Query("UPDATE contribution_clips SET uploaded = 1 WHERE clipId = :clipId")
    suspend fun markUploaded(clipId: Int)

    @Query("UPDATE contribution_clips SET uploaded = 0 WHERE uploaded = 1")
    suspend fun markAllNotUploaded()

    @Query("DELETE FROM contribution_clips")
    suspend fun deleteAll()
}
