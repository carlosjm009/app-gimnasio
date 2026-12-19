package com.migimnasio.data.repository

import com.migimnasio.data.local.ExerciseDao
import com.migimnasio.data.local.ExerciseEntity
import com.migimnasio.data.local.MuscleGroupDao
import com.migimnasio.data.local.MuscleGroupEntity
import com.migimnasio.data.local.WorkoutLogDao
import com.migimnasio.data.local.WorkoutLogEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

class GymRepository(
    private val muscleGroupDao: MuscleGroupDao,
    private val exerciseDao: ExerciseDao,
    private val workoutLogDao: WorkoutLogDao
) {
    fun observeMuscleGroups(): Flow<List<MuscleGroupEntity>> = muscleGroupDao.observeAll()

    fun observeExercises(): Flow<List<ExerciseEntity>> = exerciseDao.observeAll()

    suspend fun getExercises(): List<ExerciseEntity> = exerciseDao.getAll()

    suspend fun getMuscleGroups(): List<MuscleGroupEntity> = muscleGroupDao.getAll()

    suspend fun addMuscleGroup(name: String): MuscleGroupEntity {
        val group = MuscleGroupEntity(
            id = "t_${UUID.randomUUID()}",
            name = name.trim(),
            colorKey = nextColor(muscleGroupDao.getAll().map(MuscleGroupEntity::colorKey))
        )
        muscleGroupDao.insert(group)
        return group
    }

    suspend fun addExercise(
        name: String,
        typeId: String,
        machineNotes: String? = null,
        photoFileName: String? = null
    ): ExerciseEntity {
        val exercise = ExerciseEntity(
            id = "e_${UUID.randomUUID()}",
            name = name.trim(),
            typeId = typeId,
            machineNotes = machineNotes?.trim()?.takeIf(String::isNotEmpty),
            photoFileName = photoFileName,
            isCustom = true,
            createdAt = System.currentTimeMillis()
        )
        exerciseDao.insert(exercise)
        return exercise
    }

    suspend fun updateExercise(exercise: ExerciseEntity) = exerciseDao.update(exercise)

    suspend fun deleteExercise(exercise: ExerciseEntity) = exerciseDao.delete(exercise)

    suspend fun addWorkoutLog(
        exercise: ExerciseEntity,
        group: MuscleGroupEntity,
        sets: Int,
        reps: Int,
        weightKg: Double?,
        timestamp: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): WorkoutLogEntity {
        val log = WorkoutLogEntity(
            id = UUID.randomUUID().toString(),
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            typeName = group.name,
            colorKey = group.colorKey,
            sets = sets,
            reps = reps,
            weightKg = weightKg,
            timestamp = timestamp,
            dateKey = dateKey(timestamp, zoneId)
        )
        workoutLogDao.insert(log)
        return log
    }

    fun observeRecentLogs(fromDate: LocalDate): Flow<List<WorkoutLogEntity>> =
        workoutLogDao.observeSince(fromDate.format(DateKeyFormatter))

    fun observeLogsForDate(date: LocalDate): Flow<List<WorkoutLogEntity>> =
        workoutLogDao.observeForDate(date.format(DateKeyFormatter))

    suspend fun getLogsForDate(date: LocalDate): List<WorkoutLogEntity> =
        workoutLogDao.getForDate(date.format(DateKeyFormatter))

    suspend fun getLastLogForExercise(
        exerciseId: String,
        exerciseName: String
    ): WorkoutLogEntity? = workoutLogDao.getLastForExercise(exerciseId, exerciseName)

    suspend fun getMonthlySummary(month: YearMonth): WorkoutCalendarSummary {
        val firstDate = month.atDay(1).format(DateKeyFormatter)
        val lastDate = month.atEndOfMonth().format(DateKeyFormatter)
        return buildMonthlySummary(
            month,
            workoutLogDao.getColorSetsBetweenDates(firstDate, lastDate)
        )
    }

    /** Actualiza series, repeticiones y peso; conserva ejercicio, grupo, `timestamp` y `dateKey`. */
    suspend fun updateWorkoutLog(
        log: WorkoutLogEntity,
        sets: Int,
        reps: Int,
        weightKg: Double?
    ) = workoutLogDao.update(log.copy(sets = sets, reps = reps, weightKg = weightKg))

    suspend fun deleteWorkoutLog(id: String) = workoutLogDao.deleteById(id)

    suspend fun getAllWorkoutLogs(): List<WorkoutLogEntity> = workoutLogDao.getAll()

    companion object {
        private val DateKeyFormatter = DateTimeFormatter.ISO_LOCAL_DATE
        private val ColorCycle = listOf("blue", "green", "yellow", "red", "purple", "teal")

        fun dateKey(
            timestamp: Long,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): String = LocalDate.ofInstant(java.time.Instant.ofEpochMilli(timestamp), zoneId)
            .format(DateKeyFormatter)

        fun nextColor(existingColors: Iterable<String>): String {
            val counts = ColorCycle.associateWith { 0 }.toMutableMap()
            existingColors.forEach { color ->
                if (color in counts) counts[color] = counts.getValue(color) + 1
            }
            return ColorCycle.minBy { counts.getValue(it) }
        }
    }
}
