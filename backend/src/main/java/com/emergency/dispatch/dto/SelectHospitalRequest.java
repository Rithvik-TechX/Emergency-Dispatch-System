package com.emergency.dispatch.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SelectHospitalRequest {

    @NotNull(message = "hospitalId is required")
    private Long hospitalId;
}
