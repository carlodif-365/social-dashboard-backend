package com.socialdashboard.service.impl;

import com.socialdashboard.dto.response.UserResponse;
import com.socialdashboard.entity.*;
import com.socialdashboard.exception.BadRequestException;
import com.socialdashboard.exception.ResourceNotFoundException;
import com.socialdashboard.repository.NotificationRepository;
import com.socialdashboard.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final CloudinaryService cloudinaryService;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, NotificationRepository notificationRepository,
                       CloudinaryService cloudinaryService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.cloudinaryService = cloudinaryService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserResponse getPublicProfile(Long userId, User currentUser) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Utente", userId));
        return mapToResponse(user, currentUser);
    }

    @Transactional(readOnly = true)
    public UserResponse getMyProfile(User currentUser) {
        // Ricarica dal DB per avere tutte le lazy collections disponibili
        User fresh = userRepository.findById(currentUser.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Utente", currentUser.getId()));
        return mapToResponse(fresh, fresh);
    }

    @Transactional
    public UserResponse updateProfile(User currentUser, UpdateProfileRequest request) {
        User user = userRepository.findById(currentUser.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Utente", currentUser.getId()));
        if (request.firstName() != null) user.setFirstName(request.firstName());
        if (request.lastName() != null) user.setLastName(request.lastName());
        if (request.bio() != null) user.setBio(request.bio());
        if (request.birthDate() != null) user.setBirthDate(request.birthDate());
        if (request.phoneNumber() != null) user.setPhoneNumber(request.phoneNumber());
        if (user instanceof RegularUser ru) {
            if (request.website() != null) ru.setWebsite(request.website());
            if (request.location() != null) ru.setLocation(request.location());
        }
        return mapToResponse(userRepository.save(user), user);
    }

    @Transactional
    public UserResponse updateProfileImage(User currentUser, MultipartFile image) {
        String imageUrl = cloudinaryService.uploadProfileImage(image, currentUser.getId());
        User user = userRepository.findById(currentUser.getId()).orElseThrow();
        user.setProfileImageUrl(imageUrl);
        return mapToResponse(userRepository.save(user), user);
    }

    @Transactional
    public void changePassword(User currentUser, String oldPassword, String newPassword) {
        if (!passwordEncoder.matches(oldPassword, currentUser.getPassword())) {
            throw new BadRequestException("La password attuale non è corretta");
        }
        User user = userRepository.findById(currentUser.getId()).orElseThrow();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Transactional
    public boolean toggleFollow(User currentUser, Long targetUserId) {
        if (currentUser.getId().equals(targetUserId)) {
            throw new BadRequestException("Non puoi seguire te stesso");
        }

        /*
         * SOLUZIONE LazyInitializationException:
         * Ricarichiamo ENTRAMBI gli utenti dal DB dentro la transazione.
         * currentUser dal SecurityContext ha le lazy collections non inizializzate
         * perché è stato caricato in una sessione Hibernate precedente.
         * Ricaricandolo qui dentro la transazione @Transactional, la sessione
         * è aperta e le collections vengono caricate correttamente.
         */
        User follower = userRepository.findById(currentUser.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Utente", currentUser.getId()));
        User targetUser = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Utente", targetUserId));

        boolean isAlreadyFollowing = follower.getFollowing() != null
            && follower.getFollowing().contains(targetUser);

        if (isAlreadyFollowing) {
            follower.getFollowing().remove(targetUser);
            if (targetUser instanceof RegularUser ru)
                ru.setFollowersCount(Math.max(0, ru.getFollowersCount() - 1));
            if (follower instanceof RegularUser ru)
                ru.setFollowingCount(Math.max(0, ru.getFollowingCount() - 1));
        } else {
            if (follower.getFollowing() == null) follower.setFollowing(new java.util.HashSet<>());
            follower.getFollowing().add(targetUser);
            if (targetUser instanceof RegularUser ru)
                ru.setFollowersCount(ru.getFollowersCount() + 1);
            if (follower instanceof RegularUser ru)
                ru.setFollowingCount(ru.getFollowingCount() + 1);

            Notification notif = new Notification();
            notif.setType(Notification.NotificationType.NEW_FOLLOWER);
            notif.setMessage(follower.getFullName() + " ha iniziato a seguirti");
            notif.setRecipient(targetUser);
            notif.setActor(follower);
            notificationRepository.save(notif);
        }

        userRepository.save(follower);
        userRepository.save(targetUser);
        return !isAlreadyFollowing;
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> searchUsers(String query, User currentUser, Pageable pageable) {
        return userRepository.searchUsers(query, pageable)
            .map(u -> mapToResponse(u, currentUser));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getSuggestedUsers(User currentUser, int limit) {
        return userRepository.findSuggestedUsers(currentUser.getId(), PageRequest.of(0, limit))
            .stream()
            .map(u -> mapToResponse(u, currentUser))
            .toList();
    }

    @Transactional
    public void banUser(Long userId, User admin) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Utente", userId));
        user.setEnabled(false);
        userRepository.save(user);
        log.info("Utente {} bannato da {}", userId, admin.getEmail());
    }

    @Transactional
    public void unbanUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Utente", userId));
        user.setEnabled(true);
        userRepository.save(user);
    }

    public UserResponse mapToResponse(User user, User currentUser) {
        boolean isFollowing = false;
        if (currentUser != null && !currentUser.getId().equals(user.getId())
                && currentUser.getFollowing() != null) {
            try {
                isFollowing = currentUser.getFollowing().contains(user);
            } catch (Exception e) {
                isFollowing = false; // lazy load fallita — non critico
            }
        }

        long postsCount = 0, followersCount = 0, followingCount = 0;
        String website = null, location = null;
        if (user instanceof RegularUser ru) {
            postsCount = ru.getPostsCount();
            followersCount = ru.getFollowersCount();
            followingCount = ru.getFollowingCount();
            website = ru.getWebsite();
            location = ru.getLocation();
        }

        return UserResponse.builder()
            .id(user.getId())
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .email(user.getEmail())
            .profileImageUrl(user.getProfileImageUrl())
            .bio(user.getBio())
            .website(website)
            .location(location)
            .birthDate(user.getBirthDate())
            .role(user.getDiscriminatorValue())
            .registeredAt(user.getRegisteredAt())
            .lastLogin(user.getLastLogin())
            .enabled(user.isEnabled())
            .postsCount(postsCount)
            .followersCount(followersCount)
            .followingCount(followingCount)
            .isFollowing(isFollowing)
            .build();
    }

    public record UpdateProfileRequest(
        String firstName, String lastName, String bio,
        LocalDate birthDate, String phoneNumber,
        String website, String location
    ) {}
}
