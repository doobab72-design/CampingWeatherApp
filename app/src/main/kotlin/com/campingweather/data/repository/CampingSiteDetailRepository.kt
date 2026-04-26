package com.campingweather.data.repository

import android.util.Log
import com.campingweather.BuildConfig
import com.campingweather.data.api.GooglePlacesDetailApiService
import com.campingweather.data.model.CampingReview
import com.campingweather.data.model.CampingSite
import com.campingweather.data.model.CampingSiteDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CampingSiteDetailRepository @Inject constructor(
    private val placesDetailApi: GooglePlacesDetailApiService
) {
    companion object {
        private const val TAG = "CampingSiteDetailRepo"
    }

    /**
     * 캠핑장 상세 정보 조회 (Google Places Detail API)
     * - 평점, 리뷰(최대 5개), 사진 목록, 홈페이지, 전화번호
     */
    suspend fun getCampingSiteDetail(site: CampingSite): Result<CampingSiteDetail> =
        withContext(Dispatchers.IO) {
            runCatching {
                Log.d(TAG, "상세 조회: ${site.name} (${site.id})")

                val response = placesDetailApi.getPlaceDetail(
                    placeId = site.id,
                    apiKey  = BuildConfig.GOOGLE_PLACES_API_KEY
                )

                val reviews = response.reviews?.mapNotNull { review ->
                    val text = review.originalText?.text ?: return@mapNotNull null
                    CampingReview(
                        authorName   = review.authorAttribution?.displayName ?: "익명",
                        authorPhotoUrl = review.authorAttribution?.photoUri ?: "",
                        rating       = review.rating ?: 3,
                        text         = text,
                        relativeTime = review.relativePublishTimeDescription ?: ""
                    )
                } ?: emptyList()

                val photoNames = response.photos?.map { it.name } ?: emptyList()
                Log.d(TAG, "사진: ${photoNames.size}개, 리뷰: ${reviews.size}개")

                CampingSiteDetail(
                    site         = site.copy(
                        rating      = response.rating?.toFloat() ?: site.rating,
                        websiteUrl  = response.websiteUri ?: site.websiteUrl,
                        phoneNumber = response.internationalPhoneNumber ?: site.phoneNumber
                    ),
                    rating       = response.rating?.toFloat() ?: site.rating,
                    ratingCount  = response.userRatingCount ?: 0,
                    photoNames   = photoNames,
                    reviews      = reviews,
                    websiteUrl   = response.websiteUri ?: site.websiteUrl,
                    phoneNumber  = response.internationalPhoneNumber ?: site.phoneNumber
                )
            }
        }

    /**
     * 사진 URL 조회
     * photoName: "places/{id}/photos/{photoId}"
     */
    suspend fun getPhotoUrl(photoName: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                placesDetailApi.getPhotoMedia(
                    photoName = photoName,
                    apiKey    = BuildConfig.GOOGLE_PLACES_API_KEY
                ).photoUri
            }.getOrNull()
        }
}
