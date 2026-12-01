package com.omniai.studio.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class UpdateDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(
            UpdateNotificationHelper.EXTRA_NOTIFICATION_ID,
            UpdateNotificationHelper.NOTIFICATION_ID
        )
        UpdateNotificationHelper.cancel(context, notificationId)
    }
}