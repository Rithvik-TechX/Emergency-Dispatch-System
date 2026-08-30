package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.Hospital;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalRepository extends JpaRepository<Hospital, Long> {
}
