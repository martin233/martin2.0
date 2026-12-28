package com.martin.fitness.ui.screens.cardio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.data.local.MesocycleEntity
import com.martin.fitness.data.repository.FitnessRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CardioPlyoUiState(
    val isLoading: Boolean = true,
    val mesocycle: MesocycleEntity? = null,
    val activeWeek: Int = 1,
    val entries: List<CardioPlyoLogEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CardioPlyoViewModel @Inject constructor(
    private val repository: FitnessRepository
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<CardioPlyoUiState> = repository.observeActiveMesocycle()
        .flatMapLatest { meso ->
            if (meso == null) {
                flowOf(CardioPlyoUiState(isLoading = true))
            } else {
                val week = meso.activeWeek.coerceIn(1, 7)
                repository.observeCardioForWeek(meso.id, week).map { entries ->
                    CardioPlyoUiState(
                        isLoading = false,
                        mesocycle = meso,
                        activeWeek = week,
                        entries = entries
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = CardioPlyoUiState()
        )

    fun selectWeek(weekNumber: Int) {
        val meso = uiState.value.mesocycle ?: return
        viewModelScope.launch {
            repository.setActiveWeek(meso.id, weekNumber)
        }
    }

    fun updateEntry(entry: CardioPlyoLogEntity) {
        viewModelScope.launch {
            repository.updateCardioPlyoLog(entry)
        }
    }
}
