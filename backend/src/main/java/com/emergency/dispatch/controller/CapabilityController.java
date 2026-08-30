package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.CapabilityResponse;
import com.emergency.dispatch.mapper.EntityMapper;
import com.emergency.dispatch.service.CapabilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/capabilities")
@RequiredArgsConstructor
public class CapabilityController {

    private final CapabilityService capabilityService;
    private final EntityMapper mapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    public List<CapabilityResponse> getAll() {
        return capabilityService.findAll().stream()
                .map(mapper::toCapabilityResponse)
                .toList();
    }
}
