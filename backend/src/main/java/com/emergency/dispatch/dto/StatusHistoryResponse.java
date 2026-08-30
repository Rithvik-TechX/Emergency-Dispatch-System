package com.emergency.dispatch.dto;

import com.emergency.dispatch.enums.IncidentStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class StatusHistoryResponse {

    private Long id;
    private IncidentStatus fromStatus;
    private IncidentStatus toStatus;
    private LocalDateTime changedAt;
    private String changedBy;
    private String notes;
}
