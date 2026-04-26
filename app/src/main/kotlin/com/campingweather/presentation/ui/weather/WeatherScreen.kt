package com.campingweather.presentation.ui.weather

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.campingweather.data.model.CampingSchedule
import com.campingweather.data.model.DailyWeatherForecast
import com.campingweather.data.model.HalfDayForecast
import com.campingweather.data.model.SkyCondition
import com.campingweather.presentation.viewmodel.SharedCampingViewModel
import com.campingweather.presentation.viewmodel.WeatherUiState
import com.campingweather.presentation.viewmodel.WeatherViewModel
import java.time.format.DateTimeFormatter

// ── 하늘상태 → 이모지 / 배경 ──────────────────────────────────────────────
private fun SkyCondition.toEmoji(): String = when (this) {
    SkyCondition.CLEAR         -> "☀️"
    SkyCondition.PARTLY_CLOUDY -> "⛅"
    SkyCondition.CLOUDY        -> "☁️"
    SkyCondition.RAIN          -> "🌧️"
    SkyCondition.SNOW          -> "❄️"
    SkyCondition.RAIN_SNOW     -> "🌨️"
}

private fun overallGradient(forecasts: List<DailyWeatherForecast>): Brush {
    val dominant = forecasts.flatMap { listOf(it.amForecast.skyCondition, it.pmForecast.skyCondition) }
        .groupBy { it }.maxByOrNull { it.value.size }?.key ?: SkyCondition.CLEAR
    return Brush.linearGradient(
        when (dominant) {
            SkyCondition.CLEAR         -> listOf(Color(0xFF1B5E20), Color(0xFF2E7D32), Color(0xFF1565C0))
            SkyCondition.PARTLY_CLOUDY -> listOf(Color(0xFF2E7D32), Color(0xFF0288D1), Color(0xFF546E7A))
            SkyCondition.CLOUDY        -> listOf(Color(0xFF546E7A), Color(0xFF455A64), Color(0xFF37474F))
            SkyCondition.RAIN          -> listOf(Color(0xFF1A237E), Color(0xFF1565C0), Color(0xFF0D47A1))
            SkyCondition.SNOW          -> listOf(Color(0xFF90CAF9), Color(0xFF5C8FD6), Color(0xFF1565C0))
            SkyCondition.RAIN_SNOW     -> listOf(Color(0xFF1565C0), Color(0xFF7986CB), Color(0xFF3949AB))
        }
    )
}

private fun scoreColor(score: Int): Color = when {
    score >= 80 -> Color(0xFF1B5E20)
    score >= 65 -> Color(0xFF388E3C)
    score >= 50 -> Color(0xFF1565C0)
    score >= 35 -> Color(0xFFE65100)
    else        -> Color(0xFFC62828)
}

private fun scoreLabel(score: Int): String = when {
    score >= 80 -> "최적의 캠핑 날씨 ⛺"
    score >= 65 -> "좋은 날씨 😊"
    score >= 50 -> "무난한 날씨 🙂"
    score >= 35 -> "주의 필요 😐"
    else        -> "캠핑 어려움 😟"
}

// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun WeatherScreen(
    sharedViewModel : SharedCampingViewModel,
    onBack          : () -> Unit,
    viewModel       : WeatherViewModel = hiltViewModel()
) {
    val uiState       by viewModel.uiState.collectAsState()
    val schedule      by sharedViewModel.schedule.collectAsState()
    val lastUpdatedAt by viewModel.lastUpdatedAt.collectAsState()

    LaunchedEffect(schedule) {
        schedule?.let { viewModel.loadWeather(it) }
    }

    val onRefresh: () -> Unit = { schedule?.let { viewModel.refresh(it) } }

    when (val state = uiState) {
        WeatherUiState.Idle,
        WeatherUiState.Loading ->
            LoadingOverlay(onBack)

        is WeatherUiState.Success ->
            CampingWeatherContent(
                schedule      = state.schedule,
                dailyForecasts = state.dailyForecasts,
                overallScore  = state.overallScore,
                lastUpdatedAt = lastUpdatedAt,
                onBack        = onBack,
                onRefresh     = onRefresh
            )

        WeatherUiState.OutOfRange ->
            OutOfRangeContent(onBack)

        is WeatherUiState.Error ->
            ErrorContent(message = state.message, onBack = onBack, onRetry = onRefresh)
    }
}

