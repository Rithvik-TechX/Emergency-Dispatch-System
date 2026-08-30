package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.AmbulanceRequest;
import com.emergency.dispatch.dto.AmbulanceResponse;
import com.emergency.dispatch.entity.Ambulance;
import com.emergency.dispatch.entity.Capability;
import com.emergency.dispatch.exception.ApiException;
import com.emergency.dispatch.mapper.EntityMapper;
import com.emergency.dispatch.repository.AmbulanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AmbulanceService {

    private final AmbulanceRepository ambulanceRepository;
    private final CapabilityService capabilityService;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public List<AmbulanceResponse> findAll() {
        return ambulanceRepository.findAll().stream()
                .map(mapper::toAmbulanceResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AmbulanceResponse findById(Long id) {
        return mapper.toAmbulanceResponse(getEntity(id));
    }

    @Transactional
    public AmbulanceResponse create(AmbulanceRequest request) {
        if (ambulanceRepository.existsByVehicleNumber(request.getVehicleNumber())) {
            throw new ApiException("Vehicle number already exists: " + request.getVehicleNumber(),
                    HttpStatus.CONFLICT);
        }

        Ambulance ambulance = Ambulance.builder()
                .vehicleNumber(request.getVehicleNumber())
                .status(request.getStatus())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .capabilities(resolveCapabilities(request.getCapabilityIds()))
                .build();

        return mapper.toAmbulanceResponse(ambulanceRepository.save(ambulance));
    }

    @Transactional
    public AmbulanceResponse update(Long id, AmbulanceRequest request) {
        Ambulance ambulance = getEntity(id);

        if (!ambulance.getVehicleNumber().equals(request.getVehicleNumber())
                && ambulanceRepository.existsByVehicleNumber(request.getVehicleNumber())) {
            throw new ApiException("Vehicle number already exists: " + request.getVehicleNumber(),
                    HttpStatus.CONFLICT);
        }

        ambulance.setVehicleNumber(request.getVehicleNumber());
        ambulance.setStatus(request.getStatus());
        ambulance.setLatitude(request.getLatitude());
        ambulance.setLongitude(request.getLongitude());
        ambulance.setCapabilities(resolveCapabilities(request.getCapabilityIds()));

        return mapper.toAmbulanceResponse(ambulanceRepository.save(ambulance));
    }

    @Transactional
    public void delete(Long id) {
        if (!ambulanceRepository.existsById(id)) {
            throw new ApiException("Ambulance not found: " + id, HttpStatus.NOT_FOUND);
        }
        ambulanceRepository.deleteById(id);
    }

    public Ambulance getEntity(Long id) {
        return ambulanceRepository.findById(id)
                .orElseThrow(() -> new ApiException("Ambulance not found: " + id, HttpStatus.NOT_FOUND));
    }

    private Set<Capability> resolveCapabilities(Set<Long> capabilityIds) {
        Set<Capability> capabilities = new HashSet<>();
        for (Long capabilityId : capabilityIds) {
            capabilities.add(capabilityService.findById(capabilityId));
        }
        return capabilities;
    }
}
