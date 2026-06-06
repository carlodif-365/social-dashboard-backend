package com.socialdashboard.controller;

import com.socialdashboard.dto.response.UserResponse;
import com.socialdashboard.entity.*;
import com.socialdashboard.exception.ResourceNotFoundException;
import com.socialdashboard.repository.PostRepository;
import com.socialdashboard.repository.UserRepository;
import com.socialdashboard.service.impl.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * CONTROLLER: AdminController
 *
 * Endpoint riservati agli ADMIN (e alcuni ai MODERATOR).
 * Protetti da @PreAuthorize("hasRole('ADMIN')") o hasAnyRole.
 *
 * Funzionalità:
 * - Statistiche globali della piattaforma
 * - Gestione utenti (ban, unban, promozione a moderatore)
 * - Lista utenti bannati
 * - Utenti più attivi
 * - Statistiche post per tipo
 *
 * Prefisso /admin/** → solo ADMIN (da SecurityConfig)
 * Prefisso /moderation/** → ADMIN + MODERATOR
 */
@RestController
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    // ===================== STATISTICHE (solo ADMIN) =====================

    /**
     * GET /api/admin/stats
     * Dashboard statistiche globali.
     *
     * Restituisce:
     * - totale utenti per ruolo
     * - totale post attivi per tipo
     * - utenti più attivi (per post)
     */
    @GetMapping("/admin/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();

        // Conta utenti per ruolo (query JPQL con GROUP BY)
        List<Object[]> usersByRole = userRepository.countUsersByRole();
        Map<String, Long> roleStats = new HashMap<>();
        for (Object[] row : usersByRole) {
            // row[0] = Class (es. RegularUser.class), row[1] = count
            String roleName = ((Class<?>) row[0]).getSimpleName();
            roleStats.put(roleName, (Long) row[1]);
        }
        stats.put("usersByRole", roleStats);
        stats.put("totalUsers", userRepository.count());

        // Conta post per tipo (TEXT, IMAGE, VIDEO, ...)
        List<Object[]> postsByType = postRepository.countPostsByType();
        Map<String, Long> typeStats = new HashMap<>();
        for (Object[] row : postsByType) {
            typeStats.put(((Post.PostType) row[0]).name(), (Long) row[1]);
        }
        stats.put("postsByType", typeStats);

        // Top 5 utenti più attivi
        List<String> mostActive = userRepository.findMostActiveUsers(5)
            .stream()
            .map(u -> u.getFullName() + " (" + u.getEmail() + ")")
            .collect(Collectors.toList());
        stats.put("mostActiveUsers", mostActive);

        return ResponseEntity.ok(stats);
    }

    /**
     * GET /api/admin/users/banned?page=0&size=10
     * Lista utenti bannati (con paginazione).
     */
    @GetMapping("/admin/users/banned")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<UserResponse>> getBannedUsers(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @AuthenticationPrincipal User currentUser
    ) {
        Page<User> banned = userRepository.findByEnabledFalse(PageRequest.of(page, size));
        // Riutilizziamo il metodo mapToResponse di UserService tramite getPublicProfile
        return ResponseEntity.ok(banned.map(u -> userService.getPublicProfile(u.getId(), currentUser)));
    }

    /**
     * POST /api/admin/users/{id}/ban
     * Banna un utente (disabilita l'account).
     */
    @PostMapping("/admin/users/{id}/ban")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> banUser(
        @PathVariable Long id,
        @AuthenticationPrincipal User admin
    ) {
        userService.banUser(id, admin);
        return ResponseEntity.ok(Map.of("message", "Utente " + id + " bannato con successo"));
    }

    /**
     * POST /api/admin/users/{id}/unban
     * Riabilita un utente bannato.
     */
    @PostMapping("/admin/users/{id}/unban")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> unbanUser(@PathVariable Long id) {
        userService.unbanUser(id);
        return ResponseEntity.ok(Map.of("message", "Utente " + id + " riabilitato"));
    }

    /**
     * POST /api/admin/users/{id}/promote-moderator
     * Promuove un RegularUser a Moderator.
     *
     * In JPA con SINGLE_TABLE inheritance, cambiare il discriminatore
     * richiede di creare un nuovo record Moderator con gli stessi dati.
     * Qui aggiorniamo direttamente la colonna "role" con una query nativa.
     */
    @PostMapping("/admin/users/{id}/promote-moderator")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, String>> promoteToModerator(@PathVariable Long id) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Utente", id));

        if (!(user instanceof RegularUser)) {
            return ResponseEntity.badRequest()
                .body(Map.of("message", "Solo un RegularUser può essere promosso a Moderator"));
        }

        // Aggiorna direttamente la colonna discriminatrice con query nativa
        userRepository.promoteToModerator(id);

        return ResponseEntity.ok(Map.of("message", "Utente " + id + " promosso a Moderator"));
    }

    // ===================== MODERAZIONE (ADMIN + MODERATOR) =====================

    /**
     * GET /api/moderation/posts/reported?page=0&size=10
     * Post segnalati (in questa implementazione: post con più commenti negativi).
     * Simulato con i post più recenti per semplicità.
     */
    @GetMapping("/moderation/users")
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public ResponseEntity<Page<UserResponse>> getAllUsers(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(required = false) String search,
        @AuthenticationPrincipal User currentUser
    ) {
        if (search != null && !search.isBlank()) {
            return ResponseEntity.ok(userService.searchUsers(search, currentUser, PageRequest.of(page, size)));
        }
        Page<User> users = userRepository.findAll(PageRequest.of(page, size));
        return ResponseEntity.ok(users.map(u -> userService.getPublicProfile(u.getId(), currentUser)));
    }
}
