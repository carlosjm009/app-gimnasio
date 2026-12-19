package com.migimnasio.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Un ejercicio del catálogo.
 *
 * Room: la `ForeignKey` (clave foránea) obliga a que `typeId` apunte a un grupo muscular
 * que exista. `RESTRICT` impide borrar un grupo que todavía tenga ejercicios.
 * El `Index` sobre `typeId` acelera las búsquedas por grupo.
 */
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
    // Kotlin: la `?` indica que el valor puede ser null. `= null` es el valor por defecto.
    val machineNotes: String? = null,
    // Solo se guarda el nombre del archivo; la imagen está en el almacenamiento privado de la app.
    val photoFileName: String? = null,
    val isCustom: Boolean,
    // Momento de creación en milisegundos desde 1970.
    val createdAt: Long
)
