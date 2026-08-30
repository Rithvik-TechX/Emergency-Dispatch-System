package com.emergency.dispatch.config;

import com.emergency.dispatch.entity.*;
import com.emergency.dispatch.enums.AmbulanceStatus;
import com.emergency.dispatch.enums.RoleType;
import com.emergency.dispatch.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final CapabilityRepository capabilityRepository;
    private final HospitalRepository hospitalRepository;
    private final AmbulanceRepository ambulanceRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        Capability bls = seedCapability("BLS", "Basic Life Support", "Standard ambulance with basic medical equipment");
        seedCapability("ALS", "Advanced Life Support", "Ambulance with advanced cardiac and trauma equipment");
        seedCapability("ICU", "Mobile ICU", "Critical care transport with ventilator and monitoring");

        Hospital hospital = seedHospital();
        Ambulance ambulance = seedAmbulance(bls);

        seedUser("admin", "admin123", "System Admin", RoleType.ADMIN, null, null);
        seedUser("dispatcher", "dispatch123", "Demo Dispatcher", RoleType.DISPATCHER, null, null);
        seedUser("driver1", "driver123", "Demo Driver", RoleType.DRIVER, null, ambulance);
        seedUser("hospital1", "hospital123", "Demo Hospital Staff", RoleType.HOSPITAL_STAFF, hospital, null);
    }

    private Capability seedCapability(String code, String name, String description) {
        return capabilityRepository.findByCode(code).orElseGet(() ->
                capabilityRepository.save(Capability.builder()
                        .code(code)
                        .name(name)
                        .description(description)
                        .build()));
    }

    private Hospital seedHospital() {
        if (hospitalRepository.count() > 0) {
            return hospitalRepository.findAll().get(0);
        }
        return hospitalRepository.save(Hospital.builder()
                .name("City General Hospital")
                .address("123 Medical District, New Delhi")
                .latitude(28.5355)
                .longitude(77.3910)
                .phone("+91-11-23456789")
                .build());
    }

    private Ambulance seedAmbulance(Capability bls) {
        if (ambulanceRepository.existsByVehicleNumber("DL-01-AB-1234")) {
            return ambulanceRepository.findAll().stream()
                    .filter(a -> "DL-01-AB-1234".equals(a.getVehicleNumber()))
                    .findFirst()
                    .orElseThrow();
        }
        return ambulanceRepository.save(Ambulance.builder()
                .vehicleNumber("DL-01-AB-1234")
                .status(AmbulanceStatus.AVAILABLE)
                .latitude(28.6200)
                .longitude(77.2100)
                .capabilities(Set.of(bls))
                .build());
    }

    private void seedUser(String username, String password, String fullName, RoleType role,
                          Hospital hospital, Ambulance ambulance) {
        if (userRepository.findByUsername(username).isPresent()) {
            return;
        }
        userRepository.save(User.builder()
                .username(username)
                .password(passwordEncoder.encode(password))
                .fullName(fullName)
                .role(role)
                .hospital(hospital)
                .ambulance(ambulance)
                .build());
    }
}
