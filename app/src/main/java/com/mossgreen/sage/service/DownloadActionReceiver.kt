package com.mossgreen.sage.service

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class DownloadActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SAVE = "com.mossgreen.sage.SAVE_DOWNLOAD"
        const val EXTRA_FILE_PATH = "file_path"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_WORK_NAME = "work_name"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SAVE) return
        val filePath = intent.getStringExtra(EXTRA_FILE_PATH) ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val workName = intent.getStringExtra(EXTRA_WORK_NAME)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val file = File(filePath)
                val result = MediaDownloader.saveToDownloads(context, file)
                if (!workName.isNullOrBlank()) {
                    WorkManager.getInstance(context).cancelUniqueWork(workName)
                }
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (notificationId != 0) {
                    nm.cancel(notificationId)
                }
                withContext(Dispatchers.Main) {
                    val msg = result.fold(
                        onSuccess = { name -> "Saved to Downloads/sage/$name" },
                        onFailure = { err -> err.message ?: "Failed to save file" }
                    )
                    Toast.makeText(context.applicationContext, msg, Toast.LENGTH_SHORT).show()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
