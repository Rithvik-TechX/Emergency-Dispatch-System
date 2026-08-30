package com.emergency.dispatch.entity;

import com.emergency.dispatch.enums.AmbulanceStatus;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "ambulances")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ambulance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String vehicleNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AmbulanceStatus status;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "ambulance_capabilities",
            joinColumns = @JoinColumn(name = "ambulance_id"),
            inverseJoinColumns = @JoinColumn(name = "capability_id")
    )
    @Builder.Default
    private Set<Capability> capabilities = new HashSet<>();
}
