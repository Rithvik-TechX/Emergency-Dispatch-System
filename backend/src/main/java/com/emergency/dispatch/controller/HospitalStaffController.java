package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.HospitalResponse;
import com.emergency.dispatch.dto.IncidentResponse;
import com.emergency.dispatch.security.SecurityUtils;
import com.emergency.dispatch.service.HospitalStaffService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/hospital-staff")
@PreAuthorize("hasRole('HOSPITAL_STAFF')")
@RequiredArgsConstructor
public class HospitalStaffController {

    private final HospitalStaffService hospitalStaffService;

    @GetMapping("/me/hospital")
    public HospitalResponse getMyHospital() {
        return hospitalStaffService.getMyHospital(SecurityUtils.getCurrentUser());
    }

    @GetMapping("/me/incidents")
    public List<IncidentResponse> getMyIncidents() {
        return hospitalStaffService.getMyHospitalIncidents(SecurityUtils.getCurrentUser());
    }

    @PostMapping("/incidents/{incidentId}/accept")
    public IncidentResponse acceptIncoming(@PathVariable Long incidentId) {
        return hospitalStaffService.acceptIncoming(incidentId, SecurityUtils.getCurrentUser());
    }

    @PostMapping("/incidents/{incidentId}/handover")
    public IncidentResponse confirmHandover(@PathVariable Long incidentId) {
        return hospitalStaffService.confirmHandover(incidentId, SecurityUtils.getCurrentUser());
    }
}
