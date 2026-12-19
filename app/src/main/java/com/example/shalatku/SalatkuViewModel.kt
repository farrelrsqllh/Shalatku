package com.example.shalatku

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

class SalatKuViewModel(
    private val dao: PrayerLogDao,
    private val tasbihDao: TasbihHistoryDao,
    private val settingsRepository: SalatKuSettingsRepository,
    private val locationProvider: LocationProvider,
    private val repository: PrayerRepository = PrayerRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SalatKuUiState())
    val uiState: StateFlow<SalatKuUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private val today: String get() = LocalDate.now().toString()

    init {
        viewModelScope.launch {
            dao.observeByDate(today).collect { entries ->
                val done = entries.filter { it.isDone }.map { it.prayerName }
                _uiState.update { it.copy(donePrayers = done) }
            }
        }

        viewModelScope.launch {
            settingsRepository.roundSize.collect { size ->
                _uiState.update { it.copy(roundSize = size) }
            }
        }

        // Stage 8 Bonus: Observe 5 riwayat putaran tasbih terakhir dari Room
        viewModelScope.launch {
            tasbihDao.observeLastFive().collect { history ->
                _uiState.update { it.copy(tasbihHistory = history) }
            }
        }
    }

    fun loadPrayers(shouldFail: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                coroutineScope {
                    val (lat, lon) = locationProvider.getLastLocation()

                    val prayersDeferred = async {
                        if (shouldFail) repository.getPrayersWithFailure()
                        else repository.getPrayersFromApi(lat, lon)
                    }
                    val reminderDeferred = async { repository.getReminder() }
                    val qiblaDeferred = async { repository.getQiblaDirection(lat, lon) }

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

    fun togglePrayer(prayerName: String) {
        val isCurrentlyDone = prayerName in _uiState.value.donePrayers
        viewModelScope.launch {
            dao.upsert(
                PrayerLogEntry(
                    id = (prayerName + today).hashCode(),
                    prayerName = prayerName,
                    date = today,
                    isDone = !isCurrentlyDone
                )
            )
        }
    }

    fun clearPrayers() {
        viewModelScope.launch {
            dao.clearDate(today)
        }
    }

    fun selectDay(dayIndex: Int) {
        _uiState.update { it.copy(selectedDay = dayIndex) }
    }

    fun incrementTasbih() {
        val currentState = _uiState.value
        val nextCount = currentState.tasbihCount + 1
        if (nextCount >= currentState.roundSize) {
            val timestamp = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date())
            viewModelScope.launch {
                tasbihDao.insertRound(
                    TasbihRoundHistory(
                        roundSize = currentState.roundSize,
                        completedAt = timestamp
                    )
                )
            }
            _uiState.update {
                it.copy(
                    tasbihCount = 0,
                    completedRounds = it.completedRounds + 1
                )
            }
        } else {
            _uiState.update { it.copy(tasbihCount = nextCount) }
        }
    }

    fun resetTasbih() {
        _uiState.update { it.copy(tasbihCount = 0, completedRounds = 0) }
    }

    fun setRoundSize(size: Int) {
        _uiState.update { it.copy(roundSize = size, tasbihCount = 0) }
        viewModelScope.launch {
            settingsRepository.setRoundSize(size)
        }
    }

    companion object {
        fun provideFactory(
            dao: PrayerLogDao,
            tasbihDao: TasbihHistoryDao,
            settingsRepository: SalatKuSettingsRepository,
            locationProvider: LocationProvider
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SalatKuViewModel(dao, tasbihDao, settingsRepository, locationProvider)
            }
        }
    }
}