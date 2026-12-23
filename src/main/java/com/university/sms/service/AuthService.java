package com.university.sms.service;

import com.university.sms.dto.*;
import com.university.sms.exception.BadRequestException;
import com.university.sms.model.User;
import com.university.sms.security.JwtService;
import com.university.sms.security.SecurityUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService, UserService userService,
                       PasswordEncoder passwordEncoder, AuditService auditService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    /** Checks the username + password (BCrypt) and returns a signed JWT. */
    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(req.username(), req.password()));
        User user = userService.getByUsername(req.username());
        String token = jwtService.generateToken(user.getUsername(), user.getRole().name());
        auditService.record(user.getUsername(), "LOGIN", "User", String.valueOf(user.getId()), "Successful login", null);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), user.getUsername(), user.getFullName(),
                user.getRole().name());
    }

    public UserResponse register(RegisterRequest req) {
        return UserResponse.from(userService.createAccount(req.username(), req.password(), req.fullName(),
                req.email(), req.role()));
    }

    public UserResponse me() {
        return UserResponse.from(userService.getByUsername(SecurityUtils.currentUsername()));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest req) {
        User user = userService.getByUsername(SecurityUtils.currentUsername());
        if (!passwordEncoder.matches(req.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(req.newPassword()));
    }
}
