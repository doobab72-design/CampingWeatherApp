package com.campingweather.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campingweather.data.model.CampingSchedule
import com.campingweather.data.model.CampingSite
import com.campingweather.domain.usecase.SearchCampingSiteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HomeUiState(
    val searchQuery: String = "",
    val searchResults: List<CampingSite> = emptyList(),
    val selectedSite: CampingSite? = null,
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate = LocalDate.now().plusDays(1),
    val isSearching: Boolean = false,
    val showSearchSheet: Boolean = false,
    val showDateRangePicker: Boolean = false,
    val searchError: String? = null,
    val errorMessage: String? = null
) {
    val canProceed: Boolean get() = selectedSite != null
    val durationDays: Int get() = (endDate.toEpochDay() - startDate.toEpochDay() + 1).toInt()
    val nightsCount: Int get() = durationDays - 1
    val durationLabel: String get() = if (nightsCount > 0) "${nightsCount}박 ${durationDays}일" else "당일치기"
    val isDateRangeOutOfRange: Boolean get() = endDate.toEpochDay() - LocalDate.now().toEpochDay() > 15
    val isDateRangeOverMax: Boolean get() = durationDays > 30
}

@OptIn(FlowPreview::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val searchCampingSiteUseCase: SearchCampingSiteUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")

    init {
        _searchQuery
            .debounce(300)
            .distinctUntilChanged()
            .filter { it.length >= 2 }
            .onEach { query -> performSearch(query) }
            .launchIn(viewModelScope)
    }

    fun openSearchSheet() {
        _uiState.update { it.copy(showSearchSheet = true, searchQuery = "", searchResults = emptyList(), searchError = null) }
        _searchQuery.value = ""
    }

    fun closeSearchSheet() { _uiState.update { it.copy(showSearchSheet = false) } }

    fun openDateRangePicker() { _uiState.update { it.copy(showDateRangePicker = true) } }

    fun closeDateRangePicker() { _uiState.update { it.copy(showDateRangePicker = false) } }

    fun onDateRangeSelected(start: LocalDate, end: LocalDate) {
        _uiState.update { it.copy(startDate = start, endDate = end, showDateRangePicker = false) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchResults = if (query.length < 2) emptyList() else it.searchResults) }
        _searchQuery.value = query
    }

    fun onSiteSelected(site: CampingSite) {
        _uiState.update { it.copy(selectedSite = site, showSearchSheet = false, searchQuery = "", searchResults = emptyList()) }
    }

    fun clearSelectedSite() {
        _uiState.update { it.copy(selectedSite = null, searchQuery = "", searchResults = emptyList()) }
        _searchQuery.value = ""
    }

    fun clearError() { _uiState.update { it.copy(errorMessage = null) } }

    fun buildCampingSchedule(): CampingSchedule? {
        val state = _uiState.value
        val site  = state.selectedSite ?: return null
        return CampingSchedule(campingSite = site, startDate = state.startDate, endDate = state.endDate)
    }

    private fun performSearch(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            searchCampingSiteUseCase(query).fold(
                onSuccess = { results -> _uiState.update { it.copy(searchResults = results, isSearching = false) } },
                onFailure = { error ->
                    android.util.Log.e("HomeViewModel", "캠핑장 검색 실패", error)
                    _uiState.update { it.copy(isSearching = false, searchError = error.message ?: "검색 중 오류가 발생했습니다.") }
                }
            )
        }
    }
}
