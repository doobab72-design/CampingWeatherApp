package com.campingweather.presentation.ui.reservation

import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import com.campingweather.presentation.viewmodel.SharedCampingViewModel

private val ForestDark = Color(0xFF1B5E20)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReservationScreen(
    sharedViewModel : SharedCampingViewModel,
    onBack          : () -> Unit
) {
    val url by sharedViewModel.reservationUrl.collectAsState()
    val loadUrl = url ?: "https://www.gocamping.or.kr"

    var pageTitle      by remember { mutableStateOf("예약") }
    var loadingProgress by remember { mutableIntStateOf(0) }
    var isLoading      by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        // 상단 앱바
        TopAppBar(
            title = {
                Text(
                    text     = pageTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = ForestDark,
                titleContentColor      = Color.White,
                navigationIconContentColor = Color.White
            )
        )

        // 로딩 프로그레스바
        if (isLoading) {
            LinearProgressIndicator(
                progress  = { loadingProgress / 100f },
                modifier  = Modifier.fillMaxWidth(),
                color     = ForestDark,
                trackColor = Color.Transparent
            )
        }

        // WebView
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.apply {
                            javaScriptEnabled    = true
                            domStorageEnabled    = true
                            useWideViewPort      = true
                            loadWithOverviewMode = true
                            setSupportZoom(true)
                            builtInZoomControls  = true
                            displayZoomControls  = false
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean = false   // 앱 내에서 모든 URL 처리

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadingProgress = newProgress
                                if (newProgress >= 100) isLoading = false
                            }
                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                pageTitle = title?.takeIf { it.isNotBlank() } ?: "예약"
                            }
                        }
                        loadUrl(loadUrl)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (isLoading && loadingProgress == 0) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color    = ForestDark
                )
            }
        }
    }
}
