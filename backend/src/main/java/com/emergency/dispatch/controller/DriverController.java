package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.AssignmentResponse;
import com.emergency.dispatch.dto.AmbulanceResponse;
import com.emergency.dispatch.dto.DriverLocationUpdateRequest;
import com.emergency.dispatch.dto.DriverStatusUpdateRequest;
import com.emergency.dispatch.dto.IncidentResponse;
import com.emergency.dispatch.security.SecurityUtils;
import com.emergency.dispatch.security.UserPrincipal;
import com.emergency.dispatch.service.DriverService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/driver")
@PreAuthorize("hasRole('DRIVER')")
@RequiredArgsConstructor
public class DriverController {

    private final DriverService driverService;

    @GetMapping("/assignments")
    public List<AssignmentResponse> getMyAssignments() {
        return driverService.getMyAssignments(SecurityUtils.getCurrentUser());
    }

    @GetMapping("/assignments/current")
    public AssignmentResponse getCurrentAssignment() {
        return driverService.getCurrentAssignment(SecurityUtils.getCurrentUser());
    }

    @PostMapping("/assignments/{id}/accept")
    public AssignmentResponse accept(@PathVariable Long id) {
        return driverService.acceptAssignment(id, SecurityUtils.getCurrentUser());
    }

    @PostMapping("/assignments/{id}/reject")
    public AssignmentResponse reject(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String notes = body != null ? body.get("notes") : null;
        return driverService.rejectAssignment(id, SecurityUtils.getCurrentUser(), notes);
    }

    @GetMapping("/assignments/{id}/incident")
    public IncidentResponse getAssignmentIncident(@PathVariable Long id) {
        return driverService.getAssignmentIncident(id, SecurityUtils.getCurrentUser());
    }

    @PatchMapping("/assignments/{id}/incident-status")
    public IncidentResponse progressIncident(
            @PathVariable Long id,
            @Valid @RequestBody DriverStatusUpdateRequest request) {
        UserPrincipal driver = SecurityUtils.getCurrentUser();
        return driverService.progressIncident(id, request, driver);
    }

    @PatchMapping("/location")
    public AmbulanceResponse updateLocation(@Valid @RequestBody DriverLocationUpdateRequest request) {
        return driverService.updateLocation(request, SecurityUtils.getCurrentUser());
    }
}
