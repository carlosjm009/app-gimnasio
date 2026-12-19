package com.migimnasio.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Un registro de entrenamiento: qué se hizo, cuántas series y repeticiones y cuándo.
 *
 * Se copian `exerciseName`, `typeName` y `colorKey` en cada registro (duplicado intencionado):
 * así el historial se sigue viendo aunque después se borre el ejercicio.
 * Room: `SET_NULL` deja `exerciseId` a null al borrar el ejercicio, sin borrar el registro.
 */
@Serializable
@Entity(
    tableName = "workout_logs",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("dateKey"),
        Index(value = ["exerciseId", "timestamp"])
    ]
)
data class WorkoutLogEntity(
    @PrimaryKey val id: String,
    val exerciseId: String?,
    val exerciseName: String,
    val typeName: String,
    val colorKey: String,
    val sets: Int,
    val reps: Int,
    // Double? porque el peso es opcional (por ejemplo, en dominadas).
    val weightKg: Double?,
    val timestamp: Long,
    // Día en formato "AAAA-MM-DD". Como texto, el orden alfabético coincide con el cronológico.
    val dateKey: String
)
