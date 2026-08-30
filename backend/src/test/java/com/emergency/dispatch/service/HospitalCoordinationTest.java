package com.emergency.dispatch.service;

import com.emergency.dispatch.enums.IncidentStatus;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HospitalCoordinationTest {

    private final IncidentStatusTransitionService transitionService = new IncidentStatusTransitionService();

    @Test
    void hospitalLegTransitionsAreValid() {
        assertTrue(transitionService.isValidTransition(
                IncidentStatus.PATIENT_PICKED_UP, IncidentStatus.EN_ROUTE_TO_HOSPITAL));
        assertTrue(transitionService.isValidTransition(
                IncidentStatus.EN_ROUTE_TO_HOSPITAL, IncidentStatus.ARRIVED_AT_HOSPITAL));
        assertTrue(transitionService.isValidTransition(
                IncidentStatus.ARRIVED_AT_HOSPITAL, IncidentStatus.PATIENT_HANDED_OVER));
        assertTrue(transitionService.isValidTransition(
                IncidentStatus.PATIENT_HANDED_OVER, IncidentStatus.COMPLETED));
    }

    @Test
    void hospitalStaffCanOnlyHandoverFromArrivedAtHospital() {
        Set<IncidentStatus> fromArrived = transitionService.getAllowedTransitions(IncidentStatus.ARRIVED_AT_HOSPITAL);
        assertTrue(fromArrived.contains(IncidentStatus.PATIENT_HANDED_OVER));
        assertFalse(fromArrived.contains(IncidentStatus.COMPLETED));

        Set<IncidentStatus> fromEnRoute = transitionService.getAllowedTransitions(IncidentStatus.EN_ROUTE_TO_HOSPITAL);
        assertFalse(fromEnRoute.contains(IncidentStatus.PATIENT_HANDED_OVER));
    }

    @Test
    void completedIncidentCannotProgressFurther() {
        assertTrue(transitionService.getAllowedTransitions(IncidentStatus.COMPLETED).isEmpty());
        assertFalse(transitionService.isValidTransition(IncidentStatus.COMPLETED, IncidentStatus.REPORTED));
    }
}
