package com.trip.planit.recommend.dto;

import com.trip.planit.recommend.entity.DestinationRecommendationResult;

public record RecommendationHistoryDto(Long id, String recommendedCity) {
    public static RecommendationHistoryDto from(DestinationRecommendationResult r) {
        return new RecommendationHistoryDto(r.getId(), r.getRecommendedCity());
    }
}
