package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.*;
import com.emergency.dispatch.security.SecurityUtils;
import com.emergency.dispatch.service.DispatchAssignmentService;
import com.emergency.dispatch.service.DispatchRecommendationService;
import com.emergency.dispatch.service.IncidentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;
    private final DispatchRecommendationService recommendationService;
    private final DispatchAssignmentService assignmentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    public IncidentResponse create(@Valid @RequestBody CreateIncidentRequest request) {
        return incidentService.create(request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    public List<IncidentResponse> getAll() {
        return incidentService.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    public IncidentResponse getById(@PathVariable Long id) {
        return incidentService.findById(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    public IncidentResponse updateStatus(@PathVariable Long id,
                                         @Valid @RequestBody UpdateIncidentStatusRequest request) {
        return incidentService.updateStatus(id, request);
    }

    @GetMapping("/{id}/recommendation")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    public DispatchRecommendationResponse getRecommendation(@PathVariable Long id) {
        return recommendationService.recommend(id);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    public AssignmentResponse assign(@PathVariable Long id,
                                     @RequestBody(required = false) AssignAmbulanceRequest request) {
        AssignAmbulanceRequest assignRequest = request != null ? request : new AssignAmbulanceRequest();
        String username = SecurityUtils.getCurrentUser().getUsername();
        return assignmentService.assign(id, assignRequest, username);
    }

    @PatchMapping("/{id}/hospital")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    public IncidentResponse selectHospital(@PathVariable Long id,
                                           @Valid @RequestBody SelectHospitalRequest request) {
        String username = SecurityUtils.getCurrentUser().getUsername();
        return incidentService.selectHospital(id, request.getHospitalId(), username);
    }

    @PostMapping("/{id}/notify-hospital")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    public IncidentResponse notifyHospital(@PathVariable Long id) {
        String username = SecurityUtils.getCurrentUser().getUsername();
        return incidentService.notifyHospital(id, username);
    }
}
