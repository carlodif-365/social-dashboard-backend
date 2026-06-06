package com.socialdashboard.controller;

import com.socialdashboard.dto.request.LoginRequest;
import com.socialdashboard.dto.request.RegisterRequest;
import com.socialdashboard.dto.response.AuthResponse;
import com.socialdashboard.service.impl.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * CONTROLLER: AuthController
 *
 * Gestisce gli endpoint di autenticazione.
 * Tutti gli endpoint sono pubblici (configurati in SecurityConfig).
 *
 * @RestController = @Controller + @ResponseBody:
 * ogni metodo restituisce direttamente il corpo della risposta JSON.
 *
 * @RequestMapping("/auth"): prefisso comune per tutti gli endpoint.
 * Con server.servlet.context-path=/api, il path completo è /api/auth/*.
 *
 * @Valid sui parametri attiva la validazione Bean Validation.
 * Se la validazione fallisce, Spring lancia MethodArgumentNotValidException
 * che viene gestita dal GlobalExceptionHandler.
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/auth/register
     * Registra un nuovo utente.
     *
     * Body JSON richiesto:
     * {
     *   "firstName": "Mario",
     *   "lastName": "Rossi",
     *   "email": "mario.rossi@email.com",
     *   "password": "password123",
     *   "birthDate": "1990-05-15"
     * }
     *
     * HTTP 201 Created in caso di successo.
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * POST /api/auth/login
     * Autentica un utente e restituisce i JWT.
     *
     * Body JSON:
     * {
     *   "email": "mario.rossi@email.com",
     *   "password": "password123"
     * }
     *
     * HTTP 200 OK con i token in caso di successo.
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * POST /api/auth/refresh
     * Ottieni un nuovo access token usando il refresh token.
     *
     * Header: Authorization: Bearer <refresh_token>
     */
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
        @RequestHeader("Authorization") String authHeader
    ) {
        String refreshToken = authHeader.substring(7); // Rimuovi "Bearer "
        return ResponseEntity.ok(authService.refreshToken(refreshToken));
    }
}
