package com.migimnasio.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Grupo muscular (Pecho, Espalda...).
 *
 * Room: `@Entity` convierte esta clase en una tabla; cada propiedad es una columna
 * y cada objeto es una fila.
 * Kotlin: una `data class` genera sola `equals`, `hashCode`, `toString` y `copy`.
 * `val` significa que la propiedad no se puede reasignar.
 * `@Serializable` permite convertir el objeto a JSON (se usa en la copia de seguridad).
 */
@Serializable
@Entity(tableName = "muscle_groups")
data class MuscleGroupEntity(
    // @PrimaryKey: identificador único de cada fila.
    @PrimaryKey val id: String,
    val name: String,
    // Se guarda un nombre de color ("blue", "red"...) y la interfaz lo traduce a un Color real.
    val colorKey: String
)
