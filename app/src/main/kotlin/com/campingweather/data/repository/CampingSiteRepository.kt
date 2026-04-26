package com.campingweather.data.repository

import android.util.Log
import com.campingweather.BuildConfig
import com.campingweather.data.api.GooglePlacesApiService
import com.campingweather.data.api.PlacesTextSearchRequest
import com.campingweather.data.database.CampingSiteDao
import com.campingweather.data.model.CampingSite
import com.campingweather.util.ApiKeyValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CampingSiteRepository @Inject constructor(
    private val placesApi: GooglePlacesApiService,
    private val dao: CampingSiteDao
) {
    companion object {
        private const val TAG = "CampingSiteRepo"
        private const val CACHE_TTL_MS = 7 * 24 * 60 * 60 * 1000L  // 7일
    }

    /**
     * 캠핑장 검색
     * 1. Room DB 캐시 (7일 TTL)
     * 2. Google Places API (New) — searchText
     */
    suspend fun searchCampingSites(keyword: String): Result<List<CampingSite>> =
        withContext(Dispatchers.IO) {
            runCatching {
                // 1. 로컬 DB 캐시
                val cached = dao.searchByName(keyword)
                if (cached.isNotEmpty()) {
                    Log.d(TAG, "캐시 히트: '$keyword' → ${cached.size}건")
                    return@runCatching cached
                }

                // 2. Google Places API
                if (!ApiKeyValidator.isPlacesKeySet()) {
                    Log.w(TAG, "Places API 키 미설정")
                    return@runCatching emptyList()
                }

                val query = "$keyword 캠핑장 야영장"
                Log.d(TAG, "Places API 호출: textQuery='$query'")

                val response = placesApi.searchText(
                    apiKey = BuildConfig.GOOGLE_PLACES_API_KEY,
                    request = PlacesTextSearchRequest(textQuery = query)
                )

                val places = response.places
                Log.d(TAG, "Places API 응답: ${places.size}건")

                val sites = places.mapNotNull { place ->
                    val loc = place.location ?: run {
                        Log.w(TAG, "location 누락: ${place.displayName?.text}")
                        return@mapNotNull null
                    }
                    CampingSite(
                        id          = place.id,
                        name        = place.displayName?.text ?: return@mapNotNull null,
                        address     = place.formattedAddress ?: "",
                        latitude    = loc.latitude,
                        longitude   = loc.longitude,
                        rating      = place.rating?.toFloat() ?: 0f,
                        websiteUrl  = place.websiteUri ?: "",
                        phoneNumber = place.internationalPhoneNumber ?: ""
                    )
                }
                Log.d(TAG, "파싱 완료: ${sites.size}건")
                if (sites.isNotEmpty()) dao.insertAll(sites)
                sites
            }
        }

    suspend fun cleanOldCache() = withContext(Dispatchers.IO) {
        dao.deleteOldCache(System.currentTimeMillis() - CACHE_TTL_MS)
    }
}
