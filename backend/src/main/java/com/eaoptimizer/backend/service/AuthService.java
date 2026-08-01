package com.eaoptimizer.backend.service;

import com.eaoptimizer.backend.dto.auth.AuthResponse;
import com.eaoptimizer.backend.dto.auth.LoginRequest;
import com.eaoptimizer.backend.dto.auth.RegisterRequest;
import com.eaoptimizer.backend.entity.User;
import com.eaoptimizer.backend.exception.BusinessRuleException;
import com.eaoptimizer.backend.repository.UserRepository;
import com.eaoptimizer.backend.security.CustomUserDetails;
import com.eaoptimizer.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-22: registration + role-based login. Registration is intentionally
 * self-service for all roles here (a real institution would likely gate
 * FACULTY/ADMIN/HOD creation behind an existing admin, but the SRS doesn't
 * specify an invitation flow, so this keeps the demo usable out of the box;
 * see README for how to lock this down for a real deployment).
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final AuditLogService auditLogService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessRuleException("An account with this email already exists");
        }

        User user = User.builder()
                .name(request.name())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(request.role())
                .department(request.department())
                .semester(request.semester())
                .enabled(true)
                .build();

        user = userRepository.save(user);

        auditLogService.log("USER_REGISTERED", user, "USER", user.getId().toString(),
                "Role: " + user.getRole());

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        // Delegates credential checking to Spring Security's AuthenticationManager
        // (via the DaoAuthenticationProvider configured in SecurityConfig) rather
        // than manually comparing passwords here, so BCrypt comparison and
        // account-enabled checks stay in one place.
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessRuleException("Invalid email or password"));

        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        CustomUserDetails userDetails = new CustomUserDetails(user);
        String token = jwtService.generateToken(userDetails, user.getId(), user.getRole().name());

        return new AuthResponse(
                token,
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getDepartment(),
                user.getSemester()
        );
    }
}
