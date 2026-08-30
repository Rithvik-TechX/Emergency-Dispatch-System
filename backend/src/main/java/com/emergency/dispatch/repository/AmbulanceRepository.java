package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.Ambulance;
import com.emergency.dispatch.enums.AmbulanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AmbulanceRepository extends JpaRepository<Ambulance, Long> {

    List<Ambulance> findByStatus(AmbulanceStatus status);

    boolean existsByVehicleNumber(String vehicleNumber);
}
