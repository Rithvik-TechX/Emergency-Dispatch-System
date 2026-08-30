package com.emergency.dispatch.dto;

import com.emergency.dispatch.enums.AssignmentStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AssignmentResponse {

    private Long id;
    private Long incidentId;
    private AmbulanceResponse ambulance;
    private AssignmentStatus status;
    private LocalDateTime assignedAt;
    private String assignedBy;
    private String notes;
}
