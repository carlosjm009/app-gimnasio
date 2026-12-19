package com.migimnasio.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "exercises",
    foreignKeys = [
        ForeignKey(
            entity = MuscleGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["typeId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("typeId")]
)
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val typeId: String,
    val machineNotes: String? = null,
    val photoFileName: String? = null,
    val isCustom: Boolean,
    val createdAt: Long
)
