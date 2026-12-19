package com.migimnasio.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * DAO (Data Access Object) de los grupos musculares.
 *
 * Room: solo declaras la interfaz; Room genera el código al compilar.
 * `@Query` ejecuta SQL, y `@Insert`, `@Update` y `@Delete` crean el SQL por ti.
 * Kotlin: `suspend` marca funciones que pueden pausarse sin bloquear el hilo; se llaman
 * desde una corrutina. `Flow` es un flujo que emite la lista otra vez cada vez que cambia.
 */
@Dao
interface MuscleGroupDao {
    // Todos los grupos en orden de inserción (rowid). Se actualiza solo.
    @Query("SELECT * FROM muscle_groups ORDER BY rowid")
    fun observeAll(): Flow<List<MuscleGroupEntity>>

    // La misma consulta, pero devuelve el resultado una sola vez.
    @Query("SELECT * FROM muscle_groups ORDER BY rowid")
    suspend fun getAll(): List<MuscleGroupEntity>

    // Un grupo por su id, o null.
    @Query("SELECT * FROM muscle_groups WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MuscleGroupEntity?

    // ABORT: si ya existe una fila con ese id, la operación falla.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(group: MuscleGroupEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(groups: List<MuscleGroupEntity>)

    // insertAll guarda una lista; deleteAll vacía la tabla (se usan al restaurar una copia).
    // update y delete localizan la fila por su clave primaria.
    @Query("DELETE FROM muscle_groups")
    suspend fun deleteAll()

    @Update
    suspend fun update(group: MuscleGroupEntity)

    @Delete
    suspend fun delete(group: MuscleGroupEntity)
}
