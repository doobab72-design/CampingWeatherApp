package com.campingweather.presentation.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.campingweather.BuildConfig
import com.campingweather.data.model.CampingReview
import com.campingweather.data.model.CampingSite
import com.campingweather.data.model.CampingSiteDetail
import com.campingweather.presentation.viewmodel.CampingSiteDetailViewModel
import com.campingweather.presentation.viewmodel.DetailUiState
import com.campingweather.presentation.viewmodel.SharedCampingViewModel

private val ForestDark = Color(0xFF1B5E20)

@Composable
fun CampingSiteDetailScreen(
    sharedViewModel : SharedCampingViewModel,
    onBack          : () -> Unit,
    onConfirmSite   : () -> Unit,
    onReserve       : (String) -> Unit,
    viewModel       : CampingSiteDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val site    by sharedViewModel.detailSite.collectAsState()

    // 진입 시 상세 정보 로드
    LaunchedEffect(site) {
        site?.let { viewModel.loadDetail(it) }
    }

    when (val state = uiState) {
        DetailUiState.Idle,
        DetailUiState.Loading -> LoadingContent(onBack)

        is DetailUiState.Success ->
            DetailContent(
                detail        = state.detail,
                onBack        = onBack,
                onConfirmSite = {
                    sharedViewModel.confirmSite(state.detail.site)
                    onConfirmSite()
                },
                onReserve     = {
                    val url = state.detail.websiteUrl.ifEmpty {
                        "https://www.gocamping.or.kr/search?q=${android.net.Uri.encode(state.detail.site.name)}"
                    }
                    sharedViewModel.setReservationUrl(url)
                    onReserve(url)
                }
            )

        is DetailUiState.Error ->
            ErrorContent(
                message = state.message,
                site    = site,
                onBack  = onBack,
                onRetry = { site?.let { viewModel.loadDetail(it) } }
            )
    }
}

// ── 로딩 ─────────────────────────────────────────────────────────────────────
@Composable
private fun LoadingContent(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(ForestDark, Color(0xFF1565C0))))
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(12.dp).align(Alignment.TopStart)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
            Spacer(Modifier.height(16.dp))
            Text("캠핑장 정보 불러오는 중…", color = Color.White, fontSize = 15.sp)
        }
    }
}

// ── 상세 정보 화면 ─────────────────────────────────────────────────────────
@Composable
private fun DetailContent(
    detail        : CampingSiteDetail,
    onBack        : () -> Unit,
    onConfirmSite : () -> Unit,
    onReserve     : () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 80.dp)  // 버튼 영역 여백
        ) {
            // ── 사진 슬라이더 ─────────────────────────────────────────────
            item {
                if (detail.photoNames.isNotEmpty()) {
                    LazyRow(
                        modifier            = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        items(detail.photoNames.take(6)) { photoName ->
                            val photoUrl = "https://places.googleapis.com/v1/$photoName/media" +
                                    "?maxWidthPx=800&key=${BuildConfig.GOOGLE_PLACES_API_KEY}"
                            AsyncImage(
                                model              = photoUrl,
                                contentDescription = "캠핑장 사진",
                                contentScale       = ContentScale.Crop,
                                modifier           = Modifier
                                    .width(300.dp)
                                    .fillParentMaxHeight()
                            )
                        }
                    }
                } else {
                    // 사진 없을 때 플레이스홀더
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(Brush.linearGradient(listOf(ForestDark, Color(0xFF388E3C)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Forest, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("사진 없음", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
                        }
                    }
                }

                // 상단 뒤로가기 버튼 (사진 위에 오버레이)
            }

            // 뒤로가기 오버레이 버튼
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    IconButton(
                        onClick  = onBack,
                        modifier = Modifier
                            .padding(4.dp)
                            .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = Color.White)
                    }
                }
            }

            // ── 기본 정보 ─────────────────────────────────────────────────
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text       = detail.site.name,
                        fontSize   = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color      = MaterialTheme.colorScheme.onSurface
                    )

                    if (detail.rating > 0f) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(5) { i ->
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint     = if (i < detail.rating.toInt()) Color(0xFFFFC107) else Color(0xFFE0E0E0),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "%.1f".format(detail.rating),
                                fontSize   = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color      = Color(0xFFE65100)
                            )
                            if (detail.ratingCount > 0) {
                                Text(
                                    "  (${detail.ratingCount}개 리뷰)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (detail.site.address.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Place, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                detail.site.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (detail.phoneNumber.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Phone, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                detail.phoneNumber,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // ── 리뷰 섹션 ─────────────────────────────────────────────────
            if (detail.reviews.isNotEmpty()) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "방문자 리뷰",
                        fontSize   = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier   = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                }

                items(detail.reviews.take(5)) { review ->
                    ReviewCard(review = review, modifier = Modifier.padding(horizontal = 20.dp))
                    Spacer(Modifier.height(10.dp))
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }

        // ── 하단 고정 버튼 행 ────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick  = onConfirmSite,
                modifier = Modifier.weight(1f),
                shape    = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Forest, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("이 캠핑장 선택", fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick  = onReserve,
                modifier = Modifier.weight(1f),
                shape    = RoundedCornerShape(12.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ForestDark)
            ) {
                Text("예약하기", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ── 리뷰 카드 ─────────────────────────────────────────────────────────────
@Composable
private fun ReviewCard(
    review   : CampingReview,
    modifier : Modifier = Modifier
) {
    Card(
        modifier  = modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(ForestDark.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (review.authorPhotoUrl.isNotEmpty()) {
                            AsyncImage(
                                model              = review.authorPhotoUrl,
                                contentDescription = null,
                                contentScale       = ContentScale.Crop,
                                modifier           = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Text(
                                review.authorName.take(1),
                                fontSize   = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color      = ForestDark
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(review.authorName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text(review.relativeTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row {
                    repeat(review.rating) {
                        Icon(Icons.Default.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(14.dp))
                    }
                }
            }

            if (review.text.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text     = review.text,
                    style    = MaterialTheme.typography.bodySmall,
                    color    = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ── 오류 ─────────────────────────────────────────────────────────────────────
@Composable
private fun ErrorContent(
    message : String,
    site    : CampingSite?,
    onBack  : () -> Unit,
    onRetry : () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF1B5E20), Color(0xFF1565C0))))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.Start).padding(bottom = 32.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = Color.White)
        }
        Icon(Icons.Default.BrokenImage, null, modifier = Modifier.size(72.dp), tint = Color.White.copy(alpha = 0.80f))
        Spacer(Modifier.height(16.dp))
        Text(
            text       = site?.name ?: "캠핑장 정보 없음",
            fontSize   = 20.sp,
            fontWeight = FontWeight.Bold,
            color      = Color.White,
            textAlign  = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = Color.White.copy(alpha = 0.75f))
        Spacer(Modifier.height(28.dp))
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = Color.White)) {
            Icon(Icons.Default.Refresh, null, tint = Color(0xFF1B5E20))
            Spacer(Modifier.width(6.dp))
            Text("다시 시도", color = Color(0xFF1B5E20), fontWeight = FontWeight.Bold)
        }
    }
}
