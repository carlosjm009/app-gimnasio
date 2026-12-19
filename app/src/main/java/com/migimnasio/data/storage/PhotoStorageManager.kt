package com.migimnasio.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max

/** Gestiona las fotos de las máquinas dentro del almacenamiento privado de la app. */
class PhotoStorageManager(private val context: Context) {
    private val pendingCaptures = ConcurrentHashMap<String, File>()
    private val photoDirectory = File(context.filesDir, PHOTO_DIRECTORY)

    // Crea un archivo temporal para la cámara. FileProvider da a la app de cámara un Uri
    // con permiso para escribir en él sin exponer el resto de archivos.
    fun createCaptureUri(): Uri {
        val cameraDirectory = File(context.cacheDir, CAMERA_DIRECTORY)
        if (!cameraDirectory.exists() && !cameraDirectory.mkdirs()) {
            throw IOException("No se pudo crear el directorio temporal de cámara.")
        }
        val capture = File.createTempFile("capture_", ".jpg", cameraDirectory)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            capture
        )
        pendingCaptures[uri.toString()] = capture
        return uri
    }

    // Reduce la imagen, corrige su orientación y la guarda como JPEG. Devuelve el nombre.
    // `recycle()` libera la memoria de un Bitmap.
    @Throws(IOException::class)
    fun savePhoto(sourceUri: Uri): String {
        if (!photoDirectory.exists() && !photoDirectory.mkdirs()) {
            throw IOException("No se pudo crear el almacenamiento privado de fotos.")
        }
        val outputName = "${UUID.randomUUID()}.jpg"
        val outputFile = File(photoDirectory, outputName)
        try {
            val orientation = context.contentResolver.openInputStream(sourceUri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: throw IOException("No se pudo leer la imagen seleccionada.")
            val bitmap = decodeScaledBitmap(sourceUri)
            val orientedBitmap = applyOrientation(bitmap, orientation)
            outputFile.outputStream().use { output ->
                if (!orientedBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                    throw IOException("No se pudo guardar la imagen de la máquina.")
                }
            }
            if (orientedBitmap !== bitmap) orientedBitmap.recycle()
            bitmap.recycle()
            return outputName
        } catch (error: IOException) {
            outputFile.delete()
            throw error
        } catch (error: IllegalArgumentException) {
            outputFile.delete()
            throw IOException("No se pudo procesar la imagen seleccionada.", error)
        }
        // La captura temporal NO se borra aquí: si falla un paso posterior (por ejemplo la base
        // de datos) hay que poder reintentar. Quien llama la descarta con discardCapture.
    }

    // Borra una foto temporal que al final no se va a usar.
    fun discardCapture(uri: Uri) {
        pendingCaptures.remove(uri.toString())?.delete()
    }

    // Antes de borrar comprueba que el archivo está realmente en la carpeta de fotos.
    fun deletePhoto(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        val file = File(photoDirectory, fileName)
        if (file.parentFile?.canonicalFile != photoDirectory.canonicalFile) {
            throw IOException("Nombre de foto no válido.")
        }
        if (file.exists() && !file.delete()) {
            throw IOException("No se pudo eliminar la foto anterior.")
        }
    }

    // Devuelve el archivo de una foto, o null si no existe o el nombre no es válido.
    fun getPhotoFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val file = File(photoDirectory, fileName)
        return file.takeIf { it.parentFile?.canonicalFile == photoDirectory.canonicalFile && it.isFile }
    }

    // Para no agotar la memoria: primero lee solo las dimensiones (inJustDecodeBounds),
    // luego carga una versión reducida (inSampleSize, potencia de 2) y ajusta al tamaño máximo.
    private fun decodeScaledBitmap(uri: Uri): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Con inJustDecodeBounds, decodeStream devuelve siempre null (solo rellena `bounds`),
        // así que no se puede usar ese resultado para saber si el archivo se abrió.
        val opened = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
            true
        } ?: false
        if (!opened) throw IOException("No se pudo abrir la imagen seleccionada.")
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("El archivo seleccionado no es una imagen válida.")
        }
        val sampleSize = max(
            1,
            max(bounds.outWidth, bounds.outHeight) / MAX_DIMENSION
        ).let { size ->
            var powerOfTwo = 1
            while (powerOfTwo * 2 <= size) powerOfTwo *= 2
            powerOfTwo
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("No se pudo decodificar la imagen seleccionada.")
        val largestSide = max(bitmap.width, bitmap.height)
        if (largestSide <= MAX_DIMENSION) return bitmap
        val scale = MAX_DIMENSION.toFloat() / largestSide
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    // Muchas cámaras guardan la foto girada y lo anotan en los metadatos EXIF.
    // Una `Matrix` aplica el giro o volteo necesario.
    private fun applyOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    // Límites: lado mayor de 1280 píxeles y calidad JPEG 80.
    private companion object {
        const val PHOTO_DIRECTORY = "machine_photos"
        const val CAMERA_DIRECTORY = "camera"
        const val MAX_DIMENSION = 1280
        const val JPEG_QUALITY = 80
    }
}
