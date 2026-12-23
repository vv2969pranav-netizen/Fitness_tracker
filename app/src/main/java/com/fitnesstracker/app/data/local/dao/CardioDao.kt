package com.fitnesstracker.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.fitnesstracker.app.data.local.entity.CardioDistanceRow
import com.fitnesstracker.app.data.local.entity.CardioPointEntity
import com.fitnesstracker.app.data.local.entity.CardioSessionEntity
import com.fitnesstracker.app.data.local.entity.CardioSplitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CardioDao {
    @Query("SELECT * FROM cardio_sessions ORDER BY startedAt DESC")
    fun observeAllSessions(): Flow<List<CardioSessionEntity>>

    @Query("SELECT * FROM cardio_sessions ORDER BY startedAt DESC LIMIT :limit")
    fun observeRecentSessions(limit: Int): Flow<List<CardioSessionEntity>>

    @Query("SELECT * FROM cardio_sessions WHERE id = :sessionId LIMIT 1")
    fun observeSessionById(sessionId: Long): Flow<CardioSessionEntity?>

    @Query("SELECT * FROM cardio_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: Long): CardioSessionEntity?

    @Query("SELECT * FROM cardio_points WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    fun observePointsForSession(sessionId: Long): Flow<List<CardioPointEntity>>

    @Query("SELECT * FROM cardio_points WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    suspend fun getPointsForSession(sessionId: Long): List<CardioPointEntity>

    @Query("SELECT * FROM cardio_splits WHERE sessionId = :sessionId ORDER BY splitIndex ASC")
    fun observeSplitsForSession(sessionId: Long): Flow<List<CardioSplitEntity>>

    @Query("SELECT * FROM cardio_splits WHERE sessionId = :sessionId ORDER BY splitIndex ASC")
    suspend fun getSplitsForSession(sessionId: Long): List<CardioSplitEntity>

    @Query(
        """
        SELECT startedAt, distanceMeters
        FROM cardio_sessions
        WHERE startedAt >= :sinceMillis
        ORDER BY startedAt ASC
        """
    )
    fun observeDistancesSince(sinceMillis: Long): Flow<List<CardioDistanceRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: CardioSessionEntity): Long

    @Update
    suspend fun updateSession(session: CardioSessionEntity)

    @Query("DELETE FROM cardio_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoints(points: List<CardioPointEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplits(splits: List<CardioSplitEntity>)

    @Transaction
    suspend fun insertCompleteSession(
        session: CardioSessionEntity,
        points: List<CardioPointEntity>,
        splits: List<CardioSplitEntity>
    ): Long {
        val sessionId = insertSession(session)
        if (points.isNotEmpty()) {
            insertPoints(points.map { it.copy(sessionId = sessionId) })
        }
        if (splits.isNotEmpty()) {
            insertSplits(splits.map { it.copy(sessionId = sessionId) })
        }
        return sessionId
    }
}
