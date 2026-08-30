package com.emergency.dispatch.dto;

import com.emergency.dispatch.enums.IncidentStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class IncidentResponse {

    private Long id;
    private String description;
    private String callerName;
    private String callerPhone;
    private Double latitude;
    private Double longitude;
    private IncidentStatus status;
    private CapabilityResponse requiredCapability;
    private HospitalResponse hospital;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<StatusHistoryResponse> statusHistory;
    private AssignmentResponse currentAssignment;
}
