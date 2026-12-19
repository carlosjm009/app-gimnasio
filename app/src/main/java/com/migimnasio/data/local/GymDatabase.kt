package com.migimnasio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * La base de datos de la app.
 *
 * Room: `@Database` lista las tablas y la versión. Si cambias una tabla hay que subir
 * `version` y escribir una migración para no perder datos.
 * Kotlin: la clase es `abstract` porque Room genera la implementación.
 */
@Database(
    entities = [MuscleGroupEntity::class, ExerciseEntity::class, WorkoutLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GymDatabase : RoomDatabase() {
    abstract fun muscleGroupDao(): MuscleGroupDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutLogDao(): WorkoutLogDao

    // Kotlin: `companion object` guarda lo que pertenece a la clase y no a cada objeto
    // (parecido a `static` en Java).
    companion object {
        // @Volatile: todos los hilos ven al momento el último valor de `instance`.
        @Volatile
        private var instance: GymDatabase? = null

        // Patrón singleton: una sola base de datos para toda la app.
        // `?:` (operador Elvis) usa la derecha solo si la izquierda es null.
        // `synchronized` evita que dos hilos la creen a la vez.
        fun getInstance(context: Context): GymDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymDatabase::class.java,
                    "mi_gimnasio.db"
                )
                    .addCallback(seedDefaults)
                    .build()
                    .also { instance = it }
            }

        // Datos iniciales: onCreate se ejecuta solo la primera vez que se crea la base de datos.
        // `object : Callback()` crea un objeto anónimo. Los `?` del SQL se rellenan con arrayOf.
        // `a to b` crea una pareja (Pair); `(id, details) ->` la descompone.
        private val seedDefaults = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                val groups = listOf(
                    "t_pecho" to ("Pecho" to "blue"),
                    "t_espalda" to ("Espalda" to "green"),
                    "t_piernas" to ("Piernas" to "yellow"),
                    "t_hombros" to ("Hombros" to "purple"),
                    "t_brazos" to ("Brazos" to "teal"),
                    "t_core" to ("Core" to "red"),
                    "t_cardio" to ("Cardio" to "blue")
                )
                groups.forEach { (id, details) ->
                    db.execSQL(
                        "INSERT INTO muscle_groups (id, name, colorKey) VALUES (?, ?, ?)",
                        arrayOf(id, details.first, details.second)
                    )
                }

                val exercises = listOf(
                    "e_press_banca" to ("Press banca" to "t_pecho"),
                    "e_sentadilla" to ("Sentadilla" to "t_piernas"),
                    "e_peso_muerto" to ("Peso muerto" to "t_piernas"),
                    "e_dominadas" to ("Dominadas" to "t_espalda"),
                    "e_remo_barra" to ("Remo con barra" to "t_espalda"),
                    "e_press_militar" to ("Press militar" to "t_hombros"),
                    "e_curl_biceps" to ("Curl de bíceps" to "t_brazos"),
                    "e_fondos" to ("Fondos en paralelas" to "t_brazos"),
                    "e_plancha" to ("Plancha" to "t_core"),
                    "e_cinta" to ("Cinta de correr" to "t_cardio")
                )
                val createdAt = System.currentTimeMillis()
                exercises.forEach { (id, details) ->
                    db.execSQL(
                        "INSERT INTO exercises " +
                            "(id, name, typeId, machineNotes, photoFileName, isCustom, createdAt) " +
                            "VALUES (?, ?, ?, NULL, NULL, 0, ?)",
                        arrayOf(id, details.first, details.second, createdAt)
                    )
                }
            }
        }
    }
}