// ── 로딩 ─────────────────────────────────────────────────────────────────────
@Composable
private fun LoadingOverlay(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF1B5E20), Color(0xFF1565C0))))
    ) {
        IconButton(
            onClick  = onBack,
            modifier = Modifier
                .padding(12.dp)
                .align(Alignment.TopStart)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
            Spacer(Modifier.height(16.dp))
            Text("날씨 불러오는 중…", color = Color.White, fontSize = 15.sp)
        }
    }
}

// ── 메인 날씨 화면 ─────────────────────────────────────────────────────────
@Composable
private fun CampingWeatherContent(
    schedule       : CampingSchedule,
    dailyForecasts : List<DailyWeatherForecast>,
    overallScore   : Int,
    lastUpdatedAt  : String,
    onBack         : () -> Unit,
    onRefresh      : () -> Unit
) {
    val gradient = overallGradient(dailyForecasts)
    val dateFmt  = DateTimeFormatter.ofPattern("MM/dd")

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {

            // ── 히어로 영역 ──────────────────────────────────────────────
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .background(gradient)
                ) {
                    // 장식 원
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = 60.dp, y = (-50).dp)
                            .background(
                                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)),
                                CircleShape
                            )
                    )

                    // 상단 바
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = Color.White)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (lastUpdatedAt.isNotEmpty()) {
                                Text(
                                    "업데이트: $lastUpdatedAt",
                                    color    = Color.White.copy(alpha = 0.70f),
                                    fontSize = 11.sp
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            IconButton(onClick = onRefresh) {
                                Icon(Icons.Default.Refresh, "새로고침", tint = Color.White)
                            }
                        }
                    }

                    // 히어로 텍스트
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("⛺", fontSize = 52.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            schedule.campingSite.name,
                            color      = Color.White,
                            fontSize   = 22.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign  = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${schedule.startDate.format(dateFmt)} ~ ${schedule.endDate.format(dateFmt)}  ·  ${schedule.durationLabel}",
                            color    = Color.White.copy(alpha = 0.80f),
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // ── 바디 (둥근 상단 카드) ────────────────────────────────────
            item {
                Surface(
                    modifier        = Modifier
                        .fillMaxWidth()
                        .offset(y = (-24).dp),
                    shape           = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color           = MaterialTheme.colorScheme.background,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp, start = 20.dp, end = 20.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // 배지
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF1B5E20).copy(alpha = 0.10f)
                        ) {
                            Text(
                                "🏕 ${schedule.durationLabel} 캠핑 예보",
                                modifier   = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                fontSize   = 12.sp,
                                color      = Color(0xFF1B5E20),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // 전체 적합도
                        OverallScoreCard(score = overallScore)

                        // 섹션 타이틀
                        SectionTitle("📅 날짜별 날씨")
                    }
                }
            }

            // ── 날짜별 카드 ──────────────────────────────────────────────
            items(
                items = dailyForecasts,
                key   = { it.date.toString() }
            ) { day ->
                DayWeatherCard(
                    day      = day,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .offset(y = (-24).dp)
                )
                Spacer(Modifier.height(0.dp))
            }

            // 하단 여백
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

