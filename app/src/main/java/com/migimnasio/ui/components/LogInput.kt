package com.migimnasio.ui.components

// Kotlin: una `sealed interface` solo admite los tipos declarados, así un `when` sabe que
// con Valid e Invalid ya están todos los casos.
sealed interface LogInputResult {
    data class Valid(val sets: Int, val reps: Int, val weightKg: Double?) : LogInputResult
    data class Invalid(val message: String) : LogInputResult
}

/**
 * Valida los campos de un registro (series 1–20, repeticiones 1–200, peso opcional 0–500 kg).
 * El peso acepta tanto coma como punto decimal.
 */
fun parseLogInput(sets: String, reps: String, weight: String): LogInputResult {
    val parsedSets = sets.trim().toIntOrNull()
    val parsedReps = reps.trim().toIntOrNull()
    val weightText = weight.trim().replace(',', '.')
    val parsedWeight = if (weightText.isEmpty()) null else weightText.toDoubleOrNull()
    return when {
        parsedSets == null || parsedSets !in 1..20 ->
            LogInputResult.Invalid("Las series deben estar entre 1 y 20.")
        parsedReps == null || parsedReps !in 1..200 ->
            LogInputResult.Invalid("Las repeticiones deben estar entre 1 y 200.")
        weightText.isNotEmpty() && (parsedWeight == null || parsedWeight !in 0.0..500.0) ->
            LogInputResult.Invalid("Introduce un peso válido entre 0 y 500 kg.")
        else -> LogInputResult.Valid(parsedSets, parsedReps, parsedWeight)
    }
}
