package com.emergency.dispatch.dto;

import com.emergency.dispatch.enums.IncidentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateIncidentStatusRequest {

    @NotNull(message = "Target status is required")
    private IncidentStatus status;

    private String notes;

    private String changedBy;
}
