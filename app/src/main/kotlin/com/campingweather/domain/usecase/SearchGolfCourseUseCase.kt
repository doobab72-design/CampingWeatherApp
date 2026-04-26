package com.campingweather.domain.usecase

import com.campingweather.data.model.CampingSite
import com.campingweather.data.repository.CampingSiteRepository
import javax.inject.Inject

/**
 * 캠핑장 검색 유스케이스 (최소 2글자 이상)
 */
class SearchCampingSiteUseCase @Inject constructor(
    private val repository: CampingSiteRepository
) {
    suspend operator fun invoke(keyword: String): Result<List<CampingSite>> {
        if (keyword.length < 2) return Result.success(emptyList())
        return repository.searchCampingSites(keyword.trim())
    }
}
