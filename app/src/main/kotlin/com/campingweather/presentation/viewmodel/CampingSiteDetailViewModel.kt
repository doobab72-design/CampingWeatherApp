package com.campingweather.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campingweather.data.model.CampingSite
import com.campingweather.data.model.CampingSiteDetail
import com.campingweather.domain.usecase.GetCampingSiteDetailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class DetailUiState {
    data object Idle    : DetailUiState()
    data object Loading : DetailUiState()
    data class  Success(val detail: CampingSiteDetail) : DetailUiState()
    data class  Error(val message: String) : DetailUiState()
}

@HiltViewModel
class CampingSiteDetailViewModel @Inject constructor(
    private val getCampingSiteDetailUseCase: GetCampingSiteDetailUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Idle)
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    fun loadDetail(site: CampingSite) {
        viewModelScope.launch {
            _uiState.value = DetailUiState.Loading
            try {
                getCampingSiteDetailUseCase(site).fold(
                    onSuccess = { _uiState.value = DetailUiState.Success(it) },
                    onFailure = { _uiState.value = DetailUiState.Error(it.message ?: "상세 정보를 불러올 수 없습니다.") }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("DetailViewModel", "loadDetail 예외", e)
                _uiState.value = DetailUiState.Error(e.message ?: "알 수 없는 오류가 발생했습니다.")
            }
        }
    }
}
