package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.AssignAmbulanceRequest;
import com.emergency.dispatch.dto.AssignmentResponse;
import com.emergency.dispatch.dto.DispatchRecommendationResponse;
import com.emergency.dispatch.entity.Ambulance;
import com.emergency.dispatch.entity.DispatchAssignment;
import com.emergency.dispatch.entity.EmergencyIncident;
import com.emergency.dispatch.enums.AmbulanceStatus;
import com.emergency.dispatch.enums.AssignmentStatus;
import com.emergency.dispatch.enums.IncidentStatus;
import com.emergency.dispatch.exception.ApiException;
import com.emergency.dispatch.mapper.EntityMapper;
import com.emergency.dispatch.repository.AmbulanceRepository;
import com.emergency.dispatch.repository.DispatchAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DispatchAssignmentService {

    private static final Set<IncidentStatus> ASSIGNABLE_STATUSES =
            EnumSet.of(IncidentStatus.REPORTED, IncidentStatus.REASSIGNED);

    private final DispatchAssignmentRepository assignmentRepository;
    private final AmbulanceRepository ambulanceRepository;
    private final IncidentService incidentService;
    private final DispatchRecommendationService recommendationService;
    private final NotificationService notificationService;
    private final EntityMapper mapper;

    @Transactional
    public AssignmentResponse assign(Long incidentId, AssignAmbulanceRequest request, String assignedBy) {
        EmergencyIncident incident = incidentService.getEntity(incidentId);

        if (!ASSIGNABLE_STATUSES.contains(incident.getStatus())) {
            throw new ApiException(
                    "Incident must be in REPORTED or REASSIGNED status to assign. Current: " + incident.getStatus(),
                    HttpStatus.BAD_REQUEST);
        }

        if (assignmentRepository.existsByIncidentIdAndStatusIn(
                incidentId, EnumSet.of(AssignmentStatus.PENDING, AssignmentStatus.ACCEPTED))) {
            throw new ApiException("Incident already has an active assignment", HttpStatus.CONFLICT);
        }

        Ambulance ambulance = resolveAmbulance(incidentId, request.getAmbulanceId());
        validateAmbulanceForIncident(ambulance, incident);

        DispatchAssignment assignment = DispatchAssignment.builder()
                .incident(incident)
                .ambulance(ambulance)
                .status(AssignmentStatus.PENDING)
                .assignedBy(assignedBy)
                .notes(request.getNotes())
                .build();

        DispatchAssignment saved = assignmentRepository.save(assignment);

        ambulance.setStatus(AmbulanceStatus.BUSY);
        ambulanceRepository.save(ambulance);

        incidentService.transitionStatus(incident, IncidentStatus.ASSIGNED, assignedBy,
                "Ambulance " + ambulance.getVehicleNumber() + " assigned");

        notificationService.notifyAssignmentUpdate(ambulance.getId(), Map.of("type", "NEW_ASSIGNMENT", "incidentId", incidentId));

        return mapper.toAssignmentResponse(saved);
    }

    @Transactional(readOnly = true)
    public AssignmentResponse getCurrentAssignment(Long incidentId) {
        return assignmentRepository.findTopByIncidentIdOrderByAssignedAtDesc(incidentId)
                .map(mapper::toAssignmentResponse)
                .orElseThrow(() -> new ApiException(
                        "No assignment found for incident: " + incidentId, HttpStatus.NOT_FOUND));
    }

    public DispatchAssignment getAssignmentEntity(Long assignmentId) {
        return assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ApiException(
                        "Assignment not found: " + assignmentId, HttpStatus.NOT_FOUND));
    }

    private Ambulance resolveAmbulance(Long incidentId, Long ambulanceId) {
        if (ambulanceId != null) {
            return ambulanceRepository.findById(ambulanceId)
                    .orElseThrow(() -> new ApiException(
                            "Ambulance not found: " + ambulanceId, HttpStatus.NOT_FOUND));
        }

        DispatchRecommendationResponse recommendation = recommendationService.recommend(incidentId);
        Long recommendedId = recommendation.getRecommendedAmbulance().getId();
        return ambulanceRepository.findById(recommendedId)
                .orElseThrow(() -> new ApiException(
                        "Recommended ambulance not found", HttpStatus.NOT_FOUND));
    }

    private void validateAmbulanceForIncident(Ambulance ambulance, EmergencyIncident incident) {
        if (ambulance.getStatus() != AmbulanceStatus.AVAILABLE) {
            throw new ApiException(
                    "Ambulance " + ambulance.getVehicleNumber() + " is not available",
                    HttpStatus.BAD_REQUEST);
        }

        boolean hasCapability = ambulance.getCapabilities().stream()
                .anyMatch(cap -> cap.getId().equals(incident.getRequiredCapability().getId()));

        if (!hasCapability) {
            throw new ApiException(
                    "Ambulance does not have required capability: "
                            + incident.getRequiredCapability().getCode(),
                    HttpStatus.BAD_REQUEST);
        }
    }
}
