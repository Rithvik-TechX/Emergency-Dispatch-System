package com.emergency.dispatch.dto;

import com.emergency.dispatch.enums.RoleType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserResponse {

    private Long id;
    private String username;
    private String fullName;
    private RoleType role;
    private Long hospitalId;
    private Long ambulanceId;
}
