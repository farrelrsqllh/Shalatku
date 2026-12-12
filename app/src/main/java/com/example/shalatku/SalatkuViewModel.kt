package com.example.shalatku

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shalatku.data.PrayerRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

class SalatKuViewModel(
    private val repository: PrayerRepository = PrayerRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SalatKuUiState())
    val uiState: StateFlow<SalatKuUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun loadPrayers(shouldFail: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                coroutineScope {
                    val prayersDeferred = async {
                        if (shouldFail) repository.getPrayersWithFailure() else repository.getPrayers()
                    }
                    val reminderDeferred = async { repository.getReminder() }
                    val qiblaDeferred = async { repository.getQiblaDirection() }

                    val prayers = prayersDeferred.await()
                    val reminder = reminderDeferred.await()
                    val qibla = qiblaDeferred.await()

                    _uiState.update {
                        it.copy(
                            prayers = prayers,
                            reminder = reminder,
                            qiblaDirection = qibla,
                            isLoading = false
                        )
                    }
                }
            } catch (e: IOException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    fun cancelLoading() {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = false) }
    }

    // --- Fungsi bawaan SalatKu dari assignment sebelumnya ---

    fun togglePrayer(prayerName: String) {
        _uiState.update { state ->
            val updated = if (prayerName in state.donePrayers) {
                state.donePrayers - prayerName
            } else {
                state.donePrayers + prayerName
            }
            state.copy(donePrayers = updated)
        }
    }

    fun clearPrayers() {
        _uiState.update { it.copy(donePrayers = emptyList()) }
    }

    fun selectDay(dayIndex: Int) {
        _uiState.update { it.copy(selectedDay = dayIndex) }
    }

    fun incrementTasbih() {
        _uiState.update { state ->
            val nextCount = state.tasbihCount + 1
            if (nextCount >= state.roundSize) {
                state.copy(
                    tasbihCount = 0,
                    completedRounds = state.completedRounds + 1
                )
            } else {
                state.copy(tasbihCount = nextCount)
            }
        }
    }

    fun resetTasbih() {
        _uiState.update { it.copy(tasbihCount = 0, completedRounds = 0) }
    }

    fun setRoundSize(size: Int) {
        _uiState.update { it.copy(roundSize = size, tasbihCount = 0) }
    }
}