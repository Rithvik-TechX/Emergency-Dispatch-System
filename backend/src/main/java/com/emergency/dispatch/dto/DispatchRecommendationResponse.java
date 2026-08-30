package com.emergency.dispatch.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class DispatchRecommendationResponse {

    private Long incidentId;
    private CapabilityResponse requiredCapability;
    private AmbulanceResponse recommendedAmbulance;
    private Double distanceKm;
    private List<RankedAmbulanceResponse> rankedAlternatives;
}
