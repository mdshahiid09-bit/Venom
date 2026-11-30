package com.venom.shahid.app.receiver

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object CallStateManager {
    private val _isCallActive = MutableStateFlow(false)
    val isCallActive: StateFlow<Boolean> = _isCallActive.asStateFlow()

    private val _lastCallerAnnounced = MutableStateFlow("")
    val lastCallerAnnounced: StateFlow<String> = _lastCallerAnnounced.asStateFlow()

    fun setCallActive(active: Boolean) {
        _isCallActive.value = active
    }

    fun setLastCaller(label: String) {
        _lastCallerAnnounced.value = label
    }
}
