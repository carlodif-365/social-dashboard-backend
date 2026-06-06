package com.socialdashboard.dto.response;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data @Builder
public class AuthResponse {
    private String        accessToken;
    private String        refreshToken;
    @Builder.Default
    private String        tokenType = "Bearer";
    private Long          userId;
    private String        email;
    private String        firstName;
    private String        lastName;
    private String        profileImageUrl;
    private String        role;
    private LocalDateTime registeredAt;
}
