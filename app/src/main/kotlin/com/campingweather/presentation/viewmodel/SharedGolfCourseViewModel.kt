package com.campingweather.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.campingweather.data.model.CampingSchedule
import com.campingweather.data.model.CampingSite
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Activity 생명주기 공유 ViewModel
 * HomeScreen ↔ WeatherScreen ↔ DetailScreen ↔ ReservationScreen 간 데이터 전달
 */
@HiltViewModel
class SharedCampingViewModel @Inject constructor() : ViewModel() {

    // ── 캠핑 일정 (HomeScreen → WeatherScreen) ────────────────────────────────
    private val _schedule = MutableStateFlow<CampingSchedule?>(null)
    val schedule: StateFlow<CampingSchedule?> = _schedule.asStateFlow()

    fun setSchedule(schedule: CampingSchedule) { _schedule.value = schedule }
    fun clearSchedule() { _schedule.value = null }

    // ── 상세 화면용 캠핑장 (SearchSheet → DetailScreen) ───────────────────────
    private val _detailSite = MutableStateFlow<CampingSite?>(null)
    val detailSite: StateFlow<CampingSite?> = _detailSite.asStateFlow()

    fun setDetailSite(site: CampingSite) { _detailSite.value = site }
    fun clearDetailSite() { _detailSite.value = null }

    // ── DetailScreen에서 홈으로 캠핑장 확정 전달 ────────────────────────────────
    private val _confirmedSite = MutableStateFlow<CampingSite?>(null)
    val confirmedSite: StateFlow<CampingSite?> = _confirmedSite.asStateFlow()

    fun confirmSite(site: CampingSite) { _confirmedSite.value = site }
    fun clearConfirmedSite() { _confirmedSite.value = null }

    // ── 예약 화면용 URL (DetailScreen → ReservationScreen) ────────────────────
    private val _reservationUrl = MutableStateFlow<String?>(null)
    val reservationUrl: StateFlow<String?> = _reservationUrl.asStateFlow()

    fun setReservationUrl(url: String) { _reservationUrl.value = url }
    fun clearReservationUrl() { _reservationUrl.value = null }
}
