package com.campingweather.data.model

import java.time.LocalDate

// ── 하늘 상태 ──────────────────────────────────────────────────────────────────
enum class SkyCondition(val label: String) {
    CLEAR("맑음"),
    PARTLY_CLOUDY("구름조금"),
    CLOUDY("흐림"),
    RAIN("비"),
    SNOW("눈"),
    RAIN_SNOW("비/눈");

    /** 캠핑 적합 우선순위 (높을수록 좋음) */
    val priority: Int get() = when (this) {
        CLEAR         -> 6
        PARTLY_CLOUDY -> 5
        CLOUDY        -> 4
        RAIN_SNOW     -> 3
        SNOW          -> 2
        RAIN          -> 1
    }
}

// ── 강수 형태 ──────────────────────────────────────────────────────────────────
enum class PrecipitationType(val label: String) {
    NONE("없음"),
    RAIN("비"),
    RAIN_SNOW("비/눈"),
    SNOW("눈"),
    SHOWER("소나기")
}

// ── 오전 또는 오후 반일 날씨 요약 ─────────────────────────────────────────────
data class HalfDayForecast(
    val skyCondition: SkyCondition,
    val temperature: Float,                  // 평균 기온 (°C)
    val precipitationProbability: Int,       // 최대 강수확률 (%)
    val windSpeed: Float,                    // 최대 풍속 (m/s)
    val humidity: Int                        // 평균 습도 (%)
)

// ── 일별 날씨 예보 (캠핑 메인 모델) ──────────────────────────────────────────
data class DailyWeatherForecast(
    val date: LocalDate,
    val amForecast: HalfDayForecast,         // 오전 06~11시 집계
    val pmForecast: HalfDayForecast,         // 오후 12~17시 집계
    val minTemp: Float,                      // 일 최저기온
    val maxTemp: Float,                      // 일 최고기온
    val suitabilityScore: Int = 0            // 일별 캠핑 적합도 0~100
)

// ── 시간별 예보 (Repository 내부 파싱용) ──────────────────────────────────────
data class HourlyForecast(
    val hour: Int,                           // 0~23
    val temperature: Float,
    val precipitationProbability: Int,
    val windSpeed: Float,
    val windDirection: Int,
    val humidity: Int,
    val skyCondition: SkyCondition,
    val precipitationType: PrecipitationType = PrecipitationType.NONE
)
