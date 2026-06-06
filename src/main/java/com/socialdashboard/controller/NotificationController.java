package com.socialdashboard.controller;

import com.socialdashboard.entity.Notification;
import com.socialdashboard.entity.User;
import com.socialdashboard.exception.ForbiddenException;
import com.socialdashboard.exception.ResourceNotFoundException;
import com.socialdashboard.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * CONTROLLER: NotificationController
 * Gestisce le notifiche dell'utente autenticato.
 */
@RestController
@RequestMapping("/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationRepository notificationRepository;
    public NotificationController(NotificationRepository notificationRepository) { this.notificationRepository = notificationRepository; }


    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> getNotifications(
        @AuthenticationPrincipal User currentUser,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        Page<Notification> notifications = notificationRepository
            .findByRecipientIdOrderByCreatedAtDesc(currentUser.getId(), PageRequest.of(page, size));
        return ResponseEntity.ok(notifications.map(this::mapToResponse));
    }

    @GetMapping("/unread")
    public ResponseEntity<Page<NotificationResponse>> getUnreadNotifications(
        @AuthenticationPrincipal User currentUser,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        Page<Notification> notifications = notificationRepository
            .findByRecipientIdAndReadFalseOrderByCreatedAtDesc(currentUser.getId(), PageRequest.of(page, size));
        return ResponseEntity.ok(notifications.map(this::mapToResponse));
    }

    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
        @AuthenticationPrincipal User currentUser
    ) {
        long count = notificationRepository.countByRecipientIdAndReadFalse(currentUser.getId());
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }

    @PatchMapping("/{id}/read")
    @Transactional
    public ResponseEntity<NotificationResponse> markAsRead(
        @PathVariable Long id,
        @AuthenticationPrincipal User currentUser
    ) {
        Notification notification = notificationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Notifica", id));

        if (!notification.getRecipient().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("Non puoi accedere a questa notifica");
        }

        notification.setRead(true);
        notificationRepository.save(notification);
        return ResponseEntity.ok(mapToResponse(notification));
    }

    @PatchMapping("/read-all")
    @Transactional
    public ResponseEntity<Map<String, String>> markAllAsRead(
        @AuthenticationPrincipal User currentUser
    ) {
        notificationRepository.markAllAsReadForUser(currentUser.getId());
        return ResponseEntity.ok(Map.of("message", "Tutte le notifiche segnate come lette"));
    }

    // ===================== DTO =====================

    public record NotificationResponse(
        Long id,
        String type,
        String message,
        boolean read,
        LocalDateTime createdAt,
        Long actorId,
        String actorName,
        String actorProfileImage,
        Long referencePostId
    ) {}

    private NotificationResponse mapToResponse(Notification n) {
        return new NotificationResponse(
            n.getId(),
            n.getType().name(),
            n.getMessage(),
            n.isRead(),
            n.getCreatedAt(),
            n.getActor() != null ? n.getActor().getId() : null,
            n.getActor() != null ? n.getActor().getFullName() : "Sistema",
            n.getActor() != null ? n.getActor().getProfileImageUrl() : null,
            n.getReferencePostId()
        );
    }
}
