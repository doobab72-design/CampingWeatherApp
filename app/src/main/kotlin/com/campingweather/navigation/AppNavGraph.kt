package com.campingweather.navigation

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.campingweather.presentation.ui.detail.CampingSiteDetailScreen
import com.campingweather.presentation.ui.home.HomeScreen
import com.campingweather.presentation.ui.reservation.ReservationScreen
import com.campingweather.presentation.ui.weather.WeatherScreen
import com.campingweather.presentation.viewmodel.SharedCampingViewModel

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
    // Activity 생명주기를 공유하는 SharedViewModel — 모든 화면이 같은 인스턴스 참조
    val activity = LocalContext.current as ComponentActivity
    val sharedViewModel: SharedCampingViewModel = hiltViewModel(activity)

    NavHost(
        navController    = navController,
        startDestination = Routes.HOME
    ) {
        // ── 홈 화면 ────────────────────────────────────────────────────────
        composable(Routes.HOME) {
            HomeScreen(
                sharedViewModel        = sharedViewModel,
                onNavigateToWeather    = {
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
                onBack          = { navController.popBackStack() }
            )
        }

        // ── 캠핑장 상세 화면 ───────────────────────────────────────────────
        composable(Routes.CAMPING_DETAIL) {
            CampingSiteDetailScreen(
                sharedViewModel = sharedViewModel,
                onBack          = { navController.popBackStack() },
                onConfirmSite   = {
                    // 홈 화면으로 돌아가되, 중간 스택(없으면 그냥 pop)을 제거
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
