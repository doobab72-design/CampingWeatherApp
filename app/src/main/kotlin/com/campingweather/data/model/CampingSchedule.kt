package com.campingweather.data.model

import java.time.LocalDate

/**
 * 캠핑 일정 (시작일 ~ 종료일)
 */
data class CampingSchedule(
    val campingSite: CampingSite,
    val startDate: LocalDate,
    val endDate: LocalDate
) {
    /** 전체 캠핑 일수 (당일치기=1, 1박2일=2, ...) */
    val durationDays: Int
        get() = (endDate.toEpochDay() - startDate.toEpochDay() + 1).toInt()

    /** 박수 (1박2일 → 1) */
    val nightsCount: Int
        get() = durationDays - 1

    /** "N박 M일" 또는 "당일치기" */
    val durationLabel: String
        get() = if (nightsCount > 0) "${nightsCount}박 ${durationDays}일" else "당일치기"

    /** 캠핑 기간 내 모든 날짜 리스트 */
    val dateRange: List<LocalDate>
        get() = (0 until durationDays).map { startDate.plusDays(it.toLong()) }

    /**
     * Open-Meteo 최대 예보 범위 (16일) 초과 여부
     * 종료일 기준으로 판단
     */
    val isOutOfForecastRange: Boolean
        get() = endDate.toEpochDay() - LocalDate.now().toEpochDay() > 15

    /** 최대 허용 기간(30일) 초과 여부 */
    val isOverMaxDuration: Boolean
        get() = durationDays > 30
}
