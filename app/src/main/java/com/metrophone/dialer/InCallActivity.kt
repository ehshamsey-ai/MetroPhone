package com.metrophone.dialer

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.metrophone.dialer.data.DtmfTonePlayer
import com.metrophone.dialer.model.AudioRoute
import com.metrophone.dialer.service.CallManager
import com.metrophone.dialer.ui.screens.InCallScreen
import com.metrophone.dialer.ui.theme.MetroPhoneTheme

class InCallActivity : ComponentActivity() {
    private lateinit var dtmfPlayer: DtmfTonePlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreen()
        dtmfPlayer = DtmfTonePlayer()

        val settingsStore = (application as MetroPhoneApp).settingsStore

        setContent {
            val settings by settingsStore.settings.collectAsState()
            val session by CallManager.session.collectAsState()
            val hasSecondCall by CallManager.hasSecondCall.collectAsState()

            LaunchedEffect(session) {
                if (session == null) {
                    finish()
                }
            }

            MetroPhoneTheme(
                accent = settings.accent,
                darkTheme = true,
                language = settings.language
            ) {
                session?.let { activeSession ->
                    InCallScreen(
                        session = activeSession,
                        hasSecondCall = hasSecondCall,
                        onAnswer = { CallManager.answer() },
                        onRejectOrEnd = { CallManager.rejectOrEnd() },
                        onRejectWithSms = { msg -> CallManager.rejectWithSms(msg) },
                        onToggleMute = { CallManager.toggleMute() },
                        onToggleSpeaker = { CallManager.toggleSpeaker() },
                        onToggleBluetooth = {
                            val next = if (activeSession.audioRoute == AudioRoute.BLUETOOTH) {
                                AudioRoute.EARPIECE
                            } else {
                                AudioRoute.BLUETOOTH
                            }
                            CallManager.setAudioRoute(next)
                        },
                        onToggleHold = { CallManager.toggleHold() },
                        onSwapCalls = { CallManager.swapCalls() },
                        onAddCall = {
                            startActivity(Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            })
                        },
                        onSendDtmf = { digit ->
                            if (settings.dtmfTones) dtmfPlayer.playDigit(digit)
                            CallManager.sendDtmf(digit)
                        }
                    )
                }
            }
        }
    }

    private fun configureLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    override fun onDestroy() {
        dtmfPlayer.release()
        super.onDestroy()
    }
}
