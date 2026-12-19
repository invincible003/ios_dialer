package com.invincible.liquidphone

import android.content.Intent
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.Call
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.invincible.liquidphone.telecom.CallController
import com.invincible.liquidphone.ui.IncomingCallPrefs
import com.invincible.liquidphone.ui.IncomingCallStyle
import com.invincible.liquidphone.ui.LiquidInCallScreen
import com.invincible.liquidphone.ui.LiquidPhoneTheme
import com.invincible.liquidphone.ui.WallpaperBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class InCallActivity : ComponentActivity() {

    private val incomingStyleState = mutableStateOf(IncomingCallStyle.SLIDE_TO_ANSWER)

    override fun onResume() {
        super.onResume()
        incomingStyleState.value = IncomingCallPrefs.getStyle(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        WallpaperBridge.enableNativeWindowBlur(this, 120)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.statusBars())
        }

        incomingStyleState.value = IncomingCallPrefs.getStyle(this)

        setContent {
            LiquidPhoneTheme {
                val realState by CallController.uiState.collectAsState()
                var wallpaper by remember { mutableStateOf(WallpaperBridge.getMemoryCached()) }

                LaunchedEffect(Unit) {
                    if (wallpaper == null) {
                        wallpaper = withContext(Dispatchers.IO) {
                            WallpaperBridge.loadDeviceWallpaper(this@InCallActivity)
                        }
                    }
                }

                LaunchedEffect(realState.hasCall, realState.state) {
                    if (!realState.hasCall) {
                        delay(400)
                        if (!CallController.uiState.value.hasCall) {
                            finishAndRemoveTask()
                        }
                    } else if (realState.state == Call.STATE_DISCONNECTED) {
                        delay(1_100)
                        if (!CallController.uiState.value.hasCall ||
                            CallController.uiState.value.state == Call.STATE_DISCONNECTED
                        ) {
                            finishAndRemoveTask()
                        }
                    }
                }

                if (realState.hasCall) {
                    LiquidInCallScreen(
                        uiState = realState,
                        wallpaper = wallpaper,
                        incomingStyle = incomingStyleState.value,
                        onAnswer = { CallController.answer() },
                        onDeclineOrHangup = { CallController.rejectOrDisconnect() },
                        onRejectWithMessage = { msg -> CallController.rejectWithMessage(msg) },
                        onToggleMute = { CallController.toggleMute() },
                        onToggleSpeaker = { CallController.toggleSpeaker() },
                        onToggleHold = { CallController.toggleHold() },
                        onSwapCalls = { CallController.swapCalls() },
                        onPlayDtmf = { ch -> CallController.playDtmf(ch) },
                        onAddCall = {
                            runCatching {
                                startActivity(
                                    Intent(this@InCallActivity, DialerActivity::class.java)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        onOpenContacts = {
                            runCatching {
                                startActivity(
                                    Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