// ── 일별 날씨 카드 ─────────────────────────────────────────────────────────
@Composable
private fun DayWeatherCard(
    day      : DailyWeatherForecast,
    modifier : Modifier = Modifier
) {
    val dateFmt   = DateTimeFormatter.ofPattern("M월 d일 (E)")
    val scoreColor = scoreColor(day.suitabilityScore)

    Card(
        modifier  = modifier,
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 날짜 행
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(
                    text       = day.date.format(dateFmt),
                    style      = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color      = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${day.minTemp.toInt()}° / ${day.maxTemp.toInt()}°C",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = scoreColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            "${day.suitabilityScore}점",
                            modifier   = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize   = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color      = scoreColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Spacer(Modifier.height(12.dp))

            // 오전 / 오후 나란히
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HalfDayPanel(
                    label    = "오전",
                    half     = day.amForecast,
                    modifier = Modifier.weight(1f)
                )
                HalfDayPanel(
                    label    = "오후",
                    half     = day.pmForecast,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ── 오전/오후 패널 ─────────────────────────────────────────────────────────
@Composable
private fun HalfDayPanel(
    label    : String,
    half     : HalfDayForecast,
    modifier : Modifier = Modifier
) {
    val rainColor = when {
        half.precipitationProbability >= 60 -> Color(0xFF1565C0)
        half.precipitationProbability >= 40 -> Color(0xFF1976D2)
        else                                -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape    = RoundedCornerShape(12.dp),
        color    = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier            = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                label,
                style      = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color      = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(half.skyCondition.toEmoji(), fontSize = 28.sp)
            Text(
                half.skyCondition.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                "${half.temperature.toInt()}°C",
                fontSize   = 18.sp,
                fontWeight = FontWeight.Bold,
                color      = MaterialTheme.colorScheme.onSurface
            )
            // 강수확률
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.WaterDrop, null, tint = rainColor, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(2.dp))
                Text("${half.precipitationProbability}%", fontSize = 12.sp, color = rainColor)
            }
            // 풍속
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Air, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(2.dp))
                Text("${half.windSpeed}m/s", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ── 전체 캠핑 적합도 카드 ──────────────────────────────────────────────────
@Composable
private fun OverallScoreCard(score: Int) {
    val color     = scoreColor(score)
    val label     = scoreLabel(score)
    val animScore by animateFloatAsState(
        targetValue   = score / 100f,
        animationSpec = tween(900),
        label         = "score"
    )

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "⛺ 캠핑 적합도",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
                    Text(
                        "강수 50% · 기온 25% · 바람 25%",
                        fontSize = 11.sp,
                        color    = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(color.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$score", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = color)
                        Text("/ 100", fontSize = 10.sp, color = color.copy(alpha = 0.7f))
                    }
                }
            }
            LinearProgressIndicator(
                progress          = { animScore },
                modifier          = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color             = color,
                trackColor        = color.copy(alpha = 0.12f),
                strokeCap         = StrokeCap.Round
            )
        }
    }
}

// ── 섹션 타이틀 ──────────────────────────────────────────────────────────────
@Composable
private fun SectionTitle(text: String) {
    Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
}

// ── 범위 초과 ─────────────────────────────────────────────────────────────────
@Composable
private fun OutOfRangeContent(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF546E7A), Color(0xFF37474F))))
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(12.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = Color.White)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.EventBusy, null, modifier = Modifier.size(72.dp), tint = Color.White.copy(alpha = 0.80f))
            Spacer(Modifier.height(16.dp))
            Text("예보 불가", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(
                "예보는 최대 15일 이내만 제공됩니다.\n종료 날짜를 오늘부터 15일 이내로 선택해주세요.",
                style     = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color     = Color.White.copy(alpha = 0.75f)
            )
        }
    }
}

// ── 오류 ─────────────────────────────────────────────────────────────────────
@Composable
private fun ErrorContent(
    message : String,
    onBack  : () -> Unit,
    onRetry : () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF1A237E), Color(0xFF0D47A1))))
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(12.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = Color.White)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.ErrorOutline, null, modifier = Modifier.size(72.dp), tint = Color.White.copy(alpha = 0.80f))
            Spacer(Modifier.height(16.dp))
            Text("날씨 정보를 불러올 수 없습니다", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = Color.White.copy(alpha = 0.75f))
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onRetry,
                colors  = ButtonDefaults.buttonColors(containerColor = Color.White)
            ) {
                Icon(Icons.Default.Refresh, null, tint = Color(0xFF1A237E))
                Spacer(Modifier.width(6.dp))
                Text("다시 시도", color = Color(0xFF1A237E), fontWeight = FontWeight.Bold)
            }
        }
    }
}
