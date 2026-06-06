package com.socialdashboard.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "likes",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_post_like",    columnNames = {"user_id", "post_id"}),
        @UniqueConstraint(name = "uk_user_comment_like", columnNames = {"user_id", "comment_id"})
    }
)
@Getter @Setter @NoArgsConstructor
public class Like {

    public enum ReactionType { LIKE, LOVE, HAHA, WOW, SAD, ANGRY }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ReactionType reactionType = ReactionType.LIKE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "post_id")
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "comment_id")
    private Comment comment;

    @PrePersist protected void onCreate() { createdAt = LocalDateTime.now(); }
}
