package com.campingweather.data.model

/**
 * 캠핑장 상세 정보 (Google Places Detail API)
 */
data class CampingSiteDetail(
    val site: CampingSite,
    val rating: Float = 0f,
    val ratingCount: Int = 0,
    val photoNames: List<String> = emptyList(),  // Places API photo resource names
    val reviews: List<CampingReview> = emptyList(),
    val websiteUrl: String = "",
    val phoneNumber: String = ""
)

/**
 * 캠핑장 리뷰 (Google Places Reviews)
 */
data class CampingReview(
    val authorName: String,
    val authorPhotoUrl: String = "",
    val rating: Int,                    // 1~5
    val text: String,
    val relativeTime: String            // "3개월 전", "1주일 전" 등
)
