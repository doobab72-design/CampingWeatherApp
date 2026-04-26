package com.campingweather.domain.usecase

import com.campingweather.data.model.CampingSchedule
import com.campingweather.data.model.DailyWeatherForecast
import com.campingweather.data.repository.WeatherRepository
import javax.inject.Inject

/**
 * 캠핑 기간 전체 날씨를 조회하는 유스케이스
 * Open-Meteo 단일 API (최대 16일) — 단기/중기 구분 없음
 */
class GetCampingWeatherUseCase @Inject constructor(
    private val weatherRepository: WeatherRepository
) {
    sealed class CampingWeatherResult {
        data class Success(
            val dailyForecasts: List<DailyWeatherForecast>
        ) : CampingWeatherResult()

        data object OutOfRange : CampingWeatherResult()

        data class Error(val message: String) : CampingWeatherResult()
    }

    /** 앱 시작 시 TCP 연결 사전 수립 */
    suspend fun warmupConnection() = weatherRepository.warmupConnection()

    suspend operator fun invoke(schedule: CampingSchedule): CampingWeatherResult {
        if (schedule.isOutOfForecastRange) return CampingWeatherResult.OutOfRange

        return weatherRepository.getCampingWeather(
            latitude  = schedule.campingSite.latitude,
            longitude = schedule.campingSite.longitude,
            startDate = schedule.startDate,
            endDate   = schedule.endDate
        ).fold(
            onSuccess = { CampingWeatherResult.Success(it) },
            onFailure = {
                CampingWeatherResult.Error(it.message ?: "날씨 정보를 불러올 수 없습니다.")
            }
        )
    }
}
