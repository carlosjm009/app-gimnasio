package com.migimnasio.ui.settings

import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.migimnasio.R
import com.migimnasio.data.backup.LocalStorageUsage
import com.migimnasio.data.backup.OfflineBackupManager
import com.migimnasio.data.local.GymDatabase
import com.migimnasio.ui.theme.Chalk
import com.migimnasio.ui.theme.ChalkDim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import kotlin.math.roundToInt

// Ajustes: muestra el espacio usado y permite exportar o importar la copia de seguridad.
// `isBusy` desactiva los botones mientras se procesa.
@Composable
fun SettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database = remember(context) { GymDatabase.getInstance(context) }
    val backupManager = remember(database) { OfflineBackupManager(context, database) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var storageUsage by remember { mutableStateOf<LocalStorageUsage?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    // Calcula el tamaño en segundo plano (Dispatchers.IO) para no congelar la pantalla.
    suspend fun refreshStorageUsage() {
        storageUsage = withContext(Dispatchers.IO) { backupManager.getStorageUsage() }
    }

    LaunchedEffect(backupManager) {
        refreshStorageUsage()
    }

    // Abre el selector de archivos del sistema para elegir dónde guardar (no pide permisos).
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                try {
                    withContext(Dispatchers.IO) { backupManager.exportTo(uri) }
                    message = "Copia de seguridad exportada correctamente."
                } catch (error: IOException) {
                    message = error.message ?: "No se pudo exportar la copia."
                } catch (error: SQLiteException) {
                    message = error.message ?: "No se pudieron leer los datos locales."
                } finally {
                    isBusy = false
                }
            }
        }
    }
    // Al elegir un archivo no importa todavía: lo guarda y se pide confirmación.
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImport = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustes y copias offline") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    storageUsage?.let {
                        "Almacenamiento local · Base de datos ${formatBytes(it.databaseBytes)} + fotos ${
                            formatBytes(it.photoBytes)
                        } · ${formatBytes(it.totalBytes)}"
                    } ?: "Calculando almacenamiento local…",
                    color = ChalkDim,
                    fontSize = 12.sp
                )
                Button(
                    onClick = {
                        exportLauncher.launch("mi-gimnasio-backup-${LocalDate.now()}.zip")
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Exportar copia de seguridad (.zip)")
                }
                OutlinedButton(
                    onClick = {
                        importLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Importar copia de seguridad (.zip)")
                }
                if (isBusy) {
                    Text("Procesando copia local…", color = ChalkDim, fontSize = 12.sp)
                }
                message?.let {
                    Text(
                        it,
                        color = if (it.startsWith("Copia") || it.startsWith("Datos restaurados")) {
                            Chalk
                        } else {
                            Color(0xFFEF4444)
                        },
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(stringResource(R.string.cerrar), color = Chalk)
            }
        }
    )

    // Confirmación antes de reemplazar los datos actuales.
    pendingImport?.let { source ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Reemplazar datos actuales") },
            text = {
                Text("La importación reemplazará los grupos, ejercicios, fotos e historial actuales. ¿Quieres continuar?")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    scope.launch {
                        isBusy = true
                        try {
                            withContext(Dispatchers.IO) { backupManager.importFrom(source) }
                            message = "Datos restaurados correctamente."
                            refreshStorageUsage()
                        } catch (error: IOException) {
                            message = error.message ?: "No se pudo importar la copia."
                        } catch (error: SQLiteException) {
                            message = error.message ?: "No se pudo restaurar la base de datos."
                        } finally {
                            isBusy = false
                        }
                    }
                }) { Text("Reemplazar datos", color = Color(0xFFEF4444)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("Cancelar") }
            }
        )
    }
}

// Muestra bytes como B, KB o MB.
private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val megabytes = bytes / (1024.0 * 1024.0)
    if (megabytes >= 1.0) return "${(megabytes * 10).roundToInt() / 10.0} MB"
    return "${(bytes / 1024.0).roundToInt()} KB"
}
