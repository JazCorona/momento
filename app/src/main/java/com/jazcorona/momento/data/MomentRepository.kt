package com.jazcorona.momento.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Único punto que toca archivos y base de datos.
 *
 * Todas las operaciones que borran o mueven archivos pasan por [lock], así la limpieza
 * nunca borra una foto a mitad de exportarla ("Conservar") o de extenderla.
 */
class MomentRepository(
    private val context: Context,
    private val db: MomentoDb,
    val events: EventLog,
) {
    private val lock = Mutex()
    private val dir: File = File(context.filesDir, "moments").apply { mkdirs() }

    fun observeActive(now: Long): Flow<List<Moment>> = db.moments().observeActive(now)

    suspend fun get(id: Long): Moment? = db.moments().get(id)

    fun fileOf(moment: Moment): File = File(dir, moment.fileName)

    /** Archivo temporal donde CameraX escribe. Si la captura se interrumpe, queda como .tmp y se limpia. */
    fun newCaptureTarget(): File = File(dir, "${UUID.randomUUID()}.jpg.tmp")

    /** Se llama solo cuando CameraX confirmó que el archivo está completo. */
    suspend fun commitCapture(tmp: File, durationMs: Long): Moment = withContext(Dispatchers.IO) {
        lock.withLock {
            val final = File(dir, tmp.name.removeSuffix(".tmp"))
            check(tmp.renameTo(final)) { "No se pudo guardar la foto" }
            val now = System.currentTimeMillis()
            val moment = Moment(fileName = final.name, createdAt = now, expiresAt = now + durationMs)
            moment.copy(id = db.moments().insert(moment))
        }
    }

    suspend fun extend(id: Long, newExpiresAt: Long): Boolean = lock.withLock {
        val m = db.moments().get(id) ?: return false
        if (m.expiresAt <= System.currentTimeMillis()) return false
        db.moments().setExpiry(id, newExpiresAt)
        true
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        lock.withLock {
            val m = db.moments().get(id) ?: return@withLock
            File(dir, m.fileName).delete()
            db.moments().delete(id)
        }
    }

    /**
     * "Guardar en galería": crea una copia permanente en Pictures/Momento.
     * La temporal sigue intacta en Momento (decisión de producto, 2026-12-12).
     * Devuelve false si ya había expirado, para no resucitar una foto vencida.
     */
    suspend fun saveToGallery(id: Long): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            val m = db.moments().get(id) ?: return@withLock false
            if (m.expiresAt <= System.currentTimeMillis()) return@withLock false
            val src = File(dir, m.fileName)
            if (!src.exists()) return@withLock false

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "Momento_${m.createdAt}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.DATE_TAKEN, m.createdAt)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Momento")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withLock false
            try {
                resolver.openOutputStream(uri)!!.use { out -> src.inputStream().use { it.copyTo(out) } }
                resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                return@withLock false
            }
            true
        }
    }

    /** Uri temporal para compartir. La copia que reciba la otra app queda fuera de nuestro control. */
    fun shareUri(moment: Moment): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.files", fileOf(moment))

    /**
     * Borrado físico. Corre al abrir la app y desde WorkManager.
     * También recupera capturas interrumpidas (.tmp) y archivos huérfanos sin fila.
     */
    suspend fun cleanup(): Int = withContext(Dispatchers.IO) {
        lock.withLock {
            val now = System.currentTimeMillis()
            val expired = db.moments().expired(now)
            for (m in expired) {
                File(dir, m.fileName).delete()
                db.moments().delete(m.id)
                events.log("expired", m.fileName)
            }
            // Filas cuyo archivo desapareció: se quitan para no mostrar fotos rotas.
            for (m in db.moments().all()) {
                if (!File(dir, m.fileName).exists()) {
                    db.moments().delete(m.id)
                    events.log("missing_file")
                }
            }
            val known = db.moments().allFileNames().toSet()
            dir.listFiles()?.forEach { f ->
                // 10 min de margen: una captura lenta nunca debe perder su .tmp mientras CameraX escribe.
                val staleTmp = f.name.endsWith(".tmp") && now - f.lastModified() > 10 * 60_000
                val orphan = !f.name.endsWith(".tmp") && f.name !in known
                if (staleTmp || orphan) f.delete()
            }
            expired.size
        }
    }
}
