package com.socialdashboard.controller;

import com.socialdashboard.dto.response.UserResponse;
import com.socialdashboard.entity.User;
import com.socialdashboard.service.impl.UserService;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * CONTROLLER: UserController
 *
 * Gestisce il profilo utente, le relazioni di follow e la ricerca.
 *
 * Nota su MediaType.MULTIPART_FORM_DATA_VALUE:
 * L'upload dell'immagine profilo usa multipart/form-data
 * perché deve trasportare un file binario insieme a metadati.
 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * GET /api/users/me
     * Profilo completo dell'utente autenticato (include dati privati).
     */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserResponse> getMyProfile(
        @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(userService.getMyProfile(currentUser));
    }

    /**
     * GET /api/users/{id}/profile
     * Profilo pubblico di un utente. Accessibile senza autenticazione.
     */
    @GetMapping("/{id}/profile")
    public ResponseEntity<UserResponse> getPublicProfile(
        @PathVariable Long id,
        @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(userService.getPublicProfile(id, currentUser));
    }

    /**
     * PUT /api/users/me
     * Aggiorna il profilo dell'utente autenticato.
     *
     * Body JSON (tutti i campi opzionali):
     * {
     *   "firstName": "Mario",
     *   "bio": "Sviluppatore Java",
     *   "location": "Milano"
     * }
     */
    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserResponse> updateProfile(
        @RequestBody UserService.UpdateProfileRequest request,
        @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(userService.updateProfile(currentUser, request));
    }

    /**
     * PATCH /api/users/me/profile-image
     * Aggiorna l'immagine di profilo via Cloudinary.
     *
     * Richiede multipart/form-data con il campo "image".
     * Content-Type: multipart/form-data
     */
    @PatchMapping(value = "/me/profile-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserResponse> updateProfileImage(
        @RequestPart("image") MultipartFile image,
        @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(userService.updateProfileImage(currentUser, image));
    }

    /**
     * PATCH /api/users/me/password
     * Cambio password.
     *
     * Body JSON:
     * {
     *   "oldPassword": "vecchiaPassword123",
     *   "newPassword": "nuovaPassword456"
     * }
     */
    @PatchMapping("/me/password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, String>> changePassword(
        @RequestBody ChangePasswordRequest request,
        @AuthenticationPrincipal User currentUser
    ) {
        userService.changePassword(currentUser, request.oldPassword(), request.newPassword());
        return ResponseEntity.ok(Map.of("message", "Password aggiornata con successo"));
    }

    /**
     * POST /api/users/{id}/follow
     * Segui/smetti di seguire un utente (toggle).
     * Restituisce:
     * { "following": true, "message": "Hai iniziato a seguire Mario Rossi" }
     */
    @PostMapping("/{id}/follow")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> toggleFollow(
        @PathVariable Long id,
        @AuthenticationPrincipal User currentUser
    ) {
        boolean nowFollowing = userService.toggleFollow(currentUser, id);
        return ResponseEntity.ok(Map.of(
            "following", nowFollowing,
            "message", nowFollowing ? "Hai iniziato a seguire questo utente" : "Hai smesso di seguire questo utente"
        ));
    }

    /**
     * GET /api/users/search?q=mario&page=0&size=10
     * Ricerca utenti per nome o email.
     */
    @GetMapping("/search")
    public ResponseEntity<Page<UserResponse>> searchUsers(
        @RequestParam String q,
        @AuthenticationPrincipal User currentUser,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(userService.searchUsers(q, currentUser, pageable));
    }

    /**
     * GET /api/users/suggested?limit=5
     * Utenti suggeriti (non ancora seguiti dall'utente corrente).
     */
    @GetMapping("/suggested")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<UserResponse>> getSuggestedUsers(
        @RequestParam(defaultValue = "5") int limit,
        @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(userService.getSuggestedUsers(currentUser, Math.min(limit, 20)));
    }

    // Record inline per il DTO del cambio password
    public record ChangePasswordRequest(String oldPassword, String newPassword) {}
}
