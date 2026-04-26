package com.campingweather.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 캠핑장 정보 모델
 * Room DB 캐싱 + Google Places API 응답 공용
 */
@Entity(tableName = "camping_sites")
data class CampingSite(
    @PrimaryKey
    val id: String,
    val name: String,               // 캠핑장명
    val address: String,            // 주소
    val latitude: Double,           // 위도
    val longitude: Double,          // 경도
    val siteType: String = "",      // 일반야영장 / 카라반 / 글램핑 등
    val rating: Float = 0f,         // Google 평점 (0.0 ~ 5.0)
    val phoneNumber: String = "",
    val websiteUrl: String = "",    // 예약 연결용
    val cachedAt: Long = System.currentTimeMillis()
)
