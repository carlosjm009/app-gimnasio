package com.migimnasio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class ColorSetsForDate(
    val dateKey: String,
    val colorKey: String,
    val totalSets: Int
)

@Dao
interface WorkoutLogDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: WorkoutLogEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(logs: List<WorkoutLogEntity>)

    @Update
    suspend fun update(log: WorkoutLogEntity)

    @Query("DELETE FROM workout_logs")
    suspend fun deleteAll()

    @Query("DELETE FROM workout_logs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM workout_logs WHERE dateKey = :dateKey ORDER BY timestamp DESC")
    fun observeForDate(dateKey: String): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_logs WHERE dateKey = :dateKey ORDER BY timestamp DESC")
    suspend fun getForDate(dateKey: String): List<WorkoutLogEntity>

    @Query("SELECT * FROM workout_logs WHERE dateKey >= :firstDateKey ORDER BY timestamp DESC")
    fun observeSince(firstDateKey: String): Flow<List<WorkoutLogEntity>>

    @Query(
        "SELECT * FROM workout_logs " +
            "WHERE dateKey >= :firstDateKey AND dateKey <= :lastDateKey " +
            "ORDER BY timestamp DESC"
    )
    suspend fun getBetweenDates(
        firstDateKey: String,
        lastDateKey: String
    ): List<WorkoutLogEntity>

    @Query(
        "SELECT * FROM workout_logs " +
            "WHERE exerciseId = :exerciseId OR " +
            "(exerciseId IS NULL AND exerciseName = :exerciseName) " +
            "ORDER BY timestamp DESC LIMIT 1"
    )
    suspend fun getLastForExercise(
        exerciseId: String,
        exerciseName: String
    ): WorkoutLogEntity?

    @Query(
        "SELECT dateKey, colorKey, SUM(sets) AS totalSets FROM workout_logs " +
            "WHERE dateKey >= :firstDateKey AND dateKey <= :lastDateKey " +
            "GROUP BY dateKey, colorKey ORDER BY dateKey"
    )
    suspend fun getColorSetsBetweenDates(
        firstDateKey: String,
        lastDateKey: String
    ): List<ColorSetsForDate>

    @Query("SELECT * FROM workout_logs ORDER BY timestamp DESC")
    suspend fun getAll(): List<WorkoutLogEntity>
}
