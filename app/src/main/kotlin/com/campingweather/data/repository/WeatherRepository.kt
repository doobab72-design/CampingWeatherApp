package com.campingweather.data.repository

import android.util.Log
import com.campingweather.data.api.OpenMeteoApiService
import com.campingweather.data.api.OpenMeteoHourly
import com.campingweather.data.model.DailyWeatherForecast
import com.campingweather.data.model.HalfDayForecast
import com.campingweather.data.model.HourlyForecast
import com.campingweather.data.model.PrecipitationType
import com.campingweather.data.model.SkyCondition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepository @Inject constructor(
    private val openMeteoApi: OpenMeteoApiService
) {
    companion object {
        private const val TAG = "WeatherRepository"

        private const val HOURLY_PARAMS =
            "temperature_2m,precipitation_probability,windspeed_10m,winddirection_10m,weathercode,relativehumidity_2m"

        // 오전 집계 시간 범위 (06~11시)
        private val AM_HOURS = 6..11
        // 오후 집계 시간 범위 (12~17시)
        private val PM_HOURS = 12..17

        // 메모리 캐시 TTL: 10분
        private const val CACHE_TTL_MS = 10 * 60 * 1000L
    }

    /** 메모리 캐시: cacheKey → (저장시각, 예보 리스트) */
    private val cache = mutableMapOf<String, Pair<Long, List<DailyWeatherForecast>>>()

    /**
     * 앱 시작 시 TCP/TLS 연결을 미리 수립 — 첫 날씨 요청을 빠르게
     * 서울 1일 예보(최소 데이터)로 소켓만 열고 응답은 무시
     */
    suspend fun warmupConnection() = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "TCP 워밍업 시작 →  api.open-meteo.com")
            val fmt  = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            val today = LocalDate.now()
            openMeteoApi.getForecast(
                latitude  = 37.5665,       // 서울 (최소 요청)
                longitude = 126.9780,
                hourly    = "temperature_2m",
                startDate = today.format(fmt),
                endDate   = today.format(fmt)
            )
            Log.d(TAG, "TCP 워밍업 완료")
        } catch (e: Exception) {
            Log.d(TAG, "TCP 워밍업 무시: ${e.message}")
        }
    }

    /**
     * 캠핑 기간 전체 날씨 조회
     * Open-Meteo hourly → 날별 오전/오후 집계 → List<DailyWeatherForecast>
     *
     * @param startDate 캠핑 시작일
     * @param endDate   캠핑 종료일 (최대 15일 후)
     */
    suspend fun getCampingWeather(
        latitude: Double,
        longitude: Double,
        startDate: LocalDate,
        endDate: LocalDate
    ): Result<List<DailyWeatherForecast>> = withContext(Dispatchers.IO) {
        runCatching {
            // ── 캐시 확인 ────────────────────────────────────────────────
            val cacheKey = "%.4f_%.4f_%s_%s".format(latitude, longitude, startDate, endDate)
            val cached   = cache[cacheKey]
            if (cached != null && System.currentTimeMillis() - cached.first < CACHE_TTL_MS) {
                Log.d(TAG, "캐시 히트: $cacheKey")
                return@runCatching cached.second
            }

            val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            Log.d(TAG, "캠핑 날씨 요청: lat=$latitude lon=$longitude $startDate ~ $endDate")

            val response = openMeteoApi.getForecast(
                latitude  = latitude,
                longitude = longitude,
                hourly    = HOURLY_PARAMS,
                timezone  = "Asia/Seoul",
                startDate = startDate.format(dateFmt),
                endDate   = endDate.plusDays(1).format(dateFmt)  // 마지막 날 PM 포함
            )

            val hourly = response.hourly ?: error("시간별 예보 데이터가 없습니다.")
            Log.d(TAG, "Open-Meteo 응답: ${hourly.time.size}개 슬롯")

            // 날짜별 hourly 데이터 그룹핑
            val byDate: Map<LocalDate, List<HourlyForecast>> =
                groupHourlyByDate(hourly)

            // 캠핑 기간 날짜 리스트
            val dateRange = generateSequence(startDate) { d ->
                d.plusDays(1).takeIf { !it.isAfter(endDate) }
            }.toList()

            dateRange.map { date ->
                val hours = byDate[date] ?: emptyList()
                buildDailyForecast(date, hours)
            }.also { result ->
                Log.d(TAG, "날씨 파싱 완료: ${result.size}일치")
                // 캐시 저장
                cache[cacheKey] = System.currentTimeMillis() to result
            }
        }
    }

    // ── 날짜별 그룹핑 ────────────────────────────────────────────────────────
    private fun groupHourlyByDate(
        hourly: OpenMeteoHourly
    ): Map<LocalDate, List<HourlyForecast>> {
        val result = mutableMapOf<LocalDate, MutableList<HourlyForecast>>()

        hourly.time.forEachIndexed { i, timeStr ->
            // "2026-04-27T07:00" 파싱
            val datePart = timeStr.substringBefore("T")
            val hourPart = timeStr.substringAfter("T").substringBefore(":").toIntOrNull() ?: return@forEachIndexed
            val date = runCatching {
                LocalDate.parse(datePart, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            }.getOrNull() ?: return@forEachIndexed

            val wmoCode = hourly.weathercode.getOrNull(i)
            result.getOrPut(date) { mutableListOf() }.add(
                HourlyForecast(
                    hour                     = hourPart,
                    temperature              = (hourly.temperature2m.getOrNull(i) ?: 0.0).toFloat(),
                    precipitationProbability = hourly.precipitationProbability.getOrNull(i) ?: 0,
                    windSpeed                = (hourly.windspeed10m.getOrNull(i) ?: 0.0).toFloat(),
                    windDirection            = hourly.winddirection10m.getOrNull(i) ?: 0,
                    humidity                 = hourly.relativehumidity2m.getOrNull(i) ?: 0,
                    skyCondition             = wmoToSkyCondition(wmoCode),
                    precipitationType        = wmoToPrecipType(wmoCode)
                )
            )
        }
        return result
    }

    // ── 일별 오전/오후 집계 ──────────────────────────────────────────────────
    private fun buildDailyForecast(
        date: LocalDate,
        hours: List<HourlyForecast>
    ): DailyWeatherForecast {
        val amHours = hours.filter { it.hour in AM_HOURS }
        val pmHours = hours.filter { it.hour in PM_HOURS }

        val allTemps = hours.map { it.temperature }
        val minTemp  = allTemps.minOrNull() ?: 0f
        val maxTemp  = allTemps.maxOrNull() ?: 0f

        return DailyWeatherForecast(
            date         = date,
            amForecast   = aggregateHalfDay(amHours),
            pmForecast   = aggregateHalfDay(pmHours),
            minTemp      = minTemp,
            maxTemp      = maxTemp
        )
    }

    /**
     * 반일(6개 시간 슬롯) 집계
     * - 기온: 평균
     * - 강수확률: 최대
     * - 풍속: 최대
     * - 습도: 평균
     * - 하늘상태: 우선순위 최저 (가장 나쁜 조건)
     */
    private fun aggregateHalfDay(hours: List<HourlyForecast>): HalfDayForecast {
        if (hours.isEmpty()) {
            return HalfDayForecast(
                skyCondition             = SkyCondition.CLEAR,
                temperature              = 0f,
                precipitationProbability = 0,
                windSpeed                = 0f,
                humidity                 = 0
            )
        }
        return HalfDayForecast(
            skyCondition             = hours.minByOrNull { it.skyCondition.priority }!!.skyCondition,
            temperature              = hours.map { it.temperature }.average().toFloat(),
            precipitationProbability = hours.maxOf { it.precipitationProbability },
            windSpeed                = hours.maxOf { it.windSpeed },
            humidity                 = hours.map { it.humidity }.average().toInt()
        )
    }

    // ── WMO 코드 변환 ────────────────────────────────────────────────────────
    private fun wmoToSkyCondition(code: Int?): SkyCondition = when (code) {
        0              -> SkyCondition.CLEAR
        1, 2           -> SkyCondition.PARTLY_CLOUDY
        3, 45, 48      -> SkyCondition.CLOUDY
        in 51..57      -> SkyCondition.RAIN
        in 61..67      -> SkyCondition.RAIN
        in 71..77      -> SkyCondition.SNOW
        in 80..82      -> SkyCondition.RAIN
        85, 86         -> SkyCondition.SNOW
        in 95..99      -> SkyCondition.RAIN
        else           -> SkyCondition.CLEAR
    }

    private fun wmoToPrecipType(code: Int?): PrecipitationType = when (code) {
        in 51..57  -> PrecipitationType.RAIN
        in 61..65  -> PrecipitationType.RAIN
        66, 67     -> PrecipitationType.RAIN_SNOW
        in 71..77  -> PrecipitationType.SNOW
        in 80..82  -> PrecipitationType.SHOWER
        85, 86     -> PrecipitationType.SNOW
        in 95..99  -> PrecipitationType.RAIN
        else       -> PrecipitationType.NONE
    }
}
