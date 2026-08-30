package com.emergency.dispatch.service;

import com.emergency.dispatch.entity.Capability;
import com.emergency.dispatch.exception.ApiException;
import com.emergency.dispatch.repository.CapabilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CapabilityService {

    private final CapabilityRepository capabilityRepository;

    public List<Capability> findAll() {
        return capabilityRepository.findAll();
    }

    public Capability findById(Long id) {
        return capabilityRepository.findById(id)
                .orElseThrow(() -> new ApiException("Capability not found: " + id, HttpStatus.NOT_FOUND));
    }
}
