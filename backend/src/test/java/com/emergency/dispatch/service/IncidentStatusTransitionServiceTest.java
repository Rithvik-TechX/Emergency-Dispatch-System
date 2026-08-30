package com.emergency.dispatch.service;

import com.emergency.dispatch.enums.IncidentStatus;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class IncidentStatusTransitionServiceTest {

    private final IncidentStatusTransitionService service = new IncidentStatusTransitionService();

    @Test
    void reportedCanTransitionToAssignedOrCancelled() {
        assertTrue(service.isValidTransition(IncidentStatus.REPORTED, IncidentStatus.ASSIGNED));
        assertTrue(service.isValidTransition(IncidentStatus.REPORTED, IncidentStatus.CANCELLED));
        assertFalse(service.isValidTransition(IncidentStatus.REPORTED, IncidentStatus.COMPLETED));
    }

    @Test
    void completedIsTerminal() {
        assertTrue(service.getAllowedTransitions(IncidentStatus.COMPLETED).isEmpty());
        assertFalse(service.isValidTransition(IncidentStatus.COMPLETED, IncidentStatus.REPORTED));
    }

    @Test
    void fullHappyPathTransitionsAreValid() {
        assertTrue(service.isValidTransition(IncidentStatus.ASSIGNED, IncidentStatus.DRIVER_ACCEPTED));
        assertTrue(service.isValidTransition(IncidentStatus.DRIVER_ACCEPTED, IncidentStatus.EN_ROUTE_TO_SCENE));
        assertTrue(service.isValidTransition(IncidentStatus.EN_ROUTE_TO_SCENE, IncidentStatus.ARRIVED_AT_SCENE));
        assertTrue(service.isValidTransition(IncidentStatus.ARRIVED_AT_SCENE, IncidentStatus.PATIENT_PICKED_UP));
        assertTrue(service.isValidTransition(IncidentStatus.PATIENT_PICKED_UP, IncidentStatus.EN_ROUTE_TO_HOSPITAL));
        assertTrue(service.isValidTransition(IncidentStatus.EN_ROUTE_TO_HOSPITAL, IncidentStatus.ARRIVED_AT_HOSPITAL));
        assertTrue(service.isValidTransition(IncidentStatus.ARRIVED_AT_HOSPITAL, IncidentStatus.PATIENT_HANDED_OVER));
        assertTrue(service.isValidTransition(IncidentStatus.PATIENT_HANDED_OVER, IncidentStatus.COMPLETED));
    }

    @Test
    void rejectedCanBeReassigned() {
        Set<IncidentStatus> allowed = service.getAllowedTransitions(IncidentStatus.REJECTED);
        assertTrue(allowed.contains(IncidentStatus.REASSIGNED));
    }
}
