package com.wanderlist.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wanderlist.data.common.toAppError
import com.wanderlist.domain.model.Statistics
import com.wanderlist.domain.repository.CategoryRepository
import com.wanderlist.domain.repository.PlaceRepository
import com.wanderlist.domain.repository.VisitRepository
import com.wanderlist.domain.usecase.ComputeStatisticsUseCase
import com.wanderlist.ui.components.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** Statystyki są liczone na bieżąco z danych w Room, więc odświeżają się same po każdej zmianie. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel @Inject constructor(
    private val placeRepository: PlaceRepository,
    private val visitRepository: VisitRepository,
    private val categoryRepository: CategoryRepository,
    private val computeStatistics: ComputeStatisticsUseCase,
) : ViewModel() {
    private val reload = MutableStateFlow(0)

    val uiState: StateFlow<UiState<Statistics>> = reload
        .flatMapLatest {
            combine(
                placeRepository.observePlaces(),
                visitRepository.observeVisits(),
                categoryRepository.observeCategories(),
            ) { places, visits, categories -> computeStatistics(places, visits, categories) }
                .map<Statistics, UiState<Statistics>> { UiState.Success(it) }
                .catch { emit(UiState.Error(it.toAppError())) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun retry() = reload.update { it + 1 }
}
