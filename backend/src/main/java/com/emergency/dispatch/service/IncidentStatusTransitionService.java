package com.emergency.dispatch.service;

import com.emergency.dispatch.enums.IncidentStatus;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Service
public class IncidentStatusTransitionService {

    private final Map<IncidentStatus, Set<IncidentStatus>> allowedTransitions;

    public IncidentStatusTransitionService() {
        allowedTransitions = new EnumMap<>(IncidentStatus.class);

        allowedTransitions.put(IncidentStatus.REPORTED,
                EnumSet.of(IncidentStatus.ASSIGNED, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.ASSIGNED,
                EnumSet.of(IncidentStatus.DRIVER_ACCEPTED, IncidentStatus.REJECTED,
                        IncidentStatus.REASSIGNED, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.DRIVER_ACCEPTED,
                EnumSet.of(IncidentStatus.EN_ROUTE_TO_SCENE, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.EN_ROUTE_TO_SCENE,
                EnumSet.of(IncidentStatus.ARRIVED_AT_SCENE, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.ARRIVED_AT_SCENE,
                EnumSet.of(IncidentStatus.PATIENT_PICKED_UP, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.PATIENT_PICKED_UP,
                EnumSet.of(IncidentStatus.EN_ROUTE_TO_HOSPITAL, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.EN_ROUTE_TO_HOSPITAL,
                EnumSet.of(IncidentStatus.ARRIVED_AT_HOSPITAL, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.ARRIVED_AT_HOSPITAL,
                EnumSet.of(IncidentStatus.PATIENT_HANDED_OVER, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.PATIENT_HANDED_OVER,
                EnumSet.of(IncidentStatus.COMPLETED, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.REASSIGNED,
                EnumSet.of(IncidentStatus.ASSIGNED, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.REJECTED,
                EnumSet.of(IncidentStatus.REASSIGNED, IncidentStatus.CANCELLED));

        allowedTransitions.put(IncidentStatus.COMPLETED, EnumSet.noneOf(IncidentStatus.class));
        allowedTransitions.put(IncidentStatus.CANCELLED, EnumSet.noneOf(IncidentStatus.class));
    }

    public boolean isValidTransition(IncidentStatus from, IncidentStatus to) {
        if (from == to) {
            return false;
        }
        Set<IncidentStatus> allowed = allowedTransitions.getOrDefault(from, EnumSet.noneOf(IncidentStatus.class));
        return allowed.contains(to);
    }

    public Set<IncidentStatus> getAllowedTransitions(IncidentStatus current) {
        return allowedTransitions.getOrDefault(current, EnumSet.noneOf(IncidentStatus.class));
    }
}
