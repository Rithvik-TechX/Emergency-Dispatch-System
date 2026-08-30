package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.CreateIncidentRequest;
import com.emergency.dispatch.dto.IncidentResponse;
import com.emergency.dispatch.dto.UpdateIncidentStatusRequest;
import com.emergency.dispatch.entity.DispatchAssignment;
import com.emergency.dispatch.entity.EmergencyIncident;
import com.emergency.dispatch.entity.IncidentStatusHistory;
import com.emergency.dispatch.enums.IncidentStatus;
import com.emergency.dispatch.exception.ApiException;
import com.emergency.dispatch.mapper.EntityMapper;
import com.emergency.dispatch.repository.DispatchAssignmentRepository;
import com.emergency.dispatch.repository.EmergencyIncidentRepository;
import com.emergency.dispatch.repository.IncidentStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class IncidentService {

    private static final Set<IncidentStatus> TERMINAL_STATUSES =
            EnumSet.of(IncidentStatus.COMPLETED, IncidentStatus.CANCELLED);

    private final EmergencyIncidentRepository incidentRepository;
    private final IncidentStatusHistoryRepository statusHistoryRepository;
    private final DispatchAssignmentRepository assignmentRepository;
    private final CapabilityService capabilityService;
    private final IncidentStatusTransitionService transitionService;
    private final HospitalService hospitalService;
    private final NotificationService notificationService;
    private final EntityMapper mapper;

    @Transactional
    public IncidentResponse create(CreateIncidentRequest request) {
        EmergencyIncident incident = EmergencyIncident.builder()
                .description(request.getDescription())
                .callerName(request.getCallerName())
                .callerPhone(request.getCallerPhone())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .status(IncidentStatus.REPORTED)
                .requiredCapability(capabilityService.findById(request.getRequiredCapabilityId()))
                .build();

        EmergencyIncident saved = incidentRepository.save(incident);
        logStatusChange(saved, null, IncidentStatus.REPORTED, "system", "Incident reported");

        IncidentResponse response = toResponse(saved);
        notificationService.notifyIncidentUpdate(response);
        return response;
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> findAll() {
        return incidentRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> findByHospitalId(Long hospitalId) {
        return incidentRepository.findByHospitalIdAndStatusNotIn(hospitalId, TERMINAL_STATUSES).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public IncidentResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    public IncidentResponse updateStatus(Long id, UpdateIncidentStatusRequest request) {
        EmergencyIncident incident = getEntity(id);
        transitionStatus(incident, request.getStatus(),
                request.getChangedBy() != null ? request.getChangedBy() : "system",
                request.getNotes());
        return toResponse(incident);
    }

    @Transactional
    public void transitionStatus(EmergencyIncident incident, IncidentStatus targetStatus,
                                 String changedBy, String notes) {
        IncidentStatus currentStatus = incident.getStatus();

        if (!transitionService.isValidTransition(currentStatus, targetStatus)) {
            throw new ApiException(
                    String.format("Invalid status transition from %s to %s. Allowed: %s",
                            currentStatus, targetStatus, transitionService.getAllowedTransitions(currentStatus)),
                    HttpStatus.BAD_REQUEST);
        }

        incident.setStatus(targetStatus);
        incidentRepository.save(incident);
        logStatusChange(incident, currentStatus, targetStatus, changedBy, notes);
        
        IncidentResponse response = toResponse(incident);
        notificationService.notifyIncidentUpdate(response);
        if (incident.getHospital() != null) {
            notificationService.notifyHospitalUpdate(incident.getHospital().getId(), response);
        }
    }

    public EmergencyIncident getEntity(Long id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> new ApiException("Incident not found: " + id, HttpStatus.NOT_FOUND));
    }

    @Transactional
    public IncidentResponse selectHospital(Long incidentId, Long hospitalId, String changedBy) {
        if (hospitalId == null) {
            throw new ApiException("hospitalId is required", HttpStatus.BAD_REQUEST);
        }
        EmergencyIncident incident = getEntity(incidentId);
        ensureHospitalCoordinationAllowed(incident);

        var hospital = hospitalService.getEntity(hospitalId);
        incident.setHospital(hospital);
        EmergencyIncident saved = incidentRepository.save(incident);

        logNote(incidentId, changedBy != null ? changedBy : "system",
                "Hospital selected: " + hospital.getName());

        IncidentResponse response = toResponse(saved);
        notificationService.notifyIncidentUpdate(response);
        notificationService.notifyHospitalUpdate(hospitalId, response);
        return response;
    }

    @Transactional
    public IncidentResponse notifyHospital(Long incidentId, String changedBy) {
        EmergencyIncident incident = getEntity(incidentId);
        ensureHospitalCoordinationAllowed(incident);
        if (incident.getHospital() == null) {
            throw new ApiException("No hospital assigned to this incident. Select a hospital first.",
                    HttpStatus.BAD_REQUEST);
        }

        logNote(incidentId, changedBy != null ? changedBy : "system",
                "Hospital notified: " + incident.getHospital().getName());

        IncidentResponse response = toResponse(incident);
        notificationService.notifyIncidentUpdate(response);
        notificationService.notifyHospitalUpdate(incident.getHospital().getId(), response);
        return response;
    }

    private void ensureHospitalCoordinationAllowed(EmergencyIncident incident) {
        if (TERMINAL_STATUSES.contains(incident.getStatus())) {
            throw new ApiException(
                    "Cannot coordinate hospital for incident in status: " + incident.getStatus(),
                    HttpStatus.BAD_REQUEST);
        }
    }

    @Transactional
    public void logNote(Long incidentId, String changedBy, String notes) {
        EmergencyIncident incident = getEntity(incidentId);
        IncidentStatusHistory history = IncidentStatusHistory.builder()
                .incident(incident)
                .fromStatus(incident.getStatus())
                .toStatus(incident.getStatus())
                .changedBy(changedBy)
                .notes(notes)
                .build();
        statusHistoryRepository.save(history);
    }

    private void logStatusChange(EmergencyIncident incident, IncidentStatus from,
                                 IncidentStatus to, String changedBy, String notes) {
        IncidentStatusHistory history = IncidentStatusHistory.builder()
                .incident(incident)
                .fromStatus(from)
                .toStatus(to)
                .changedBy(changedBy)
                .notes(notes)
                .build();
        statusHistoryRepository.save(history);
    }

    private IncidentResponse toResponse(EmergencyIncident incident) {
        List<IncidentStatusHistory> history =
                statusHistoryRepository.findByIncidentIdOrderByChangedAtAsc(incident.getId());
        DispatchAssignment currentAssignment = assignmentRepository
                .findTopByIncidentIdOrderByAssignedAtDesc(incident.getId())
                .orElse(null);
        return mapper.toIncidentResponse(incident, history, currentAssignment);
    }
}
