package com.mossgreen.sage.worker

import android.app.NotificationManager
import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.io.File

class CleanupDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {

    companion object {
        const val KEY_FILE_PATH = "file_path"
        const val KEY_NOTIFICATION_ID = "notification_id"
    }

    override fun doWork(): Result {
        val filePath = inputData.getString(KEY_FILE_PATH) ?: return Result.success()
        val notificationId = inputData.getInt(KEY_NOTIFICATION_ID, 0)

        val file = File(filePath)
        if (file.exists()) {
            file.delete()
        }
        if (notificationId != 0) {
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notificationId)
        }
        return Result.success()
    }
}
