package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.AmbulanceResponse;
import com.emergency.dispatch.dto.IncidentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public void notifyIncidentUpdate(IncidentResponse incident) {
        log.debug("Broadcasting incident update: {} status={}", incident.getId(), incident.getStatus());
        // Broadcast to all subscribers of the general incidents topic
        messagingTemplate.convertAndSend("/topic/incidents", incident);
        // Broadcast to incident-specific topic
        messagingTemplate.convertAndSend("/topic/incidents/" + incident.getId(), incident);
    }

    public void notifyAssignmentUpdate(Long ambulanceId, Map<String, Object> payload) {
        log.debug("Broadcasting assignment update for ambulance: {}", ambulanceId);
        messagingTemplate.convertAndSend("/topic/driver/" + ambulanceId, payload);
    }

    public void notifyHospitalUpdate(Long hospitalId, IncidentResponse incident) {
        log.debug("Broadcasting hospital update: {} for incident: {}", hospitalId, incident.getId());
        messagingTemplate.convertAndSend("/topic/hospital/" + hospitalId, incident);
    }

    public void notifyAmbulanceUpdate(AmbulanceResponse ambulance) {
        log.debug("Broadcasting ambulance update: {} status={}", ambulance.getId(), ambulance.getStatus());
        messagingTemplate.convertAndSend("/topic/ambulances", ambulance);
    }
}
