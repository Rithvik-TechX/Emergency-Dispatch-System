package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.HospitalResponse;
import com.emergency.dispatch.dto.IncidentResponse;
import com.emergency.dispatch.exception.ApiException;
import com.emergency.dispatch.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.emergency.dispatch.entity.Ambulance;
import com.emergency.dispatch.entity.DispatchAssignment;
import com.emergency.dispatch.entity.EmergencyIncident;
import com.emergency.dispatch.enums.AmbulanceStatus;
import com.emergency.dispatch.enums.AssignmentStatus;
import com.emergency.dispatch.enums.IncidentStatus;
import com.emergency.dispatch.repository.AmbulanceRepository;
import com.emergency.dispatch.repository.DispatchAssignmentRepository;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class HospitalStaffService {

    private static final Set<IncidentStatus> ACCEPTABLE_INCOMING_STATUSES = EnumSet.of(
            IncidentStatus.EN_ROUTE_TO_HOSPITAL,
            IncidentStatus.ARRIVED_AT_HOSPITAL
    );

    private final HospitalService hospitalService;
    private final IncidentService incidentService;
    private final DispatchAssignmentRepository assignmentRepository;
    private final AmbulanceRepository ambulanceRepository;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public HospitalResponse getMyHospital(UserPrincipal staff) {
        if (staff.getHospitalId() == null) {
            throw new ApiException("Hospital staff is not linked to a hospital", HttpStatus.BAD_REQUEST);
        }
        return hospitalService.findById(staff.getHospitalId());
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> getMyHospitalIncidents(UserPrincipal staff) {
        if (staff.getHospitalId() == null) {
            throw new ApiException("Hospital staff is not linked to a hospital", HttpStatus.BAD_REQUEST);
        }
        return incidentService.findByHospitalId(staff.getHospitalId());
    }

    @Transactional
    public IncidentResponse acceptIncoming(Long incidentId, UserPrincipal staff) {
        if (staff.getHospitalId() == null) {
            throw new ApiException("Hospital staff is not linked to a hospital", HttpStatus.BAD_REQUEST);
        }
        EmergencyIncident incident = incidentService.getEntity(incidentId);
        if (incident.getHospital() == null || !incident.getHospital().getId().equals(staff.getHospitalId())) {
            throw new ApiException("Incident is not assigned to your hospital", HttpStatus.FORBIDDEN);
        }
        if (!ACCEPTABLE_INCOMING_STATUSES.contains(incident.getStatus())) {
            throw new ApiException(
                    "Incident must be en route or arrived at hospital to accept. Current: " + incident.getStatus(),
                    HttpStatus.BAD_REQUEST);
        }

        incidentService.logNote(incidentId, staff.getUsername(), "Hospital staff acknowledged incoming patient");
        
        IncidentResponse response = incidentService.findById(incidentId);
        notificationService.notifyIncidentUpdate(response);
        return response;
    }

    @Transactional
    public IncidentResponse confirmHandover(Long incidentId, UserPrincipal staff) {
        if (staff.getHospitalId() == null) {
            throw new ApiException("Hospital staff is not linked to a hospital", HttpStatus.BAD_REQUEST);
        }
        EmergencyIncident incident = incidentService.getEntity(incidentId);
        if (incident.getHospital() == null || !incident.getHospital().getId().equals(staff.getHospitalId())) {
            throw new ApiException("Incident is not assigned to your hospital", HttpStatus.FORBIDDEN);
        }
        if (incident.getStatus() != IncidentStatus.ARRIVED_AT_HOSPITAL) {
            throw new ApiException("Incident must be in ARRIVED_AT_HOSPITAL status for handover. Current: " + incident.getStatus(), HttpStatus.BAD_REQUEST);
        }
        
        incidentService.transitionStatus(incident, IncidentStatus.PATIENT_HANDED_OVER, staff.getUsername(), "Patient handed over to hospital");
        incidentService.transitionStatus(incident, IncidentStatus.COMPLETED, staff.getUsername(), "Incident completed");
        
        completeAssignment(incident);
        
        IncidentResponse response = incidentService.findById(incidentId);
        notificationService.notifyIncidentUpdate(response);
        return response;
    }

    private void completeAssignment(EmergencyIncident incident) {
        assignmentRepository.findTopByIncidentIdOrderByAssignedAtDesc(incident.getId())
                .ifPresent(assignment -> {
                    assignment.setStatus(AssignmentStatus.COMPLETED);
                    assignmentRepository.save(assignment);
                    Ambulance ambulance = assignment.getAmbulance();
                    ambulance.setStatus(AmbulanceStatus.AVAILABLE);
                    ambulanceRepository.save(ambulance);
                });
    }
}
