package com.campingweather.presentation.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.campingweather.data.model.CampingSite
import com.campingweather.presentation.ui.components.CampingSiteSearchSheet
import com.campingweather.presentation.viewmodel.HomeViewModel
import com.campingweather.presentation.viewmodel.SharedCampingViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ── 디자인 상수 ─────────────────────────────────────────────────────────────
private val ForestDark   = Color(0xFF1B5E20)
private val ForestMid    = Color(0xFF2E7D32)
private val ForestLight  = Color(0xFF388E3C)
private val EarthBrown   = Color(0xFF5D4037)
private val HeroGradient = Brush.linearGradient(listOf(ForestDark, ForestMid, EarthBrown))
private val BtnGradient  = Brush.horizontalGradient(listOf(ForestDark, ForestLight))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    sharedViewModel: SharedCampingViewModel,
    onNavigateToWeather: (com.campingweather.data.model.CampingSchedule) -> Unit,
    onNavigateToSiteDetail: (CampingSite) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState       by viewModel.uiState.collectAsState()
    val confirmedSite by sharedViewModel.confirmedSite.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // DetailScreen에서 캠핑장이 확정되면 HomeViewModel에 반영
    LaunchedEffect(confirmedSite) {
        confirmedSite?.let {
            viewModel.onSiteSelected(it)
            sharedViewModel.clearConfirmedSite()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    // ── 날짜 범위 선택 다이얼로그 ────────────────────────────────────────────
    if (uiState.showDateRangePicker) {
        val today      = LocalDate.now()
        val todayMs    = today.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val startMs    = uiState.startDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val endMs      = uiState.endDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()

        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = startMs,
            initialSelectedEndDateMillis   = endMs,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= todayMs
            }
        )

        DatePickerDialog(
            onDismissRequest = viewModel::closeDateRangePicker,
            confirmButton = {
                TextButton(onClick = {
                    val start = rangeState.selectedStartDateMillis?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                    }
                    val end = rangeState.selectedEndDateMillis?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                    }
                    if (start != null && end != null) {
                        viewModel.onDateRangeSelected(start, end)
                    } else {
                        viewModel.closeDateRangePicker()
                    }
                }) { Text("확인") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeDateRangePicker) { Text("취소") }
            }
        ) {
            DateRangePicker(
                state          = rangeState,
                title          = {
                    Text(
                        "캠핑 기간 선택 (최대 30일)",
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                headline       = null,
                showModeToggle = false,
                modifier       = Modifier.height(500.dp)
            )
        }
    }

    // ── 캠핑장 검색 BottomSheet ──────────────────────────────────────────────
    if (uiState.showSearchSheet) {
        CampingSiteSearchSheet(
            query          = uiState.searchQuery,
            results        = uiState.searchResults,
            isSearching    = uiState.isSearching,
            searchError    = uiState.searchError,
            onQueryChanged = viewModel::onSearchQueryChanged,
            onSiteSelected = { site ->
                viewModel.closeSearchSheet()
                sharedViewModel.setDetailSite(site)
                onNavigateToSiteDetail(site)
            },
            onDismiss      = viewModel::closeSearchSheet
        )
    }

    // ── 루트 레이아웃 ────────────────────────────────────────────────────────
    Box(modifier = Modifier.fillMaxSize()) {

        Column(modifier = Modifier.fillMaxSize()) {

            // ── 히어로 영역 ─────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(HeroGradient)
            ) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 40.dp, y = (-30).dp)
                        .background(
                            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)),
                            CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .align(Alignment.BottomStart)
                        .offset(x = (-20).dp, y = 30.dp)
                        .background(
                            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)),
                            CircleShape
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Forest,
                            contentDescription = null,
                            tint   = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "캠핑 날씨",
                            color      = Color.White,
                            fontSize   = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy년 MM월 dd일 (E)")),
                        color    = Color.White.copy(alpha = 0.80f),
                        fontSize = 13.sp
                    )
                }
            }

            // ── 바디 카드 ─────────────────────────────────────────────────
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .offset(y = (-24).dp),
                shape  = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color  = MaterialTheme.colorScheme.background,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 24.dp, start = 20.dp, end = 20.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    // ── 캠핑장 선택 ─────────────────────────────────────────
                    FormSectionLabel("캠핑장")
                    val site = uiState.selectedSite

                    if (site == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                .clickable { viewModel.openSearchSheet() }
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(ForestDark.copy(alpha = 0.10f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, tint = ForestDark, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "캠핑장 검색",
                                    style      = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color      = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "탭하여 캠핑장을 검색하세요",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(12.dp),
                            colors   = CardDefaults.cardColors(containerColor = ForestDark.copy(alpha = 0.08f)),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(ForestDark, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Forest, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text       = site.name,
                                        style      = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color      = ForestDark
                                    )
                                    if (site.address.isNotEmpty()) {
                                        Text(
                                            text  = site.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (site.rating > 0f) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(13.dp))
                                            Spacer(Modifier.width(2.dp))
                                            Text("%.1f".format(site.rating), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                IconButton(onClick = { viewModel.openSearchSheet() }) {
                                    Icon(Icons.Default.Edit, contentDescription = "캠핑장 변경", tint = ForestDark, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // ── 캠핑 기간 ────────────────────────────────────────────
                    FormSectionLabel("캠핑 기간")
                    Card(
                        modifier  = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.openDateRangePicker() },
                        shape     = RoundedCornerShape(12.dp),
                        colors    = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(ForestDark.copy(alpha = 0.10f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = ForestDark, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            val dateFmt = DateTimeFormatter.ofPattern("MM/dd (E)")
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${uiState.startDate.format(dateFmt)}  →  ${uiState.endDate.format(dateFmt)}",
                                    style      = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color      = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    uiState.durationLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (uiState.isDateRangeOverMax) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Default.Edit, contentDescription = "기간 변경", tint = ForestDark, modifier = Modifier.size(18.dp))
                        }
                    }

                    // ── 경고 메시지 ──────────────────────────────────────────
                    if (uiState.isDateRangeOutOfRange) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFFF3E0)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFF57C00), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "예보는 오늘부터 15일 이내만 제공됩니다",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFF57C00)
                                )
                            }
                        }
                    }

                    if (uiState.isDateRangeOverMax) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "캠핑 기간은 최대 30일까지 선택할 수 있습니다",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // ── 날씨 확인 CTA 버튼 ────────────────────────────────────
                    val canGo = uiState.canProceed && !uiState.isDateRangeOverMax
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .then(
                                if (canGo) Modifier.background(BtnGradient)
                                else       Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            .clickable(enabled = canGo) {
                                val schedule = viewModel.buildCampingSchedule() ?: return@clickable
                                onNavigateToWeather(schedule)   // schedule을 콜백으로 전달
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment    = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.WbSunny,
                                contentDescription = null,
                                tint     = if (canGo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "날씨 확인하기",
                                color      = if (canGo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize   = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier  = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun FormSectionLabel(text: String) {
    Text(
        text       = text,
        style      = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color      = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.5.sp
    )
}
