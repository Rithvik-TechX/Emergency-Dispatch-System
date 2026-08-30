package com.emergency.dispatch.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CapabilityResponse {

    private Long id;
    private String code;
    private String name;
    private String description;
}
