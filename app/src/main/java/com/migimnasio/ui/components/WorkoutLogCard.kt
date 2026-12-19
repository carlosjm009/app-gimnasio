package com.migimnasio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.migimnasio.data.local.WorkoutLogEntity
import com.migimnasio.ui.theme.Chalk
import com.migimnasio.ui.theme.ChalkDim
import com.migimnasio.ui.theme.Mat2
import java.io.File
import java.util.Locale

/** 60.0 -> "60"; 62.5 -> "62,5" (formato español). */
private fun formatKg(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString()
    else "%.1f".format(Locale.forLanguageTag("es-ES"), value)

// Tarjeta de un registro, reutilizada en Ejercicios y Calendario. Dibuja un círculo por serie
// con las repeticiones dentro.
// Kotlin: `onEdit` es una función opcional; si es null no aparece el botón.
@Composable
fun WorkoutLogCard(
    log: WorkoutLogEntity,
    photo: File?,
    color: Color,
    onPhotoClick: () -> Unit,
    onDelete: () -> Unit,
    onEdit: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Mat2),
        shape = RoundedCornerShape(13.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Text(
                        log.exerciseName,
                        color = Chalk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 7.dp)
                    )
                    if (photo != null) {
                        Spacer(Modifier.width(8.dp))
                        AsyncImage(
                            model = photo,
                            contentDescription = "Foto de ${log.exerciseName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .clickable(onClick = onPhotoClick)
                        )
                    }
                }
                Text(
                    log.typeName,
                    color = ChalkDim,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 16.dp, top = 2.dp)
                )
                Row(
                    modifier = Modifier.padding(start = 16.dp, top = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    repeat(log.sets.coerceIn(0, 20)) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                log.reps.toString(),
                                color = Color(0xFF0B0C0E),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                if (log.weightKg != null) {
                    Text(
                        "${formatKg(log.weightKg)} kg por serie",
                        color = ChalkDim,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 16.dp, top = 5.dp)
                    )
                }
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar registro", tint = ChalkDim)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Close, contentDescription = "Eliminar registro", tint = ChalkDim)
            }
        }
    }
}
