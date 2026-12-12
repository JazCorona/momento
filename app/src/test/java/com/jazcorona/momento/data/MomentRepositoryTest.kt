package com.jazcorona.momento.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class MomentRepositoryTest {
    private lateinit var context: Context
    private lateinit var db: MomentoDb
    private lateinit var repo: MomentRepository
    private lateinit var dir: File

    private val hour = 60L * 60 * 1000

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, MomentoDb::class.java).allowMainThreadQueries().build()
        repo = MomentRepository(context, db, EventLog(db.events(), CoroutineScope(Dispatchers.Unconfined)))
        dir = File(context.filesDir, "moments")
    }

    @After
    fun tearDown() {
        db.close()
        dir.deleteRecursively()
    }

    private fun fakeCapture(): File = repo.newCaptureTarget().apply { writeBytes(byteArrayOf(1, 2, 3)) }

    @Test
    fun capturaCompletaCreaArchivoYFila() = runBlocking {
        val m = repo.commitCapture(fakeCapture(), 24 * hour)
        assertTrue(repo.fileOf(m).exists())
        assertFalse(repo.fileOf(m).name.endsWith(".tmp"))
        assertEquals(m.id, repo.get(m.id)?.id)
    }

    @Test
    fun fotoVencidaNoAparecePeroSeBorraAlLimpiar() = runBlocking {
        val m = repo.commitCapture(fakeCapture(), 24 * hour)
        db.moments().setExpiry(m.id, System.currentTimeMillis() - 1)

        // Expiración lógica: no aparece aunque el archivo siga ahí.
        assertTrue(repo.observeActive(System.currentTimeMillis()).first().isEmpty())
        assertTrue(repo.fileOf(m).exists())

        // Borrado físico.
        assertEquals(1, repo.cleanup())
        assertFalse(repo.fileOf(m).exists())
        assertEquals(null, repo.get(m.id))
    }

    @Test
    fun fotoVigenteSobreviveLaLimpieza() = runBlocking {
        val m = repo.commitCapture(fakeCapture(), hour)
        repo.cleanup()
        assertTrue(repo.fileOf(m).exists())
        assertEquals(m.id, repo.get(m.id)?.id)
    }

    @Test
    fun capturaEnCursoNoSeBorra() = runBlocking {
        val tmp = fakeCapture() // .tmp recién escrito, como si CameraX siguiera trabajando
        repo.cleanup()
        assertTrue(tmp.exists())
    }

    @Test
    fun tmpAbandonadoSeBorra() = runBlocking {
        val tmp = fakeCapture()
        tmp.setLastModified(System.currentTimeMillis() - 11 * 60_000)
        repo.cleanup()
        assertFalse(tmp.exists())
    }

    @Test
    fun archivoHuerfanoSinFilaSeBorra() = runBlocking {
        // Simula un cierre del proceso entre el renombrado y la inserción.
        dir.mkdirs()
        val orphan = File(dir, "huerfano.jpg").apply { writeBytes(byteArrayOf(1)) }
        repo.cleanup()
        assertFalse(orphan.exists())
    }

    @Test
    fun filaSinArchivoSeQuita() = runBlocking {
        val m = repo.commitCapture(fakeCapture(), 24 * hour)
        repo.fileOf(m).delete()
        repo.cleanup()
        assertEquals(null, repo.get(m.id))
    }

    @Test
    fun renombradoFallidoNoDejaFila() = runBlocking {
        val missing = repo.newCaptureTarget() // nunca se escribió: renameTo falla
        val result = runCatching { repo.commitCapture(missing, hour) }
        assertTrue(result.isFailure)
        assertTrue(repo.observeActive(0).first().isEmpty())
    }

    @Test
    fun extenderSumaAlPlazoYNoResucitaVencidas() = runBlocking {
        val m = repo.commitCapture(fakeCapture(), hour)
        assertTrue(repo.extend(m.id, m.expiresAt + hour))
        assertEquals(m.expiresAt + hour, repo.get(m.id)!!.expiresAt)

        db.moments().setExpiry(m.id, System.currentTimeMillis() - 1)
        assertFalse(repo.extend(m.id, System.currentTimeMillis() + hour))
    }

    @Test
    fun guardarEnGaleriaRechazaVencidas() = runBlocking {
        val m = repo.commitCapture(fakeCapture(), hour)
        db.moments().setExpiry(m.id, System.currentTimeMillis() - 1)
        assertFalse(repo.saveToGallery(m.id))
    }

    @Test
    fun eliminarBorraArchivoYFila() = runBlocking {
        val m = repo.commitCapture(fakeCapture(), hour)
        repo.delete(m.id)
        assertFalse(repo.fileOf(m).exists())
        assertEquals(null, repo.get(m.id))
    }
}
