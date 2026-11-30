package com.grabtube.app.core

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grabtube.app.GrabTubeApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface FetchState {
    data object Idle : FetchState
    data object Loading : FetchState
    data class Success(val clip: ClipInfo) : FetchState
    data class Error(val message: String) : FetchState
}

class MainViewModel : ViewModel() {

    private val _state = MutableStateFlow<FetchState>(FetchState.Idle)
    val state: StateFlow<FetchState> = _state

    fun fetch(url: String) {
        val link = url.trim()
        if (link.isBlank()) return
        _state.value = FetchState.Loading
        viewModelScope.launch {
            _state.value = try {
                if (!GrabTubeApp.ready) {
                    val ok = GrabTubeApp.awaitReady(55_000L)
                    if (!ok) {
                        return@launch FetchState.Error(
                            "Engine not ready. Close other apps & free RAM, then retry."
                        )
                    }
                }
                FetchState.Success(YtDlpManager.fetchInfo(link))
            } catch (e: Exception) {
                FetchState.Error(e.message ?: "Failed to resolve link")
            }
        }
    }

    fun reset() {
        _state.value = FetchState.Idle
    }
}
