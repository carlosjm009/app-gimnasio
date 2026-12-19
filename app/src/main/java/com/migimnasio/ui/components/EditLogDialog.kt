package com.migimnasio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.migimnasio.data.local.WorkoutLogEntity
import com.migimnasio.ui.theme.ChalkDim
import com.migimnasio.ui.theme.Red

/**
 * Diálogo para corregir series, repeticiones y peso de un registro ya guardado.
 * El ejercicio, el grupo y la fecha no se modifican.
 */
@Composable
fun EditLogDialog(
    log: WorkoutLogEntity,
    onDismiss: () -> Unit,
    onSave: (sets: Int, reps: Int, weightKg: Double?) -> Unit
) {
    // Compose: `log.id` es la clave; con otro registro, el estado empieza de nuevo.
    // El diálogo no guarda nada: avisa con `onSave` (se llama "elevar el estado").
    var sets by rememberSaveable(log.id) { mutableStateOf(log.sets.toString()) }
    var reps by rememberSaveable(log.id) { mutableStateOf(log.reps.toString()) }
    var weight by rememberSaveable(log.id) {
        mutableStateOf(log.weightKg?.let { weightFieldText(it) }.orEmpty())
    }
    var errorMessage by rememberSaveable(log.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar registro") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${log.exerciseName} · ${log.typeName}", color = ChalkDim, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sets,
                        onValueChange = { sets = it.filter(Char::isDigit).take(2) },
                        label = { Text("Series", fontSize = 10.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { reps = it.filter(Char::isDigit).take(3) },
                        label = { Text("Repeticiones", fontSize = 10.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weight,
                        onValueChange = {
                            weight = it.filter { char -> char.isDigit() || char == '.' || char == ',' }
                                .take(7)
                        },
                        label = { Text("Peso kg", fontSize = 10.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                errorMessage?.let { Text(it, color = Red, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when (val result = parseLogInput(sets, reps, weight)) {
                    is LogInputResult.Valid -> onSave(result.sets, result.reps, result.weightKg)
                    is LogInputResult.Invalid -> errorMessage = result.message
                }
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/** Texto exacto del peso para el campo (coma decimal), sin redondear ni perder decimales. */
private fun weightFieldText(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString().replace('.', ',')
