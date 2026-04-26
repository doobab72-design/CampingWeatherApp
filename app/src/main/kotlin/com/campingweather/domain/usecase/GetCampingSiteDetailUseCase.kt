package com.campingweather.domain.usecase

import com.campingweather.data.model.CampingSite
import com.campingweather.data.model.CampingSiteDetail
import com.campingweather.data.repository.CampingSiteDetailRepository
import javax.inject.Inject

/**
 * 캠핑장 상세정보(사진·리뷰·평점) 조회 유스케이스
 */
class GetCampingSiteDetailUseCase @Inject constructor(
    private val repository: CampingSiteDetailRepository
) {
    suspend operator fun invoke(site: CampingSite): Result<CampingSiteDetail> =
        repository.getCampingSiteDetail(site)
}
