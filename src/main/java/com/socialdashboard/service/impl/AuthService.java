package com.socialdashboard.service.impl;

import com.socialdashboard.dto.request.LoginRequest;
import com.socialdashboard.dto.request.RegisterRequest;
import com.socialdashboard.dto.response.AuthResponse;
import com.socialdashboard.entity.RegularUser;
import com.socialdashboard.entity.User;
import com.socialdashboard.exception.BadRequestException;
import com.socialdashboard.exception.DuplicateResourceException;
import com.socialdashboard.repository.UserRepository;
import com.socialdashboard.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil, AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email già registrata: " + request.getEmail());
        }
        RegularUser user = new RegularUser();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail().toLowerCase().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setBirthDate(request.getBirthDate());
        user.setBio(request.getBio());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setEnabled(true);
        user.setAccountNonLocked(true);
        if (request.getWebsite() != null)  user.setWebsite(request.getWebsite());
        if (request.getLocation() != null) user.setLocation(request.getLocation());

        User savedUser = userRepository.save(user);
        log.info("Nuovo utente registrato: {} id={}", savedUser.getEmail(), savedUser.getId());
        return buildAuthResponse(savedUser, jwtUtil.generateToken(savedUser), jwtUtil.generateRefreshToken(savedUser));
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        User user = userRepository.findByEmail(request.getEmail()).orElseThrow();
        userRepository.updateLastLogin(user.getId(), LocalDateTime.now());
        log.info("Login: {}", user.getEmail());
        return buildAuthResponse(user, jwtUtil.generateToken(user), jwtUtil.generateRefreshToken(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse refreshToken(String refreshToken) {
        String email = jwtUtil.extractUsername(refreshToken);
        User user = userRepository.findByEmail(email).orElseThrow();
        if (!jwtUtil.isTokenValid(refreshToken, user)) {
            throw new BadRequestException("Refresh token non valido o scaduto");
        }
        return buildAuthResponse(user, jwtUtil.generateToken(user), refreshToken);
    }

    private AuthResponse buildAuthResponse(User user, String accessToken, String refreshToken) {
        return AuthResponse.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .tokenType("Bearer")
            .userId(user.getId())
            .email(user.getEmail())
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .profileImageUrl(user.getProfileImageUrl())
            .role(user.getDiscriminatorValue())
            .registeredAt(user.getRegisteredAt())
            .build();
    }
}
