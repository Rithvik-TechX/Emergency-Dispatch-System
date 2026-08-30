package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.LoginRequest;
import com.emergency.dispatch.dto.LoginResponse;
import com.emergency.dispatch.dto.UserResponse;
import com.emergency.dispatch.security.SecurityUtils;
import com.emergency.dispatch.security.UserPrincipal;
import com.emergency.dispatch.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserResponse me() {
        UserPrincipal principal = SecurityUtils.getCurrentUser();
        return authService.getCurrentUser(principal);
    }
}
