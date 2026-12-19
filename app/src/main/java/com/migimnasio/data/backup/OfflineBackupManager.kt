package com.migimnasio.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.migimnasio.data.local.ExerciseEntity
import com.migimnasio.data.local.GymDatabase
import com.migimnasio.data.local.MuscleGroupEntity
import com.migimnasio.data.local.WorkoutLogEntity
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Contenido de backup.json. `private`: solo se ve dentro de este archivo. */
@Serializable
private data class BackupPayload(
    val schemaVersion: Int,
    val muscleGroups: List<MuscleGroupEntity>,
    val exercises: List<ExerciseEntity>,
    val workoutLogs: List<WorkoutLogEntity>
)

data class LocalStorageUsage(val databaseBytes: Long, val photoBytes: Long) {
    // Kotlin: propiedad calculada; `get()` se ejecuta cada vez que se lee.
    val totalBytes: Long get() = databaseBytes + photoBytes
}

/** Exporta e importa todos los datos y fotos en un ZIP, sin conexión. */
class OfflineBackupManager(
    private val context: Context,
    private val database: GymDatabase
) {
    private val json = Json { prettyPrint = true }
    private val photoDirectory = File(context.filesDir, PHOTO_DIRECTORY)

    // Crea el ZIP: primero backup.json y después las fotos.
    // Un `Uri` es la dirección del archivo que eligió el usuario; se abre con contentResolver.
    // Kotlin: `use` cierra el recurso al terminar, incluso si hay un error.
    suspend fun exportTo(destination: Uri) {
        val payload = BackupPayload(
            schemaVersion = SCHEMA_VERSION,
            muscleGroups = database.muscleGroupDao().getAll(),
            exercises = database.exerciseDao().getAll(),
            workoutLogs = database.workoutLogDao().getAll()
        )
        val output = context.contentResolver.openOutputStream(destination)
            ?: throw IOException("No se pudo abrir el archivo de destino.")
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry(BACKUP_JSON_ENTRY))
            zip.write(json.encodeToString(payload).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            photoDirectory.listFiles()
                ?.filter { it.isFile && it.extension.equals("jpg", ignoreCase = true) }
                ?.forEach { photo ->
                    zip.putNextEntry(ZipEntry("$PHOTO_ENTRY_PREFIX${photo.name}"))
                    photo.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
        }
    }

    // Importación segura: 1) extrae a una carpeta temporal, 2) valida, 3) sustituye los datos.
    // El bloque `finally` limpia la carpeta temporal tanto si va bien como si falla.
    suspend fun importFrom(source: Uri) {
        val staging = File(context.filesDir, ".machine_photos_import_${UUID.randomUUID()}")
        if (!staging.mkdirs()) throw IOException("No se pudo preparar la restauración.")
        try {
            val payload = readArchive(source, staging)
            validatePayload(payload, staging)
            restoreFilesAndDatabase(payload, staging)
        } finally {
            if (staging.exists() && !staging.deleteRecursively()) {
                throw IOException("No se pudieron limpiar los archivos temporales de la copia.")
            }
        }
    }

    // Suma el tamaño de la base de datos (con sus archivos auxiliares -wal y -shm) y las fotos.
    fun getStorageUsage(): LocalStorageUsage {
        val databaseBytes = sequenceOf(
            context.getDatabasePath(DATABASE_NAME),
            File("${context.getDatabasePath(DATABASE_NAME)}-wal"),
            File("${context.getDatabasePath(DATABASE_NAME)}-shm")
        ).filter(File::isFile).sumOf(File::length)
        val photoBytes = photoDirectory.walkTopDown()
            .filter(File::isFile)
            .sumOf(File::length)
        return LocalStorageUsage(databaseBytes, photoBytes)
    }

    // Lee el ZIP entrada por entrada. Rechaza entradas repetidas, desconocidas o demasiado
    // grandes (protege contra archivos maliciosos como las "bombas ZIP").
    // Kotlin: `when` sin argumento funciona como una cadena de if / else if.
    private fun readArchive(source: Uri, staging: File): BackupPayload {
        val input = context.contentResolver.openInputStream(source)
            ?: throw IOException("No se pudo abrir el archivo de copia.")
        var jsonBytes: ByteArray? = null
        var expandedBytes = 0L
        val seenEntries = mutableSetOf<String>()
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.isDirectory || !seenEntries.add(entry.name)) {
                    throw IOException("La copia contiene entradas no válidas o repetidas.")
                }
                when {
                    entry.name == BACKUP_JSON_ENTRY -> {
                        jsonBytes = zip.readBoundedBytes(MAX_JSON_BYTES) { count ->
                            expandedBytes += count
                            if (expandedBytes > MAX_UNPACKED_BYTES) {
                                throw IOException("La copia supera el tamaño permitido.")
                            }
                        }
                    }

                    entry.name.startsWith(PHOTO_ENTRY_PREFIX) -> {
                        val fileName = entry.name.removePrefix(PHOTO_ENTRY_PREFIX)
                        if (!isSafePhotoName(fileName)) {
                            throw IOException("La copia contiene un nombre de foto no válido.")
                        }
                        val outputFile = File(staging, fileName)
                        outputFile.outputStream().use { output ->
                            zip.copyBoundedTo(output, MAX_UNPACKED_BYTES - expandedBytes) { count ->
                                expandedBytes += count
                                if (expandedBytes > MAX_UNPACKED_BYTES) {
                                    throw IOException("La copia supera el tamaño permitido.")
                                }
                            }
                        }
                    }

                    else -> throw IOException("La copia contiene una entrada desconocida.")
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val bytes = jsonBytes ?: throw IOException("La copia no contiene backup.json.")
        return try {
            json.decodeFromString<BackupPayload>(bytes.toString(Charsets.UTF_8))
        } catch (error: SerializationException) {
            throw IOException("El archivo backup.json no es válido.", error)
        }
    }

    // Comprueba la copia ANTES de tocar los datos actuales: versión, ids, referencias y fotos.
    private fun validatePayload(payload: BackupPayload, staging: File) {
        if (payload.schemaVersion != SCHEMA_VERSION) {
            throw IOException("La versión de la copia no es compatible.")
        }
        if (payload.muscleGroups.map(MuscleGroupEntity::id).distinct().size != payload.muscleGroups.size ||
            payload.exercises.map(ExerciseEntity::id).distinct().size != payload.exercises.size ||
            payload.workoutLogs.map(WorkoutLogEntity::id).distinct().size != payload.workoutLogs.size
        ) {
            throw IOException("La copia contiene identificadores duplicados.")
        }
        val groupIds = payload.muscleGroups.mapTo(mutableSetOf(), MuscleGroupEntity::id)
        val exerciseIds = payload.exercises.mapTo(mutableSetOf(), ExerciseEntity::id)
        payload.exercises.forEach { exercise ->
            if (exercise.typeId !in groupIds || exercise.name.isBlank()) {
                throw IOException("La copia contiene ejercicios con datos no válidos.")
            }
            val photoName = exercise.photoFileName
            if (photoName != null && (!isSafePhotoName(photoName) || !File(staging, photoName).isFile)) {
                throw IOException("Falta una foto referenciada por un ejercicio.")
            }
        }
        payload.workoutLogs.forEach { log ->
            if (log.exerciseId != null && log.exerciseId !in exerciseIds) {
                throw IOException("La copia contiene registros con referencias no válidas.")
            }
            if (log.sets < 1 || log.reps < 1 || log.dateKey.length != 10) {
                throw IOException("La copia contiene registros de entrenamiento no válidos.")
            }
        }
    }

    // Aparta las fotos actuales, coloca las nuevas y reemplaza la base de datos.
    // Room: `withTransaction` hace que todos los cambios se apliquen juntos o ninguno.
    // Se borra primero lo que depende de otros (registros, ejercicios, grupos) y se inserta
    // en orden inverso para respetar las claves foráneas.
    private suspend fun restoreFilesAndDatabase(payload: BackupPayload, staging: File) {
        val previous = File(context.filesDir, ".machine_photos_previous_${UUID.randomUUID()}")
        val hadPreviousPhotos = photoDirectory.exists()
        if (hadPreviousPhotos && !photoDirectory.renameTo(previous)) {
            throw IOException("No se pudieron apartar las fotos actuales.")
        }
        if (!staging.renameTo(photoDirectory)) {
            if (hadPreviousPhotos && !previous.renameTo(photoDirectory)) {
                throw IOException("No se pudieron recuperar las fotos actuales.")
            }
            throw IOException("No se pudieron instalar las fotos de la copia.")
        }

        try {
            database.withTransaction {
                database.workoutLogDao().deleteAll()
                database.exerciseDao().deleteAll()
                database.muscleGroupDao().deleteAll()
                database.muscleGroupDao().insertAll(payload.muscleGroups)
                database.exerciseDao().insertAll(payload.exercises)
                database.workoutLogDao().insertAll(payload.workoutLogs)
            }
        } catch (error: android.database.sqlite.SQLiteException) {
            restorePreviousPhotos(previous, hadPreviousPhotos)
            throw IOException("No se pudo restaurar la base de datos de la copia.", error)
        } catch (error: kotlinx.coroutines.CancellationException) {
            restorePreviousPhotos(previous, hadPreviousPhotos)
            throw error
        }
        if (previous.exists() && !previous.deleteRecursively()) {
            throw IOException("La restauración se completó, pero no se pudo limpiar la copia anterior.")
        }
    }

    // Deshace el cambio de fotos si falla la restauración de la base de datos.
    private fun restorePreviousPhotos(previous: File, hadPreviousPhotos: Boolean) {
        if (photoDirectory.exists() && !photoDirectory.deleteRecursively()) {
            throw IOException("No se pudieron revertir las fotos de la restauración.")
        }
        if (hadPreviousPhotos && !previous.renameTo(photoDirectory)) {
            throw IOException("No se pudieron recuperar las fotos anteriores.")
        }
    }

    // Solo admite nombres tipo UUID.jpg; evita rutas como "../" que escribirían fuera de la carpeta.
    private fun isSafePhotoName(name: String): Boolean =
        name.matches(Regex("[0-9a-fA-F-]{36}\\.jpg"))

    // Kotlin: función de extensión, añade un método a una clase existente.
    // `onRead` es una función recibida como parámetro. Lee a trozos y corta si se pasa del límite.
    private inline fun java.util.zip.InflaterInputStream.readBoundedBytes(
        maxBytes: Long,
        onRead: (Long) -> Unit
    ): ByteArray {
        val result = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) throw IOException("backup.json supera el tamaño permitido.")
            onRead(count.toLong())
            result.write(buffer, 0, count)
        }
        return result.toByteArray()
    }

    // Como readBoundedBytes, pero escribe en un archivo en lugar de en memoria.
    private inline fun java.util.zip.InflaterInputStream.copyBoundedTo(
        output: java.io.OutputStream,
        maxBytes: Long,
        onRead: (Long) -> Unit
    ) {
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) throw IOException("Una foto supera el tamaño permitido.")
            onRead(count.toLong())
            output.write(buffer, 0, count)
        }
    }

    // Constantes: `L` indica Long; 20 MB para el JSON y 300 MB para todo lo descomprimido.
    private companion object {
        const val SCHEMA_VERSION = 1
        const val DATABASE_NAME = "mi_gimnasio.db"
        const val BACKUP_JSON_ENTRY = "backup.json"
        const val PHOTO_ENTRY_PREFIX = "machine_photos/"
        const val PHOTO_DIRECTORY = "machine_photos"
        const val MAX_JSON_BYTES = 20L * 1024L * 1024L
        const val MAX_UNPACKED_BYTES = 300L * 1024L * 1024L
        const val BUFFER_SIZE = 8 * 1024
    }
}
