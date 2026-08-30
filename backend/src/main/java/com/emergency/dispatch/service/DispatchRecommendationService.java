package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.AmbulanceResponse;
import com.emergency.dispatch.dto.DispatchRecommendationResponse;
import com.emergency.dispatch.dto.RankedAmbulanceResponse;
import com.emergency.dispatch.entity.Ambulance;
import com.emergency.dispatch.entity.Capability;
import com.emergency.dispatch.entity.EmergencyIncident;
import com.emergency.dispatch.enums.AmbulanceStatus;
import com.emergency.dispatch.exception.ApiException;
import com.emergency.dispatch.mapper.EntityMapper;
import com.emergency.dispatch.repository.AmbulanceRepository;
import com.emergency.dispatch.util.GeoUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DispatchRecommendationService {

    private final AmbulanceRepository ambulanceRepository;
    private final IncidentService incidentService;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public DispatchRecommendationResponse recommend(Long incidentId) {
        EmergencyIncident incident = incidentService.getEntity(incidentId);
        Capability required = incident.getRequiredCapability();

        List<Ambulance> available = ambulanceRepository.findByStatus(AmbulanceStatus.AVAILABLE);

        List<RankedAmbulanceResponse> ranked = available.stream()
                .filter(ambulance -> hasCapability(ambulance, required))
                .map(ambulance -> {
                    double distance = GeoUtils.haversineKm(
                            incident.getLatitude(), incident.getLongitude(),
                            ambulance.getLatitude(), ambulance.getLongitude());
                    return RankedAmbulanceResponse.builder()
                            .ambulance(mapper.toAmbulanceResponse(ambulance))
                            .distanceKm(round(distance))
                            .rank(0)
                            .build();
                })
                .sorted(Comparator.comparingDouble(RankedAmbulanceResponse::getDistanceKm))
                .toList();

        if (ranked.isEmpty()) {
            throw new ApiException(
                    "No available ambulance found with required capability: " + required.getCode(),
                    HttpStatus.NOT_FOUND);
        }

        List<RankedAmbulanceResponse> rankedWithPositions = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            RankedAmbulanceResponse entry = ranked.get(i);
            rankedWithPositions.add(RankedAmbulanceResponse.builder()
                    .ambulance(entry.getAmbulance())
                    .distanceKm(entry.getDistanceKm())
                    .rank(i + 1)
                    .build());
        }

        AmbulanceResponse recommended = rankedWithPositions.get(0).getAmbulance();

        return DispatchRecommendationResponse.builder()
                .incidentId(incidentId)
                .requiredCapability(mapper.toCapabilityResponse(required))
                .recommendedAmbulance(recommended)
                .distanceKm(rankedWithPositions.get(0).getDistanceKm())
                .rankedAlternatives(rankedWithPositions)
                .build();
    }

    private boolean hasCapability(Ambulance ambulance, Capability required) {
        return ambulance.getCapabilities().stream()
                .anyMatch(cap -> cap.getId().equals(required.getId()));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
