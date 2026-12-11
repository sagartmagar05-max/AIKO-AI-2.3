package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class OrbPhase {
    OFF,
    IDLE_LISTENING,
    ACTIVE_LISTENING,
    THINKING,
    SPEAKING,
    PAUSED
}

data class AikoRuntimeState(
    val serviceRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isWakeLockHeld: Boolean = false,
    val orbPhase: OrbPhase = OrbPhase.OFF,
    val micLevel: Float = 0f,
    val liveBubbleText: String = "",
    val lastTranscript: String = "",
    val statusDetail: String = "AIKO AI is OFF. Tap AI ON to start.",
    val recoveryCount: Int = 0
)

object AikoServiceState {
    private val _state = MutableStateFlow(AikoRuntimeState())
    val state: StateFlow<AikoRuntimeState> = _state.asStateFlow()

    fun update(transform: (AikoRuntimeState) -> AikoRuntimeState) {
        _state.update(transform)
    }
}
