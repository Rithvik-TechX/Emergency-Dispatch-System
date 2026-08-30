package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.EmergencyIncident;
import com.emergency.dispatch.enums.IncidentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface EmergencyIncidentRepository extends JpaRepository<EmergencyIncident, Long> {

    List<EmergencyIncident> findByHospitalId(Long hospitalId);

    List<EmergencyIncident> findByHospitalIdAndStatusNotIn(Long hospitalId, Collection<IncidentStatus> statuses);
}
