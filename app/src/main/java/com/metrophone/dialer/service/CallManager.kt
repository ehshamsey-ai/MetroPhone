package com.metrophone.dialer.service

import android.content.Context
import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import com.metrophone.dialer.InCallActivity
import com.metrophone.dialer.data.DialerRepository
import com.metrophone.dialer.model.AudioRoute
import com.metrophone.dialer.model.CallPhase
import com.metrophone.dialer.model.CallSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object CallManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var inCallService: InCallService? = null
    private val activeCalls = mutableListOf<Call>()
    private var primaryCall: Call? = null
    private var clearJob: Job? = null
    private var simConnectJob: Job? = null
    private var appContext: Context? = null

    private val _session = MutableStateFlow<CallSession?>(null)
    val session: StateFlow<CallSession?> = _session.asStateFlow()

    private val _hasSecondCall = MutableStateFlow(false)
    val hasSecondCall: StateFlow<Boolean> = _hasSecondCall.asStateFlow()

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            if (call == primaryCall) {
                syncFromTelecom(call)
            }
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            if (call == primaryCall) {
                syncFromTelecom(call)
            }
        }
    }

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun attachService(service: InCallService) {
        inCallService = service
        appContext = service.applicationContext
    }

    fun detachService(service: InCallService) {
        if (inCallService == service) {
            inCallService = null
        }
    }

    fun onCallAdded(call: Call) {
        clearJob?.cancel()
        simConnectJob?.cancel()
        if (!activeCalls.contains(call)) {
            activeCalls.add(call)
            call.registerCallback(callCallback)
        }
        primaryCall = call
        _hasSecondCall.value = activeCalls.size > 1
        syncFromTelecom(call)
        openInCallScreen()
    }

    fun onCallRemoved(call: Call) {
        call.unregisterCallback(callCallback)
        activeCalls.remove(call)
        _hasSecondCall.value = activeCalls.size > 1

        if (activeCalls.isNotEmpty()) {
            primaryCall = activeCalls.first()
            syncFromTelecom(primaryCall!!)
        } else {
            primaryCall = null
            _session.value = _session.value?.copy(phase = CallPhase.DISCONNECTED)
            scheduleClearSession()
        }
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        val current = _session.value ?: return
        if (current.isSimulated) return
        _session.value = current.copy(
            isMuted = audioState.isMuted,
            audioRoute = mapRoute(audioState.route),
            availableRoutes = mapSupportedRoutes(audioState.supportedRouteMask)
        )
    }

    private fun syncFromTelecom(call: Call) {
        val ctx = appContext
        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        val existing = _session.value
        val identity = if (ctx != null && number.isNotBlank() &&
            (existing == null || existing.number != number || existing.photoUri == null)
        ) {
            DialerRepository(ctx).lookupCallerSync(number)
        } else {
            null
        }

        val displayName = call.details?.callerDisplayName?.takeIf { it.isNotBlank() }
            ?: identity?.name
            ?: existing?.takeIf { it.number == number }?.name

        val photoUri = identity?.photoUri ?: existing?.takeIf { it.number == number }?.photoUri

        val phase = when (call.state) {
            Call.STATE_RINGING -> CallPhase.RINGING
            Call.STATE_DIALING, Call.STATE_CONNECTING -> CallPhase.DIALING
            Call.STATE_ACTIVE -> CallPhase.ACTIVE
            Call.STATE_HOLDING -> CallPhase.HOLDING
            Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING -> CallPhase.DISCONNECTED
            else -> CallPhase.DIALING
        }

        val connectedMillis = when {
            phase == CallPhase.ACTIVE && existing?.connectedAtMillis != null && existing.number == number ->
                existing.connectedAtMillis
            phase == CallPhase.ACTIVE && call.details?.connectTimeMillis ?: 0L > 0L ->
                call.details.connectTimeMillis
            phase == CallPhase.ACTIVE -> System.currentTimeMillis()
            else -> existing?.takeIf { it.number == number }?.connectedAtMillis
        }

        val audioState = inCallService?.callAudioState

        _session.value = CallSession(
            id = number.ifEmpty { "call_${System.currentTimeMillis()}" },
            number = number,
            name = displayName,
            photoUri = photoUri,
            phase = phase,
            connectedAtMillis = connectedMillis,
            isMuted = audioState?.isMuted ?: existing?.isMuted ?: false,
            isOnHold = phase == CallPhase.HOLDING,
            audioRoute = audioState?.let { mapRoute(it.route) } ?: AudioRoute.EARPIECE,
            availableRoutes = audioState?.let { mapSupportedRoutes(it.supportedRouteMask) }
                ?: setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER),
            isSimulated = false
        )

        if (phase == CallPhase.DISCONNECTED) {
            scheduleClearSession()
        }
    }

    fun answer() {
        val current = _session.value ?: return
        if (current.isSimulated) {
            _session.value = current.copy(
                phase = CallPhase.ACTIVE,
                connectedAtMillis = System.currentTimeMillis(),
                isOnHold = false
            )
            return
        }
        primaryCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectOrEnd() {
        val current = _session.value ?: return
        if (current.isSimulated) {
            simConnectJob?.cancel()
            _session.value = current.copy(phase = CallPhase.DISCONNECTED)
            scheduleClearSession()
            return
        }
        val call = primaryCall ?: return
        if (call.state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun rejectWithSms(message: String) {
        val current = _session.value ?: return
        if (current.isSimulated) {
            _session.value = current.copy(phase = CallPhase.DISCONNECTED)
            scheduleClearSession()
            return
        }
        primaryCall?.reject(true, message)
    }

    fun toggleMute() {
        val current = _session.value ?: return
        val newMuted = !current.isMuted
        if (current.isSimulated) {
            _session.value = current.copy(isMuted = newMuted)
            return
        }
        inCallService?.setMuted(newMuted)
        _session.value = current.copy(isMuted = newMuted)
    }

    fun toggleHold() {
        val current = _session.value ?: return
        val nextHold = !current.isOnHold
        if (current.isSimulated) {
            _session.value = current.copy(
                isOnHold = nextHold,
                phase = if (nextHold) CallPhase.HOLDING else CallPhase.ACTIVE
            )
            return
        }
        val call = primaryCall ?: return
        if (nextHold) call.hold() else call.unhold()
    }

    fun setAudioRoute(route: AudioRoute) {
        val current = _session.value ?: return
        if (current.isSimulated) {
            _session.value = current.copy(audioRoute = route)
            return
        }
        val mask = when (route) {
            AudioRoute.EARPIECE -> CallAudioState.ROUTE_EARPIECE
            AudioRoute.SPEAKER -> CallAudioState.ROUTE_SPEAKER
            AudioRoute.BLUETOOTH -> CallAudioState.ROUTE_BLUETOOTH
            AudioRoute.WIRED_HEADSET -> CallAudioState.ROUTE_WIRED_HEADSET
        }
        inCallService?.setAudioRoute(mask)
        _session.value = current.copy(audioRoute = route)
    }

    fun toggleSpeaker() {
        val current = _session.value ?: return
        val nextRoute = if (current.audioRoute == AudioRoute.SPEAKER) {
            AudioRoute.EARPIECE
        } else {
            AudioRoute.SPEAKER
        }
        setAudioRoute(nextRoute)
    }

    fun swapCalls() {
        if (activeCalls.size < 2) return
        val other = activeCalls.firstOrNull { it != primaryCall } ?: return
        primaryCall?.hold()
        other.unhold()
        primaryCall = other
        syncFromTelecom(other)
    }

    fun sendDtmf(digit: Char) {
        val call = primaryCall ?: return
        if (_session.value?.isSimulated == true) return
        try {
            call.playDtmfTone(digit)
            scope.launch {
                delay(150)
                try {
                    call.stopDtmfTone()
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
    }

    fun startSimulatedCall(
        context: Context,
        name: String,
        number: String,
        incoming: Boolean,
        photoUri: String? = null
    ) {
        clearJob?.cancel()
        simConnectJob?.cancel()
        appContext = context.applicationContext

        _session.value = CallSession(
            id = "sim_${System.currentTimeMillis()}",
            number = number,
            name = name,
            photoUri = photoUri,
            phase = if (incoming) CallPhase.RINGING else CallPhase.DIALING,
            connectedAtMillis = null,
            isMuted = false,
            isOnHold = false,
            audioRoute = AudioRoute.EARPIECE,
            availableRoutes = setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER, AudioRoute.BLUETOOTH),
            isSimulated = true
        )

        if (!incoming) {
            simConnectJob = scope.launch {
                delay(1600)
                val cur = _session.value
                if (cur?.isSimulated == true && cur.phase == CallPhase.DIALING) {
                    _session.value = cur.copy(
                        phase = CallPhase.ACTIVE,
                        connectedAtMillis = System.currentTimeMillis()
                    )
                }
            }
        }

        openInCallScreen(context)
    }

    private fun openInCallScreen(context: Context? = appContext) {
        val ctx = context ?: return
        val intent = Intent(ctx, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        ctx.startActivity(intent)
    }

    private fun scheduleClearSession() {
        clearJob?.cancel()
        clearJob = scope.launch {
            delay(1300)
            if (activeCalls.isEmpty() && _session.value?.phase == CallPhase.DISCONNECTED) {
                _session.value = null
            }
        }
    }

    private fun mapRoute(route: Int): AudioRoute = when (route) {
        CallAudioState.ROUTE_SPEAKER -> AudioRoute.SPEAKER
        CallAudioState.ROUTE_BLUETOOTH -> AudioRoute.BLUETOOTH
        CallAudioState.ROUTE_WIRED_HEADSET -> AudioRoute.WIRED_HEADSET
        else -> AudioRoute.EARPIECE
    }

    private fun mapSupportedRoutes(mask: Int): Set<AudioRoute> {
        val routes = mutableSetOf<AudioRoute>()
        if (mask and CallAudioState.ROUTE_EARPIECE != 0) routes.add(AudioRoute.EARPIECE)
        if (mask and CallAudioState.ROUTE_SPEAKER != 0) routes.add(AudioRoute.SPEAKER)
        if (mask and CallAudioState.ROUTE_BLUETOOTH != 0) routes.add(AudioRoute.BLUETOOTH)
        if (mask and CallAudioState.ROUTE_WIRED_HEADSET != 0) routes.add(AudioRoute.WIRED_HEADSET)
        if (routes.isEmpty()) {
            routes.add(AudioRoute.EARPIECE)
            routes.add(AudioRoute.SPEAKER)
        }
        return routes
    }
}
