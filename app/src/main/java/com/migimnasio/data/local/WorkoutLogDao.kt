package com.migimnasio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** No es una tabla: recoge el resultado de la consulta agrupada del calendario. */
data class ColorSetsForDate(
    val dateKey: String,
    val colorKey: String,
    val totalSets: Int
)

/** Operaciones sobre el historial. Las funciones con `Flow` avisan solas de los cambios. */
@Dao
interface WorkoutLogDao {
    // Guardar, modificar y borrar registros.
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

    // Registros de un día, del más nuevo al más antiguo (DESC): como Flow o una sola vez.
    @Query("SELECT * FROM workout_logs WHERE dateKey = :dateKey ORDER BY timestamp DESC")
    fun observeForDate(dateKey: String): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_logs WHERE dateKey = :dateKey ORDER BY timestamp DESC")
    suspend fun getForDate(dateKey: String): List<WorkoutLogEntity>

    // Desde una fecha en adelante; alimenta el historial reciente.
    @Query("SELECT * FROM workout_logs WHERE dateKey >= :firstDateKey ORDER BY timestamp DESC")
    fun observeSince(firstDateKey: String): Flow<List<WorkoutLogEntity>>

    // Registros entre dos fechas, ambas incluidas.
    @Query(
        "SELECT * FROM workout_logs " +
            "WHERE dateKey >= :firstDateKey AND dateKey <= :lastDateKey " +
            "ORDER BY timestamp DESC"
    )
    suspend fun getBetweenDates(
        firstDateKey: String,
        lastDateKey: String
    ): List<WorkoutLogEntity>

    // Último registro de un ejercicio. También busca por nombre entre los registros
    // cuyo exerciseId quedó a null.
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

    // SQL: GROUP BY junta las filas con el mismo día y color, y SUM suma sus series.
    // `AS totalSets` hace que la columna se llame igual que la propiedad de ColorSetsForDate.
    @Query(
        "SELECT dateKey, colorKey, SUM(sets) AS totalSets FROM workout_logs " +
            "WHERE dateKey >= :firstDateKey AND dateKey <= :lastDateKey " +
            "GROUP BY dateKey, colorKey ORDER BY dateKey"
    )
    suspend fun getColorSetsBetweenDates(
        firstDateKey: String,
        lastDateKey: String
    ): List<ColorSetsForDate>

    // Historial completo; se usa en la copia de seguridad.
    @Query("SELECT * FROM workout_logs ORDER BY timestamp DESC")
    suspend fun getAll(): List<WorkoutLogEntity>
}
