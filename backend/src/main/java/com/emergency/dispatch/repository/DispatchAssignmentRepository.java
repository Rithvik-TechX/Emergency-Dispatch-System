package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.DispatchAssignment;
import com.emergency.dispatch.enums.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DispatchAssignmentRepository extends JpaRepository<DispatchAssignment, Long> {

    Optional<DispatchAssignment> findTopByIncidentIdOrderByAssignedAtDesc(Long incidentId);

    List<DispatchAssignment> findByAmbulanceIdOrderByAssignedAtDesc(Long ambulanceId);

    Optional<DispatchAssignment> findFirstByAmbulanceIdAndStatusInOrderByAssignedAtDesc(
            Long ambulanceId, Collection<AssignmentStatus> statuses);

    boolean existsByIncidentIdAndStatusIn(Long incidentId, Collection<AssignmentStatus> statuses);
}
