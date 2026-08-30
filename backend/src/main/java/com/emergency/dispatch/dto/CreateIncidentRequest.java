package com.emergency.dispatch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateIncidentRequest {

    @NotBlank(message = "Description is required")
    private String description;

    private String callerName;

    private String callerPhone;

    @NotNull(message = "Latitude is required")
    private Double latitude;

    @NotNull(message = "Longitude is required")
    private Double longitude;

    @NotNull(message = "Required capability ID is required")
    private Long requiredCapabilityId;
}
