package com.metrophone.dialer.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_ANSWER -> CallManager.answer()
            ACTION_DECLINE, ACTION_HANGUP -> CallManager.rejectOrEnd()
        }
    }

    companion object {
        const val ACTION_ANSWER = "com.metrophone.dialer.ACTION_ANSWER"
        const val ACTION_DECLINE = "com.metrophone.dialer.ACTION_DECLINE"
        const val ACTION_HANGUP = "com.metrophone.dialer.ACTION_HANGUP"
    }
}
