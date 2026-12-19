package com.migimnasio.ui.exercises

import android.app.Application
import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.migimnasio.data.local.ExerciseEntity
import com.migimnasio.data.local.GymDatabase
import com.migimnasio.data.local.MuscleGroupEntity
import com.migimnasio.data.local.WorkoutLogEntity
import com.migimnasio.data.repository.GymRepository
import com.migimnasio.data.storage.PhotoStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Datos que muestra la pestaña Ejercicios. */
data class ExerciseCatalogState(
    val groups: List<MuscleGroupEntity> = emptyList(),
    val exercises: List<ExerciseEntity> = emptyList(),
    val recentLogs: List<WorkoutLogEntity> = emptyList()
)

/** ViewModel de la pestaña Ejercicios (ver qué es un ViewModel en ClockViewModel). */
class ExercisesViewModel(application: Application) : AndroidViewModel(application) {
    private val database = GymDatabase.getInstance(application)
    private val repository = GymRepository(
        database.muscleGroupDao(),
        database.exerciseDao(),
        database.workoutLogDao()
    )
    private val photoStorage = PhotoStorageManager(application)

    private val _state = MutableStateFlow(ExerciseCatalogState())
    val state: StateFlow<ExerciseCatalogState> = _state.asStateFlow()

    // `combine` junta tres Flow: cuando cambia cualquiera, genera un estado nuevo.
    // Como vienen de Room, la pantalla se actualiza sola al guardar o borrar.
    // minusDays(6) = hoy y los seis días anteriores.
    init {
        viewModelScope.launch {
            combine(
                repository.observeMuscleGroups(),
                repository.observeExercises(),
                repository.observeRecentLogs(LocalDate.now().minusDays(6))
            ) { groups, exercises, recentLogs ->
                ExerciseCatalogState(groups, exercises, recentLogs)
            }.collect { _state.value = it }
        }
    }

    // Funciones de fotos: la pantalla las pide al ViewModel y este delega en PhotoStorageManager.
    fun createCaptureUri(): Uri = photoStorage.createCaptureUri()

    fun discardCapture(uri: Uri) = photoStorage.discardCapture(uri)

    fun photoFile(fileName: String?) = photoStorage.getPhotoFile(fileName)

    // Última marca del ejercicio elegido, o null.
    suspend fun getLastLogForExercise(exercise: ExerciseEntity): WorkoutLogEntity? =
        repository.getLastLogForExercise(exercise.id, exercise.name)

    // Busca el grupo del ejercicio y guarda el registro. updateWorkoutLog y deleteWorkoutLog
    // delegan en el repositorio.
    suspend fun addWorkoutLog(
        exercise: ExerciseEntity,
        sets: Int,
        reps: Int,
        weightKg: Double?
    ) {
        val group = repository.getMuscleGroups().firstOrNull { it.id == exercise.typeId }
            ?: throw IllegalStateException("El grupo muscular ya no está disponible.")
        repository.addWorkoutLog(exercise, group, sets, reps, weightKg)
    }

    suspend fun updateWorkoutLog(
        log: WorkoutLogEntity,
        sets: Int,
        reps: Int,
        weightKg: Double?
    ) = repository.updateWorkoutLog(log, sets, reps, weightKg)

    suspend fun deleteWorkoutLog(id: String) = repository.deleteWorkoutLog(id)

    // Orden pensado para no perder fotos: guarda la nueva, escribe en la base de datos y solo
    // después borra la antigua. Si la base de datos falla, borra la foto nueva.
    // `withContext(Dispatchers.IO)` mueve el trabajo con archivos a un hilo de segundo plano.
    suspend fun saveExercise(
        existing: ExerciseEntity?,
        name: String,
        typeId: String?,
        newTypeName: String,
        notes: String,
        selectedPhoto: Uri?,
        removePhoto: Boolean
    ) {
        if (typeId == null) throw IllegalArgumentException("Selecciona un grupo muscular.")
        // Primero la foto: si falla, todavía no se ha creado ningún grupo ni ejercicio.
        val newPhotoFileName = selectedPhoto?.let {
            withContext(Dispatchers.IO) { photoStorage.savePhoto(it) }
        } ?: existing?.photoFileName?.takeUnless { removePhoto }
        suspend fun discardNewPhoto() {
            if (selectedPhoto != null && newPhotoFileName != null) {
                withContext(Dispatchers.IO) { photoStorage.deletePhoto(newPhotoFileName) }
            }
        }
        try {
            val resolvedTypeId = if (typeId == NEW_TYPE_ID) {
                repository.addMuscleGroup(newTypeName).id
            } else {
                typeId
            }
            if (existing == null) {
                repository.addExercise(
                    name = name,
                    typeId = resolvedTypeId,
                    machineNotes = notes,
                    photoFileName = newPhotoFileName
                )
            } else {
                repository.updateExercise(
                    existing.copy(
                        name = name.trim(),
                        typeId = resolvedTypeId,
                        machineNotes = notes.trim().takeIf(String::isNotEmpty),
                        photoFileName = newPhotoFileName
                    )
                )
            }
        } catch (error: SQLiteException) {
            discardNewPhoto()
            throw error
        } catch (error: IllegalArgumentException) {
            discardNewPhoto()
            throw error
        }
        // Guardado con éxito: ahora sí se puede borrar la captura temporal de la cámara.
        selectedPhoto?.let { photoStorage.discardCapture(it) }
        if ((selectedPhoto != null || removePhoto) && existing?.photoFileName != null) {
            withContext(Dispatchers.IO) { photoStorage.deletePhoto(existing.photoFileName) }
        }
    }

    // Primero borra la fila y luego su foto.
    suspend fun deleteExercise(exercise: ExerciseEntity) {
        repository.deleteExercise(exercise)
        exercise.photoFileName?.let { fileName ->
            withContext(Dispatchers.IO) { photoStorage.deletePhoto(fileName) }
        }
    }

    companion object {
        // Valor especial que significa "el usuario quiere crear un grupo nuevo".
        const val NEW_TYPE_ID = "__new_type__"
    }
}
