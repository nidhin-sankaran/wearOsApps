package com.example.pomorado.data.local

import androidx.room.*
import com.example.pomorado.data.model.FocusSession
import com.example.pomorado.data.model.Task
import kotlinx.coroutines.flow.Flow

@Dao
interface PomoradoDao {
    @Query("SELECT * FROM tasks ORDER BY id ASC")
    fun getAllTasks(): Flow<List<Task>>

    @Update
    suspend fun updateTask(task: Task)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    @Insert
    suspend fun insertSession(session: FocusSession)

    @Query("SELECT * FROM focus_sessions WHERE timestamp >= :sinceTimestamp")
    fun getSessionsSince(sinceTimestamp: Long): Flow<List<FocusSession>>

    @Query("DELETE FROM focus_sessions WHERE taskId = :taskId")
    suspend fun deleteSessionsForTask(taskId: Int)
    
    @Query("DELETE FROM focus_sessions WHERE timestamp < :olderThanTimestamp")
    suspend fun deleteOldSessions(olderThanTimestamp: Long)

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllSessions()
}
