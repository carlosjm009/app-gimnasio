package com.migimnasio.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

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
    val weightKg: Double?,
    val timestamp: Long,
    val dateKey: String
)
