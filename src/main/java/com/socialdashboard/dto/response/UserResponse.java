package com.socialdashboard.dto.response;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @Builder
public class UserResponse {
    private Long          id;
    private String        firstName;
    private String        lastName;
    private String        email;
    private String        profileImageUrl;
    private String        bio;
    private String        website;
    private String        location;
    private LocalDate     birthDate;
    private String        role;
    private LocalDateTime registeredAt;
    private LocalDateTime lastLogin;
    private boolean       enabled;
    private long          postsCount;
    private long          followersCount;
    private long          followingCount;
    private boolean       isFollowing;
}
