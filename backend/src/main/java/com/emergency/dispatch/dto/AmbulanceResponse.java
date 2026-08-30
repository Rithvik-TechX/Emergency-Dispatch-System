package com.emergency.dispatch.dto;

import com.emergency.dispatch.enums.AmbulanceStatus;
import lombok.Builder;
import lombok.Data;

import java.util.Set;

@Data
@Builder
public class AmbulanceResponse {

    private Long id;
    private String vehicleNumber;
    private AmbulanceStatus status;
    private Double latitude;
    private Double longitude;
    private Set<CapabilityResponse> capabilities;
}
