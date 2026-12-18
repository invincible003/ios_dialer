package com.invincible.liquidphone.telecom

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.invincible.liquidphone.InCallActivity
import com.invincible.liquidphone.R

class LiquidInCallService : InCallService() {

    companion object {
        const val CHANNEL_INCOMING = "liquidphone_calls_incoming"
        const val CHANNEL_ONGOING = "liquidphone_calls_ongoing"
        const val NOTIF_ID = 7001
    }

    private val callStateWatcher = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            updateNotification()
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            updateNotification()
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        CallController.attachService(this)
        ensureChannels()
        return super.onBind(intent)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        CallController.attachService(null)
        cancelNotification()
        return super.onUnbind(intent)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        call.registerCallback(callStateWatcher)
        CallController.attachService(this)
        CallController.onCallAdded(this, call)
        updateNotification()
        launchInCallUi()
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callStateWatcher)
        CallController.onCallRemoved(this, call)
        if (CallController.primaryCall() == null) {
            cancelNotification()
        } else {
            updateNotification()
        }
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        CallController.onAudioStateChanged(audioState)
    }

    override fun onCanAddCallChanged(canAddCall: Boolean) {
        super.onCanAddCallChanged(canAddCall)
        CallController.onCanAddCallChanged(canAddCall)
    }

    private fun launchInCallUi() {
        val intent = Intent(this, InCallActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val opts = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                .toBundle()
            runCatching { startActivity(intent, opts) }
                .onFailure { runCatching { startActivity(intent) } }
        } else {
            runCatching { startActivity(intent) }
        }
    }

    private fun ensureChannels() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_INCOMING) == null) {
            val incoming = NotificationChannel(
                CHANNEL_INCOMING,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen incoming Liquid Glass call alerts"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
            }
            nm.createNotificationChannel(incoming)
        }
        if (nm.getNotificationChannel(CHANNEL_ONGOING) == null) {
            val ongoing = NotificationChannel(
                CHANNEL_ONGOING,
                "Ongoing Calls",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Active call controls"
                setSound(null, null)
            }
            nm.createNotificationChannel(ongoing)
        }
    }

    private fun updateNotification() {
        val call = CallController.primaryCall() ?: run {
            cancelNotification()
            return
        }
        ensureChannels()
        val uiState = CallController.uiState.value
        val state = call.details.state
        val isIncoming = state == Call.STATE_RINGING

        val fullScreenIntent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val contentPending = PendingIntent.getActivity(
            this,
            10,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val answerPending = PendingIntent.getBroadcast(
            this,
            11,
            Intent(this, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_ANSWER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declinePending = PendingIntent.getBroadcast(
            this,
            12,
            Intent(this, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_DECLINE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val caller = Person.Builder()
            .setName(uiState.displayName.ifBlank { uiState.phoneNumber.ifBlank { "Incoming Call" } })
            .setImportant(true)
            .build()

        val callStyle = if (isIncoming) {
            Notification.CallStyle.forIncomingCall(caller, declinePending, answerPending)
        } else {
            Notification.CallStyle.forOngoingCall(caller, declinePending)
        }

        val builder = Notification.Builder(
            this,
            if (isIncoming) CHANNEL_INCOMING else CHANNEL_ONGOING
        )
            .setSmallIcon(Icon.createWithResource(this, R.drawable.ic_call_notif))
            .setContentIntent(contentPending)
            .setFullScreenIntent(contentPending, true)
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setStyle(callStyle)

        runCatching {
            getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, builder.build())
        }
    }

    private fun cancelNotification() {
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID)
        }
    }
}
