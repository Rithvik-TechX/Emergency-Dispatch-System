package com.emergency.dispatch.dto;

import lombok.Data;

@Data
public class AssignAmbulanceRequest {

    /** If null, the system assigns the recommended nearest ambulance. */
    private Long ambulanceId;

    private String notes;
}
