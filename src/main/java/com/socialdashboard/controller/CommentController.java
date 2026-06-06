package com.socialdashboard.controller;

import com.socialdashboard.entity.*;
import com.socialdashboard.exception.ForbiddenException;
import com.socialdashboard.exception.ResourceNotFoundException;
import com.socialdashboard.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/posts/{postId}/comments")
public class CommentController {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final LikeRepository likeRepository;
    private final NotificationRepository notificationRepository;

    public CommentController(CommentRepository commentRepository, PostRepository postRepository,
                             LikeRepository likeRepository, NotificationRepository notificationRepository) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.likeRepository = likeRepository;
        this.notificationRepository = notificationRepository;
    }

    @GetMapping
    public ResponseEntity<Page<CommentResponse>> getComments(
        @PathVariable Long postId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        if (!postRepository.existsById(postId)) {
            throw new ResourceNotFoundException("Post", postId);
        }
        Page<Comment> comments = commentRepository.findTopLevelCommentsByPost(
            postId, PageRequest.of(page, size));
        return ResponseEntity.ok(comments.map(this::mapToResponse));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ResponseEntity<CommentResponse> addComment(
        @PathVariable Long postId,
        @Valid @RequestBody CommentRequest request,
        @AuthenticationPrincipal User currentUser
    ) {
        Post post = postRepository.findById(postId)
            .orElseThrow(() -> new ResourceNotFoundException("Post", postId));

        Comment comment = new Comment();
        comment.setContent(request.content());
        comment.setPost(post);
        comment.setAuthor(currentUser);

        if (request.parentId() != null) {
            Comment parent = commentRepository.findById(request.parentId())
                .orElseThrow(() -> new ResourceNotFoundException("Commento", request.parentId()));
            comment.setParent(parent);
        }

        Comment saved = commentRepository.save(comment);

        if (!post.getAuthor().getId().equals(currentUser.getId())) {
            Notification n = new Notification();
            n.setType(Notification.NotificationType.POST_COMMENT);
            n.setMessage(currentUser.getFullName() + " ha commentato il tuo post");
            n.setRecipient(post.getAuthor());
            n.setActor(currentUser);
            n.setReferencePostId(postId);
            notificationRepository.save(n);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(mapToResponse(saved));
    }

    @DeleteMapping("/{commentId}")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ResponseEntity<Map<String, String>> deleteComment(
        @PathVariable Long postId,
        @PathVariable Long commentId,
        @AuthenticationPrincipal User currentUser
    ) {
        Comment comment = commentRepository.findById(commentId)
            .orElseThrow(() -> new ResourceNotFoundException("Commento", commentId));

        boolean isOwner = comment.getAuthor().getId().equals(currentUser.getId());
        boolean isAdminOrMod = currentUser instanceof Admin || currentUser instanceof Moderator;

        if (!isOwner && !isAdminOrMod) {
            throw new ForbiddenException("Non puoi eliminare questo commento");
        }
        comment.setActive(false);
        commentRepository.save(comment);
        return ResponseEntity.ok(Map.of("message", "Commento eliminato"));
    }

    @PostMapping("/{commentId}/like")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ResponseEntity<Map<String, Object>> toggleCommentLike(
        @PathVariable Long commentId,
        @AuthenticationPrincipal User currentUser
    ) {
        Comment comment = commentRepository.findById(commentId)
            .orElseThrow(() -> new ResourceNotFoundException("Commento", commentId));

        var existing = likeRepository.findByUserIdAndCommentId(currentUser.getId(), commentId);
        boolean liked;
        if (existing.isPresent()) {
            likeRepository.deleteByUserIdAndCommentId(currentUser.getId(), commentId);
            liked = false;
        } else {
            Like like = new Like();
            like.setUser(currentUser);
            like.setComment(comment);
            like.setReactionType(Like.ReactionType.LIKE);
            likeRepository.save(like);
            liked = true;
        }
        return ResponseEntity.ok(Map.of("liked", liked));
    }

    // ===== DTOs =====

    public record CommentRequest(
        @NotBlank @Size(max = 500) String content,
        Long parentId
    ) {}

    public record CommentResponse(
        Long id, String content,
        Long authorId, String authorName, String authorProfileImage,
        LocalDateTime createdAt, long likesCount, int repliesCount, Long parentId
    ) {}

    private CommentResponse mapToResponse(Comment c) {
        return new CommentResponse(
            c.getId(), c.getContent(),
            c.getAuthor().getId(), c.getAuthor().getFullName(), c.getAuthor().getProfileImageUrl(),
            c.getCreatedAt(),
            likeRepository.countByCommentId(c.getId()),
            c.getReplies() != null ? c.getReplies().size() : 0,
            c.getParent() != null ? c.getParent().getId() : null
        );
    }
}
