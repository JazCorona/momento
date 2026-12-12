package com.jazcorona.momento.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jazcorona.momento.MomentoApp

class CleanupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        (applicationContext as MomentoApp).repository.cleanup()
        return Result.success()
    }
}
