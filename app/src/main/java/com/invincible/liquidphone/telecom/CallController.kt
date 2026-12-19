package com.invincible.liquidphone.telecom

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

@Immutable
data class CallUiState(
    val hasCall: Boolean = false,
    val callCount: Int = 0,
    val state: Int = Call.STATE_NEW,
    val displayName: String = "",
    val phoneNumber: String = "",
    val isSavedContact: Boolean = false,
    val contactPhoto: ImageBitmap? = null,
    val connectTimeMillis: Long = 0L,
    val isMuted: Boolean = false,
    val audioRoute: Int = CallAudioState.ROUTE_EARPIECE,
    val supportedRouteMask: Int = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER,
    val canHold: Boolean = false,
    val canAddCall: Boolean = false,
    val disconnectReason: String? = null
)

object CallController {

    private var serviceRef: WeakReference<InCallService>? = null
    private val trackedCalls = mutableListOf<Call>()
    private val handler = Handler(Looper.getMainLooper())
    private val lookupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lookupJob: Job? = null
    @Volatile
    private var cachedLookupNumber: String? = null
    @Volatile
    private var cachedLookupResult: Pair<String, ImageBitmap?>? = null

    private val _uiState = MutableStateFlow(CallUiState())
    val uiState: StateFlow<CallUiState> = _uiState.asStateFlow()

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            refreshState()
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            refreshState()
        }
    }

    fun attachService(service: InCallService?) {
        serviceRef = if (service != null) WeakReference(service) else null
    }

    fun onCallAdded(context: Context, call: Call) {
        if (!trackedCalls.contains(call)) {
            trackedCalls.add(call)
            call.registerCallback(callCallback)
        }
        refreshState(context)
    }

    fun onCallRemoved(context: Context, call: Call) {
        call.unregisterCallback(callCallback)
        trackedCalls.remove(call)
        refreshState(context)
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        _uiState.update {
            it.copy(
                isMuted = audioState.isMuted,
                audioRoute = audioState.route,
                supportedRouteMask = audioState.supportedRouteMask
            )
        }
    }

    fun onCanAddCallChanged(canAdd: Boolean) {
        _uiState.update { it.copy(canAddCall = canAdd) }
    }

    fun primaryCall(): Call? {
        return trackedCalls.firstOrNull { it.details.state == Call.STATE_RINGING }
            ?: trackedCalls.firstOrNull {
                val s = it.details.state
                s == Call.STATE_ACTIVE || s == Call.STATE_DIALING || s == Call.STATE_CONNECTING
            }
            ?: trackedCalls.lastOrNull()
    }

    fun refreshState(context: Context? = serviceRef?.get()) {
        val call = primaryCall()
        if (call == null) {
            lookupJob?.cancel()
            cachedLookupNumber = null
            cachedLookupResult = null
            _uiState.update {
                CallUiState(
                    isMuted = it.isMuted,
                    audioRoute = it.audioRoute,
                    supportedRouteMask = it.supportedRouteMask
                )
            }
            return
        }

        val details = call.details
        val rawHandle = details.handle?.schemeSpecificPart?.trim().orEmpty()
        val callerDisplay = details.callerDisplayName?.trim().orEmpty()
        val cached = if (rawHandle.isNotEmpty() && cachedLookupNumber == rawHandle) cachedLookupResult else null

        val isSaved = !cached?.first.isNullOrBlank()
        val displayName = when {
            isSaved -> cached!!.first
            callerDisplay.isNotEmpty() -> callerDisplay
            rawHandle.isNotEmpty() -> rawHandle
            else -> "Unknown Caller"
        }

        val state = details.state
        val canHold = (details.callCapabilities and Call.Details.CAPABILITY_HOLD) != 0 ||
            (details.callCapabilities and Call.Details.CAPABILITY_SUPPORT_HOLD) != 0
        val disconnectMsg = details.disconnectCause?.label?.toString()?.takeIf { it.isNotBlank() }

        _uiState.update { current ->
            current.copy(
                hasCall = true,
                callCount = trackedCalls.size,
                state = state,
                displayName = displayName,
                phoneNumber = rawHandle.ifEmpty { "Private Number" },
                isSavedContact = isSaved || callerDisplay.isNotEmpty(),
                contactPhoto = cached?.second ?: current.contactPhoto?.takeIf { current.phoneNumber == rawHandle },
                connectTimeMillis = details.connectTimeMillis,
                canHold = canHold,
                disconnectReason = disconnectMsg
            )
        }

        // Perform contact lookup + bitmap decode off the main thread, cached per handle
        val appContext = context?.applicationContext ?: serviceRef?.get()?.applicationContext
        if (appContext != null && rawHandle.isNotEmpty() && cachedLookupNumber != rawHandle) {
            cachedLookupNumber = rawHandle
            cachedLookupResult = null
            lookupJob?.cancel()
            lookupJob = lookupScope.launch {
                val resolved = lookupContact(appContext, rawHandle)
                if (cachedLookupNumber != rawHandle) return@launch
                cachedLookupResult = resolved
                if (resolved != null) {
                    val savedName = resolved.first
                    _uiState.update { current ->
                        if (current.phoneNumber != rawHandle) current
                        else current.copy(
                            displayName = savedName.ifBlank { current.displayName },
                            isSavedContact = savedName.isNotBlank() || current.isSavedContact,
                            contactPhoto = resolved.second ?: current.contactPhoto
                        )
                    }
                }
            }
        }
    }

    fun answer() {
        val call = primaryCall() ?: return
        call.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectOrDisconnect() {
        val call = primaryCall() ?: return
        if (call.details.state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun rejectWithMessage(message: String) {
        val call = primaryCall() ?: return
        if (call.details.state == Call.STATE_RINGING) {
            call.reject(true, message)
        }
    }

    fun toggleMute() {
        val service = serviceRef?.get() ?: return
        val next = !_uiState.value.isMuted
        service.setMuted(next)
    }

    fun toggleSpeaker() {
        val service = serviceRef?.get() ?: return
        val current = _uiState.value.audioRoute
        val target = if (current == CallAudioState.ROUTE_SPEAKER) {
            if ((_uiState.value.supportedRouteMask and CallAudioState.ROUTE_BLUETOOTH) != 0) {
                CallAudioState.ROUTE_BLUETOOTH
            } else {
                CallAudioState.ROUTE_EARPIECE
            }
        } else {
            CallAudioState.ROUTE_SPEAKER
        }
        service.setAudioRoute(target)
    }

    fun setAudioRoute(route: Int) {
        serviceRef?.get()?.setAudioRoute(route)
    }

    fun toggleHold() {
        val call = primaryCall() ?: return
        if (call.details.state == Call.STATE_HOLDING) {
            call.unhold()
        } else if (call.details.state == Call.STATE_ACTIVE) {
            call.hold()
        }
    }

    fun swapCalls() {
        val holding = trackedCalls.firstOrNull { it.details.state == Call.STATE_HOLDING } ?: return
        holding.unhold()
    }

    fun playDtmf(digit: Char) {
        val call = primaryCall() ?: return
        call.playDtmfTone(digit)
        handler.postDelayed({ runCatching { call.stopDtmfTone() } }, 140L)
    }

    private fun lookupContact(context: Context, number: String): Pair<String, ImageBitmap?>? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(number)
        )
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.PhoneLookup.DISPLAY_NAME,
                    ContactsContract.PhoneLookup.PHOTO_URI
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val name = cursor.getString(0).orEmpty()
                val photoUri = cursor.getString(1)
                val photo: Bitmap? = if (!photoUri.isNullOrBlank()) {
                    context.contentResolver.openInputStream(Uri.parse(photoUri))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } else null
                name to photo?.asImageBitmap()
            }
        }.getOrNull()
    }
}
