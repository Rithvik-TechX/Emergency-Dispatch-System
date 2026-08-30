package com.emergency.dispatch.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class HospitalResponse {

    private Long id;
    private String name;
    private String address;
    private Double latitude;
    private Double longitude;
    private String phone;
}
