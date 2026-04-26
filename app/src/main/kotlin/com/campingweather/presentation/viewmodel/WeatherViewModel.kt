package com.campingweather.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campingweather.data.model.CampingSchedule
import com.campingweather.data.model.DailyWeatherForecast
import com.campingweather.data.model.HalfDayForecast
import com.campingweather.data.model.SkyCondition
import com.campingweather.domain.usecase.GetCampingWeatherUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

sealed class WeatherUiState {
    data object Idle    : WeatherUiState()
    data object Loading : WeatherUiState()
    data class Success(
        val schedule       : CampingSchedule,
        val dailyForecasts : List<DailyWeatherForecast>,
        val overallScore   : Int
    ) : WeatherUiState()
    data object OutOfRange : WeatherUiState()
    data class Error(val message: String) : WeatherUiState()
}

@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val getCampingWeatherUseCase: GetCampingWeatherUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Idle)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _lastUpdatedAt = MutableStateFlow("")
    val lastUpdatedAt: StateFlow<String> = _lastUpdatedAt.asStateFlow()

    private var hasLoaded = false

    fun loadWeather(schedule: CampingSchedule) {
        if (hasLoaded) return
        fetchWeather(schedule)
    }

    fun refresh(schedule: CampingSchedule) = fetchWeather(schedule)

    fun retry(schedule: CampingSchedule) = fetchWeather(schedule)

    private fun fetchWeather(schedule: CampingSchedule) {
        viewModelScope.launch {
            _uiState.update { WeatherUiState.Loading }
            try {
                when (val result = getCampingWeatherUseCase(schedule)) {
                    is GetCampingWeatherUseCase.CampingWeatherResult.Success -> {
                        hasLoaded = true
                        _lastUpdatedAt.update {
                            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                        }
                        val forecasts = result.dailyForecasts.map { day ->
                            day.copy(suitabilityScore = calculateDailyScore(day))
                        }
                        _uiState.update {
                            WeatherUiState.Success(
                                schedule       = schedule,
                                dailyForecasts = forecasts,
                                overallScore   = calculateOverallScore(forecasts)
                            )
                        }
                    }
                    is GetCampingWeatherUseCase.CampingWeatherResult.OutOfRange ->
                        _uiState.update { WeatherUiState.OutOfRange }
                    is GetCampingWeatherUseCase.CampingWeatherResult.Error ->
                        _uiState.update { WeatherUiState.Error(result.message) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("WeatherViewModel", "fetchWeather 예외", e)
                _uiState.update { WeatherUiState.Error(e.message ?: "알 수 없는 오류가 발생했습니다.") }
            }
        }
    }

    // ── 적합도 계산 (캠핑 특화 가중치) ──────────────────────────────────────
    // 강수 50% | 기온 25% | 풍속 25%

    private fun calculateDailyScore(day: DailyWeatherForecast): Int {
        val amScore = halfDayScore(day.amForecast)
        val pmScore = halfDayScore(day.pmForecast)
        return (amScore * 0.45 + pmScore * 0.55).toInt().coerceIn(0, 100)
    }

    private fun halfDayScore(half: HalfDayForecast): Int {
        val rainScore: Int = when {
            half.precipitationProbability < 10 -> 100
            half.precipitationProbability < 20 -> 85
            half.precipitationProbability < 40 -> 60
            half.precipitationProbability < 60 -> 30
            else                               -> 10
        }
        val tempScore: Int = when {
            half.temperature < -5f  -> 15
            half.temperature < 0f   -> 30
            half.temperature < 5f   -> 55
            half.temperature <= 28f -> 100
            half.temperature <= 33f -> 70
            else                    -> 40
        }
        val windScore: Int = when {
            half.windSpeed < 3f  -> 100
            half.windSpeed < 5f  -> 85
            half.windSpeed < 8f  -> 65
            half.windSpeed < 12f -> 40
            else                 -> 15
        }
        val skyBonus: Int = when (half.skyCondition) {
            SkyCondition.CLEAR         -> 5
            SkyCondition.PARTLY_CLOUDY -> 2
            else                       -> 0
        }
        return (rainScore * 0.50 + tempScore * 0.25 + windScore * 0.25 + skyBonus)
            .toInt().coerceIn(0, 100)
    }

    private fun calculateOverallScore(forecasts: List<DailyWeatherForecast>): Int {
        if (forecasts.isEmpty()) return 0
        return forecasts.map { it.suitabilityScore }.average().toInt()
    }
}
