package com.emergency.dispatch.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RankedAmbulanceResponse {

    private AmbulanceResponse ambulance;
    private Double distanceKm;
    private int rank;
}
