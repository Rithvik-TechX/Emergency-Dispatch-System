package com.emergency.dispatch.mapper;

import com.emergency.dispatch.dto.*;
import com.emergency.dispatch.entity.*;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class EntityMapper {

    public CapabilityResponse toCapabilityResponse(Capability capability) {
        return CapabilityResponse.builder()
                .id(capability.getId())
                .code(capability.getCode())
                .name(capability.getName())
                .description(capability.getDescription())
                .build();
    }

    public AmbulanceResponse toAmbulanceResponse(Ambulance ambulance) {
        return AmbulanceResponse.builder()
                .id(ambulance.getId())
                .vehicleNumber(ambulance.getVehicleNumber())
                .status(ambulance.getStatus())
                .latitude(ambulance.getLatitude())
                .longitude(ambulance.getLongitude())
                .capabilities(ambulance.getCapabilities().stream()
                        .map(this::toCapabilityResponse)
                        .collect(Collectors.toSet()))
                .build();
    }

    public HospitalResponse toHospitalResponse(Hospital hospital) {
        return HospitalResponse.builder()
                .id(hospital.getId())
                .name(hospital.getName())
                .address(hospital.getAddress())
                .latitude(hospital.getLatitude())
                .longitude(hospital.getLongitude())
                .phone(hospital.getPhone())
                .build();
    }

    public StatusHistoryResponse toStatusHistoryResponse(IncidentStatusHistory history) {
        return StatusHistoryResponse.builder()
                .id(history.getId())
                .fromStatus(history.getFromStatus())
                .toStatus(history.getToStatus())
                .changedAt(history.getChangedAt())
                .changedBy(history.getChangedBy())
                .notes(history.getNotes())
                .build();
    }

    public AssignmentResponse toAssignmentResponse(DispatchAssignment assignment) {
        return AssignmentResponse.builder()
                .id(assignment.getId())
                .incidentId(assignment.getIncident().getId())
                .ambulance(toAmbulanceResponse(assignment.getAmbulance()))
                .status(assignment.getStatus())
                .assignedAt(assignment.getAssignedAt())
                .assignedBy(assignment.getAssignedBy())
                .notes(assignment.getNotes())
                .build();
    }

    public UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .role(user.getRole())
                .hospitalId(user.getHospital() != null ? user.getHospital().getId() : null)
                .ambulanceId(user.getAmbulance() != null ? user.getAmbulance().getId() : null)
                .build();
    }

    public IncidentResponse toIncidentResponse(EmergencyIncident incident, List<IncidentStatusHistory> history,
                                               DispatchAssignment currentAssignment) {
        IncidentResponse.IncidentResponseBuilder builder = IncidentResponse.builder()
                .id(incident.getId())
                .description(incident.getDescription())
                .callerName(incident.getCallerName())
                .callerPhone(incident.getCallerPhone())
                .latitude(incident.getLatitude())
                .longitude(incident.getLongitude())
                .status(incident.getStatus())
                .requiredCapability(toCapabilityResponse(incident.getRequiredCapability()))
                .createdAt(incident.getCreatedAt())
                .updatedAt(incident.getUpdatedAt());

        if (incident.getHospital() != null) {
            builder.hospital(toHospitalResponse(incident.getHospital()));
        }

        if (history != null) {
            builder.statusHistory(history.stream()
                    .sorted(Comparator.comparing(IncidentStatusHistory::getChangedAt))
                    .map(this::toStatusHistoryResponse)
                    .toList());
        }

        if (currentAssignment != null) {
            builder.currentAssignment(toAssignmentResponse(currentAssignment));
        }

        return builder.build();
    }

    public IncidentResponse toIncidentResponse(EmergencyIncident incident, List<IncidentStatusHistory> history) {
        return toIncidentResponse(incident, history, null);
    }
}
