package com.emergency.dispatch.service;

import com.emergency.dispatch.dto.LoginRequest;
import com.emergency.dispatch.dto.LoginResponse;
import com.emergency.dispatch.dto.UserResponse;
import com.emergency.dispatch.entity.User;
import com.emergency.dispatch.exception.ApiException;
import com.emergency.dispatch.mapper.EntityMapper;
import com.emergency.dispatch.repository.UserRepository;
import com.emergency.dispatch.security.JwtService;
import com.emergency.dispatch.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final EntityMapper mapper;

    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findByUsername(principal.getUsername())
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND));

        return LoginResponse.builder()
                .token(jwtService.generateToken(user))
                .user(mapper.toUserResponse(user))
                .build();
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UserPrincipal principal) {
        User user = userRepository.findByUsername(principal.getUsername())
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND));
        return mapper.toUserResponse(user);
    }
}
