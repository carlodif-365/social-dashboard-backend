package com.socialdashboard.dto.response;

import com.socialdashboard.entity.Post;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data @Builder
public class PostResponse {
    private Long              id;
    private String            content;
    private Post.PostType     type;
    private Post.Visibility   visibility;
    private LocalDateTime     createdAt;
    private LocalDateTime     updatedAt;
    private long              viewsCount;
    private Long              authorId;
    private String            authorName;
    private String            authorProfileImage;
    private long              likesCount;
    private long              commentsCount;
    private List<String>      hashtags;
    private List<String>      mediaUrls;
    private boolean           likedByCurrentUser;
    private String            currentUserReaction;
}
