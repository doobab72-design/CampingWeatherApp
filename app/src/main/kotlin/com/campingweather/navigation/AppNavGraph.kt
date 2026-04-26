package com.campingweather.navigation

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.campingweather.data.model.CampingSchedule
import com.campingweather.presentation.ui.detail.CampingSiteDetailScreen
import com.campingweather.presentation.ui.home.HomeScreen
import com.campingweather.presentation.ui.reservation.ReservationScreen
import com.campingweather.presentation.ui.weather.WeatherScreen
import com.campingweather.presentation.viewmodel.SharedCampingViewModel
import com.campingweather.presentation.viewmodel.WeatherViewModel

object Routes {
    const val HOME            = "home"
    const val WEATHER         = "weather"
    const val CAMPING_DETAIL  = "camping_detail"
    const val RESERVATION     = "reservation"
}

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val activity = LocalContext.current as ComponentActivity

    // Activity 생명주기 공유 ViewModel
    val sharedViewModel: SharedCampingViewModel = hiltViewModel(activity)

    // WeatherViewModel도 Activity 스코프 — HomeScreen 버튼 탭 시 즉시 prefetch 가능
    val weatherViewModel: WeatherViewModel = hiltViewModel(activity)

    NavHost(
        navController    = navController,
        startDestination = Routes.HOME
    ) {
        // ── 홈 화면 ────────────────────────────────────────────────────────
        composable(Routes.HOME) {
            HomeScreen(
                sharedViewModel        = sharedViewModel,
                onNavigateToWeather    = { schedule: CampingSchedule ->
                    sharedViewModel.setSchedule(schedule)
                    // navigate 전에 미리 네트워크 요청 시작 → 화면 전환 중에도 로딩
                    weatherViewModel.prefetchWeather(schedule)
                    navController.navigate(Routes.WEATHER)
                },
                onNavigateToSiteDetail = { site ->
                    sharedViewModel.setDetailSite(site)
                    navController.navigate(Routes.CAMPING_DETAIL)
                }
            )
        }

        // ── 날씨 화면 ──────────────────────────────────────────────────────
        composable(Routes.WEATHER) {
            WeatherScreen(
                sharedViewModel = sharedViewModel,
                viewModel       = weatherViewModel,   // Activity-scope 인스턴스 전달
                onBack          = { navController.popBackStack() }
            )
        }

        // ── 캠핑장 상세 화면 ───────────────────────────────────────────────
        composable(Routes.CAMPING_DETAIL) {
            CampingSiteDetailScreen(
                sharedViewModel = sharedViewModel,
                onBack          = { navController.popBackStack() },
                onConfirmSite   = {
                    navController.popBackStack(Routes.HOME, inclusive = false)
                },
                onReserve       = {
                    navController.navigate(Routes.RESERVATION)
                }
            )
        }

        // ── 예약 화면 ──────────────────────────────────────────────────────
        composable(Routes.RESERVATION) {
            ReservationScreen(
                sharedViewModel = sharedViewModel,
                onBack          = { navController.popBackStack() }
            )
        }
    }
}
