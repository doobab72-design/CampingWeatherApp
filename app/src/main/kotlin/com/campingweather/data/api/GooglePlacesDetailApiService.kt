package com.campingweather.data.api

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Google Places API (New) — Place Details
 * 캠핑장 상세정보: 사진, 리뷰, 평점, 홈페이지, 전화번호
 */
interface GooglePlacesDetailApiService {

    /** 장소 상세 정보 조회 */
    @GET("/v1/places/{placeId}")
    @Headers("X-Goog-FieldMask: id,displayName,rating,userRatingCount,photos,reviews,websiteUri,internationalPhoneNumber,formattedAddress")
    suspend fun getPlaceDetail(
        @Path("placeId") placeId: String,
        @Header("X-Goog-Api-Key") apiKey: String,
        @Query("languageCode") languageCode: String = "ko"
    ): PlaceDetailResponse

    /**
     * 장소 사진 미디어 조회
     * photoName: "places/{placeId}/photos/{photoId}"
     */
    @GET("/v1/{photoName}/media")
    suspend fun getPhotoMedia(
        @Path("photoName", encoded = true) photoName: String,
        @Header("X-Goog-Api-Key") apiKey: String,
        @Query("maxWidthPx") maxWidthPx: Int = 800,
        @Query("skipHttpRedirect") skipHttpRedirect: Boolean = true
    ): PhotoMediaResponse
}

// ── Response DTOs ───────────────────────────────────────────────────────────

data class PlaceDetailResponse(
    val id: String? = null,
    val displayName: DisplayName? = null,
    val rating: Double? = null,
    val userRatingCount: Int? = null,
    val photos: List<PlacePhoto>? = null,
    val reviews: List<PlaceReview>? = null,
    val websiteUri: String? = null,
    val internationalPhoneNumber: String? = null,
    val formattedAddress: String? = null
)

data class PlacePhoto(
    val name: String,                   // "places/{id}/photos/{photoId}"
    val widthPx: Int? = null,
    val heightPx: Int? = null
)

data class PlaceReview(
    val name: String? = null,
    val rating: Int? = null,
    val originalText: ReviewText? = null,
    val relativePublishTimeDescription: String? = null,
    val authorAttribution: AuthorAttribution? = null
)

data class ReviewText(
    val text: String? = null,
    val languageCode: String? = null
)

data class AuthorAttribution(
    val displayName: String? = null,
    val uri: String? = null,
    val photoUri: String? = null
)

data class PhotoMediaResponse(
    val name: String? = null,
    val photoUri: String? = null        // 실제 이미지 URL
)
