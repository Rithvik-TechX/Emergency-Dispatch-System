package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.AmbulanceResponse;
import com.emergency.dispatch.dto.AssignmentResponse;
import com.emergency.dispatch.dto.DriverLocationUpdateRequest;
import com.emergency.dispatch.dto.DriverStatusUpdateRequest;
import com.emergency.dispatch.dto.IncidentResponse;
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
import com.emergency.dispatch.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DriverService {

    private static final Set<IncidentStatus> DRIVER_PROGRESS_STATUSES = EnumSet.of(
            IncidentStatus.EN_ROUTE_TO_SCENE,
            IncidentStatus.ARRIVED_AT_SCENE,
            IncidentStatus.PATIENT_PICKED_UP,
            IncidentStatus.EN_ROUTE_TO_HOSPITAL,
            IncidentStatus.ARRIVED_AT_HOSPITAL
    );

    private static final Set<AssignmentStatus> ACTIVE_ASSIGNMENT_STATUSES =
            EnumSet.of(AssignmentStatus.PENDING, AssignmentStatus.ACCEPTED);

    private final DispatchAssignmentRepository assignmentRepository;
    private final AmbulanceRepository ambulanceRepository;
    private final IncidentService incidentService;
    private final NotificationService notificationService;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public List<AssignmentResponse> getMyAssignments(UserPrincipal driver) {
        requireDriverWithAmbulance(driver);
        return assignmentRepository.findByAmbulanceIdOrderByAssignedAtDesc(driver.getAmbulanceId())
                .stream()
                .map(mapper::toAssignmentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AssignmentResponse getCurrentAssignment(UserPrincipal driver) {
        requireDriverWithAmbulance(driver);
        return assignmentRepository
                .findFirstByAmbulanceIdAndStatusInOrderByAssignedAtDesc(
                        driver.getAmbulanceId(), ACTIVE_ASSIGNMENT_STATUSES)
                .map(mapper::toAssignmentResponse)
                .orElseThrow(() -> new ApiException("No active assignment found", HttpStatus.NOT_FOUND));
    }

    @Transactional
    public AssignmentResponse acceptAssignment(Long assignmentId, UserPrincipal driver) {
        DispatchAssignment assignment = getOwnedPendingAssignment(assignmentId, driver);
        EmergencyIncident incident = assignment.getIncident();

        assignment.setStatus(AssignmentStatus.ACCEPTED);
        assignmentRepository.save(assignment);

        incidentService.transitionStatus(incident, IncidentStatus.DRIVER_ACCEPTED,
                driver.getUsername(), "Driver accepted assignment");

        notificationService.notifyIncidentUpdate(incidentService.findById(incident.getId()));

        return mapper.toAssignmentResponse(assignment);
    }

    @Transactional
    public AssignmentResponse rejectAssignment(Long assignmentId, UserPrincipal driver, String notes) {
        DispatchAssignment assignment = getOwnedPendingAssignment(assignmentId, driver);
        EmergencyIncident incident = assignment.getIncident();
        Ambulance ambulance = assignment.getAmbulance();

        assignment.setStatus(AssignmentStatus.REJECTED);
        if (notes != null) {
            assignment.setNotes(notes);
        }
        assignmentRepository.save(assignment);

        ambulance.setStatus(AmbulanceStatus.AVAILABLE);
        ambulanceRepository.save(ambulance);

        incidentService.transitionStatus(incident, IncidentStatus.REJECTED,
                driver.getUsername(), notes != null ? notes : "Driver rejected assignment");

        notificationService.notifyIncidentUpdate(incidentService.findById(incident.getId()));

        return mapper.toAssignmentResponse(assignment);
    }

    @Transactional(readOnly = true)
    public IncidentResponse getAssignmentIncident(Long assignmentId, UserPrincipal driver) {
        DispatchAssignment assignment = getOwnedAssignment(assignmentId, driver);
        return incidentService.findById(assignment.getIncident().getId());
    }

    @Transactional
    public IncidentResponse progressIncident(Long assignmentId, DriverStatusUpdateRequest request,
                                              UserPrincipal driver) {
        DispatchAssignment assignment = getOwnedAcceptedAssignment(assignmentId, driver);
        EmergencyIncident incident = assignment.getIncident();
        IncidentStatus targetStatus = request.getStatus();

        if (!DRIVER_PROGRESS_STATUSES.contains(targetStatus)) {
            throw new ApiException(
                    "Drivers can only progress to: " + DRIVER_PROGRESS_STATUSES,
                    HttpStatus.BAD_REQUEST);
        }
        if (targetStatus == IncidentStatus.EN_ROUTE_TO_HOSPITAL && incident.getHospital() == null) {
            throw new ApiException(
                    "A destination hospital must be assigned before en route to hospital",
                    HttpStatus.BAD_REQUEST);
        }

        incidentService.transitionStatus(incident, targetStatus, driver.getUsername(), request.getNotes());

        // Simulate GPS update toward destination when progressing
        updateAmbulanceLocationToward(assignment.getAmbulance(), incident, targetStatus);

        IncidentResponse response = incidentService.findById(incident.getId());
        notificationService.notifyIncidentUpdate(response);

        return response;
    }

    @Transactional
    public AmbulanceResponse updateLocation(DriverLocationUpdateRequest request, UserPrincipal driver) {
        requireDriverWithAmbulance(driver);
        Ambulance ambulance = ambulanceRepository.findById(driver.getAmbulanceId())
                .orElseThrow(() -> new ApiException("Ambulance not found", HttpStatus.NOT_FOUND));

        ambulance.setLatitude(request.getLatitude());
        ambulance.setLongitude(request.getLongitude());
        Ambulance saved = ambulanceRepository.save(ambulance);

        AmbulanceResponse response = mapper.toAmbulanceResponse(saved);
        notificationService.notifyAmbulanceUpdate(response);
        return response;
    }

    private void updateAmbulanceLocationToward(Ambulance ambulance, EmergencyIncident incident,
                                               IncidentStatus targetStatus) {
        double targetLat = incident.getLatitude();
        double targetLon = incident.getLongitude();

        if (targetStatus == IncidentStatus.EN_ROUTE_TO_HOSPITAL
                || targetStatus == IncidentStatus.ARRIVED_AT_HOSPITAL) {
            if (incident.getHospital() != null) {
                targetLat = incident.getHospital().getLatitude();
                targetLon = incident.getHospital().getLongitude();
            }
        }

        double newLat = ambulance.getLatitude() + (targetLat - ambulance.getLatitude()) * 0.3;
        double newLon = ambulance.getLongitude() + (targetLon - ambulance.getLongitude()) * 0.3;
        ambulance.setLatitude(newLat);
        ambulance.setLongitude(newLon);
        ambulanceRepository.save(ambulance);
        notificationService.notifyAmbulanceUpdate(mapper.toAmbulanceResponse(ambulance));
    }

    private DispatchAssignment getOwnedPendingAssignment(Long assignmentId, UserPrincipal driver) {
        DispatchAssignment assignment = getOwnedAssignment(assignmentId, driver);
        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            throw new ApiException("Assignment is not pending", HttpStatus.BAD_REQUEST);
        }
        return assignment;
    }

    private DispatchAssignment getOwnedAcceptedAssignment(Long assignmentId, UserPrincipal driver) {
        DispatchAssignment assignment = getOwnedAssignment(assignmentId, driver);
        if (assignment.getStatus() != AssignmentStatus.ACCEPTED) {
            throw new ApiException("Assignment must be accepted before progressing", HttpStatus.BAD_REQUEST);
        }
        return assignment;
    }

    private DispatchAssignment getOwnedAssignment(Long assignmentId, UserPrincipal driver) {
        requireDriverWithAmbulance(driver);
        DispatchAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ApiException(
                        "Assignment not found: " + assignmentId, HttpStatus.NOT_FOUND));

        if (!assignment.getAmbulance().getId().equals(driver.getAmbulanceId())) {
            throw new ApiException("Assignment does not belong to this driver", HttpStatus.FORBIDDEN);
        }
        return assignment;
    }

    private void requireDriverWithAmbulance(UserPrincipal driver) {
        if (driver.getAmbulanceId() == null) {
            throw new ApiException("Driver is not linked to an ambulance", HttpStatus.BAD_REQUEST);
        }
    }
}
