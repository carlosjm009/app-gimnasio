package com.migimnasio.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MuscleGroupDao {
    @Query("SELECT * FROM muscle_groups ORDER BY rowid")
    fun observeAll(): Flow<List<MuscleGroupEntity>>

    @Query("SELECT * FROM muscle_groups ORDER BY rowid")
    suspend fun getAll(): List<MuscleGroupEntity>

    @Query("SELECT * FROM muscle_groups WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MuscleGroupEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(group: MuscleGroupEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(groups: List<MuscleGroupEntity>)

    @Query("DELETE FROM muscle_groups")
    suspend fun deleteAll()

    @Update
    suspend fun update(group: MuscleGroupEntity)

    @Delete
    suspend fun delete(group: MuscleGroupEntity)
}
