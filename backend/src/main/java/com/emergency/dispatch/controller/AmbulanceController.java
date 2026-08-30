package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.AmbulanceRequest;
import com.emergency.dispatch.dto.AmbulanceResponse;
import com.emergency.dispatch.service.AmbulanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ambulances")
@RequiredArgsConstructor
public class AmbulanceController {

    private final AmbulanceService ambulanceService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER', 'DRIVER')")
    public List<AmbulanceResponse> getAll() {
        return ambulanceService.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER', 'DRIVER')")
    public AmbulanceResponse getById(@PathVariable Long id) {
        return ambulanceService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public AmbulanceResponse create(@Valid @RequestBody AmbulanceRequest request) {
        return ambulanceService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AmbulanceResponse update(@PathVariable Long id, @Valid @RequestBody AmbulanceRequest request) {
        return ambulanceService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        ambulanceService.delete(id);
    }
}
