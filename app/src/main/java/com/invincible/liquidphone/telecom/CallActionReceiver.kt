package com.invincible.liquidphone.telecom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.invincible.liquidphone.InCallActivity

class CallActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_ANSWER = "com.invincible.liquidphone.ACTION_ANSWER"
        const val ACTION_DECLINE = "com.invincible.liquidphone.ACTION_DECLINE"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_ANSWER -> {
                CallController.answer()
                val ui = Intent(context, InCallActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                runCatching { context.startActivity(ui) }
            }
            ACTION_DECLINE -> {
                CallController.rejectOrDisconnect()
            }
        }
    }
}
