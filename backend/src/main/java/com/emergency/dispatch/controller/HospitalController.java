package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.HospitalRequest;
import com.emergency.dispatch.dto.HospitalResponse;
import com.emergency.dispatch.service.HospitalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/hospitals")
@RequiredArgsConstructor
public class HospitalController {

    private final HospitalService hospitalService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER', 'HOSPITAL_STAFF')")
    public List<HospitalResponse> getAll() {
        return hospitalService.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER', 'HOSPITAL_STAFF')")
    public HospitalResponse getById(@PathVariable Long id) {
        return hospitalService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public HospitalResponse create(@Valid @RequestBody HospitalRequest request) {
        return hospitalService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public HospitalResponse update(@PathVariable Long id, @Valid @RequestBody HospitalRequest request) {
        return hospitalService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        hospitalService.delete(id);
    }
}
