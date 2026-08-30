package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.HospitalRequest;
import com.emergency.dispatch.dto.HospitalResponse;
import com.emergency.dispatch.entity.Hospital;
import com.emergency.dispatch.exception.ApiException;
import com.emergency.dispatch.mapper.EntityMapper;
import com.emergency.dispatch.repository.HospitalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HospitalService {

    private final HospitalRepository hospitalRepository;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public List<HospitalResponse> findAll() {
        return hospitalRepository.findAll().stream()
                .map(mapper::toHospitalResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public HospitalResponse findById(Long id) {
        return mapper.toHospitalResponse(getEntity(id));
    }

    @Transactional
    public HospitalResponse create(HospitalRequest request) {
        Hospital hospital = Hospital.builder()
                .name(request.getName())
                .address(request.getAddress())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .phone(request.getPhone())
                .build();

        return mapper.toHospitalResponse(hospitalRepository.save(hospital));
    }

    @Transactional
    public HospitalResponse update(Long id, HospitalRequest request) {
        Hospital hospital = getEntity(id);
        hospital.setName(request.getName());
        hospital.setAddress(request.getAddress());
        hospital.setLatitude(request.getLatitude());
        hospital.setLongitude(request.getLongitude());
        hospital.setPhone(request.getPhone());

        return mapper.toHospitalResponse(hospitalRepository.save(hospital));
    }

    @Transactional
    public void delete(Long id) {
        if (!hospitalRepository.existsById(id)) {
            throw new ApiException("Hospital not found: " + id, HttpStatus.NOT_FOUND);
        }
        hospitalRepository.deleteById(id);
    }

    public Hospital getEntity(Long id) {
        return hospitalRepository.findById(id)
                .orElseThrow(() -> new ApiException("Hospital not found: " + id, HttpStatus.NOT_FOUND));
    }
}
