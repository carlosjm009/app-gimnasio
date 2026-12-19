package com.migimnasio.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Operaciones sobre la tabla `exercises` (ver las explicaciones de Room en MuscleGroupDao). */
@Dao
interface ExerciseDao {
    // Ordena por fecha de creación y, si empatan, por nombre. observeAll avisa de los cambios
    // y getAll lee una sola vez.
    @Query("SELECT * FROM exercises ORDER BY createdAt, name")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY createdAt, name")
    suspend fun getAll(): List<ExerciseEntity>

    // `:id` se sustituye por el parámetro de la función. Devuelve null si no hay coincidencia.
    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExerciseEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(exercise: ExerciseEntity)

    // REPLACE: si el id ya existe, sustituye la fila.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    // deleteAll vacía la tabla; update y delete localizan la fila por su clave primaria.
    @Query("DELETE FROM exercises")
    suspend fun deleteAll()

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Delete
    suspend fun delete(exercise: ExerciseEntity)
}
