package com.jazcorona.momento

import android.app.Application
import androidx.room.Room
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.jazcorona.momento.data.EventLog
import com.jazcorona.momento.data.MomentRepository
import com.jazcorona.momento.data.MomentoDb
import com.jazcorona.momento.data.Prefs
import com.jazcorona.momento.work.CleanupWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** Inyección manual: no hay suficientes dependencias para justificar Hilt. */
class MomentoApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    lateinit var repository: MomentRepository
        private set
    lateinit var prefs: Prefs
        private set

    override fun onCreate() {
        super.onCreate()
        val db = Room.databaseBuilder(this, MomentoDb::class.java, "momento.db").build()
        repository = MomentRepository(this, db, EventLog(db.events(), appScope))
        prefs = Prefs(this)

        // El borrado físico puede retrasarse por Android; por eso también limpiamos al abrir.
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "cleanup",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<CleanupWorker>(15, TimeUnit.MINUTES).build(),
        )
        appScope.launch { repository.cleanup() }
    }
}
