package com.socialdashboard.service.impl;

import com.socialdashboard.dto.request.PostRequest;
import com.socialdashboard.dto.response.PostResponse;
import com.socialdashboard.entity.*;
import com.socialdashboard.exception.ForbiddenException;
import com.socialdashboard.exception.ResourceNotFoundException;
import com.socialdashboard.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PostService {

    private static final Logger log = LoggerFactory.getLogger(PostService.class);

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final HashtagRepository hashtagRepository;
    private final LikeRepository likeRepository;
    private final NotificationRepository notificationRepository;

    public PostService(PostRepository postRepository, UserRepository userRepository,
                       HashtagRepository hashtagRepository, LikeRepository likeRepository,
                       NotificationRepository notificationRepository) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.hashtagRepository = hashtagRepository;
        this.likeRepository = likeRepository;
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public PostResponse createPost(PostRequest request, User currentUser) {
        Post post = new Post();
        post.setContent(request.getContent());
        post.setType(request.getType() != null ? request.getType() : Post.PostType.TEXT);
        post.setVisibility(request.getVisibility() != null ? request.getVisibility() : Post.Visibility.PUBLIC);
        post.setOriginalUrl(request.getOriginalUrl());
        post.setAuthor(currentUser);

        if (request.getHashtags() != null && !request.getHashtags().isEmpty()) {
            post.setHashtags(new HashSet<>(processHashtags(request.getHashtags())));
        }

        Post savedPost = postRepository.save(post);

        if (currentUser instanceof RegularUser regularUser) {
            regularUser.setPostsCount(regularUser.getPostsCount() + 1);
            userRepository.save(regularUser);
        }

        log.info("Post creato: id={} da user={}", savedPost.getId(), currentUser.getEmail());
        return mapToResponse(savedPost, currentUser);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getFeed(User currentUser, Pageable pageable) {
        return postRepository.findFeedForUser(currentUser.getId(), pageable)
            .map(post -> mapToResponse(post, currentUser));
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getPostsByAuthor(Long authorId, User currentUser, Pageable pageable) {
        userRepository.findById(authorId)
            .orElseThrow(() -> new ResourceNotFoundException("Utente", authorId));
        if (currentUser != null && currentUser.getId().equals(authorId)) {
            return postRepository.findAllPostsByAuthor(authorId, pageable)
                .map(post -> mapToResponse(post, currentUser));
        }
        return postRepository.findPublicPostsByAuthor(authorId, pageable)
            .map(post -> mapToResponse(post, currentUser));
    }

    @Transactional
    public PostResponse getPostById(Long postId, User currentUser) {
        Post post = findActivePost(postId);
        postRepository.incrementViewsCount(postId);
        return mapToResponse(post, currentUser);
    }

    @Transactional
    public PostResponse updatePost(Long postId, PostRequest request, User currentUser) {
        Post post = findActivePost(postId);
        if (!post.getAuthor().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("Puoi modificare solo i tuoi post");
        }
        post.setContent(request.getContent());
        if (request.getVisibility() != null) post.setVisibility(request.getVisibility());
        if (request.getHashtags() != null) {
            post.getHashtags().forEach(h -> {
                h.setUsageCount(Math.max(0, h.getUsageCount() - 1));
                hashtagRepository.save(h);
            });
            post.setHashtags(new HashSet<>(processHashtags(request.getHashtags())));
        }
        return mapToResponse(postRepository.save(post), currentUser);
    }

    @Transactional
    public void deletePost(Long postId, User currentUser) {
        Post post = findActivePost(postId);
        boolean isOwner = post.getAuthor().getId().equals(currentUser.getId());
        boolean isAdminOrMod = currentUser instanceof Admin || currentUser instanceof Moderator;
        if (!isOwner && !isAdminOrMod) {
            throw new ForbiddenException("Non hai i permessi per eliminare questo post");
        }
        post.setActive(false);
        postRepository.save(post);
        if (post.getAuthor() instanceof RegularUser ru) {
            ru.setPostsCount(Math.max(0, ru.getPostsCount() - 1));
            userRepository.save(ru);
        }
        log.info("Post {} eliminato da {}", postId, currentUser.getEmail());
    }

    @Transactional
    public boolean toggleLike(Long postId, User currentUser, Like.ReactionType reactionType) {
        Post post = findActivePost(postId);
        Optional<Like> existingLike = likeRepository.findByUserIdAndPostId(currentUser.getId(), postId);
        if (existingLike.isPresent()) {
            likeRepository.deleteByUserIdAndPostId(currentUser.getId(), postId);
            return false;
        }
        Like like = new Like();
        like.setUser(currentUser);
        like.setPost(post);
        like.setReactionType(reactionType);
        likeRepository.save(like);
        if (!post.getAuthor().getId().equals(currentUser.getId())) {
            createLikeNotification(post, currentUser);
        }
        return true;
    }

    @Transactional(readOnly = true)
    public List<PostResponse> getTrendingPosts(int limit) {
        return postRepository.findTrendingPosts(LocalDateTime.now().minusHours(24), limit)
            .stream().map(p -> mapToResponse(p, null)).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> searchPosts(String query, User currentUser, Pageable pageable) {
        return postRepository.searchByContent(query, pageable)
            .map(p -> mapToResponse(p, currentUser));
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getPostsByHashtag(String hashtag, User currentUser, Pageable pageable) {
        return postRepository.findByHashtag(hashtag.toLowerCase(), pageable)
            .map(p -> mapToResponse(p, currentUser));
    }

    // ===== PRIVATE =====

    private Post findActivePost(Long postId) {
        Post post = postRepository.findById(postId)
            .orElseThrow(() -> new ResourceNotFoundException("Post", postId));
        if (!post.isActive()) throw new ResourceNotFoundException("Post", postId);
        return post;
    }

    private List<Hashtag> processHashtags(List<String> names) {
        List<Hashtag> result = new ArrayList<>();
        for (String name : names) {
            String normalized = name.toLowerCase().trim().replace("#", "");
            if (normalized.isEmpty()) continue;
            Hashtag h = hashtagRepository.findByName(normalized)
                .orElseGet(() -> new Hashtag(normalized));
            h.setUsageCount(h.getUsageCount() + 1);
            result.add(hashtagRepository.save(h));
        }
        return result;
    }

    private void createLikeNotification(Post post, User actor) {
        Notification n = new Notification();
        n.setType(Notification.NotificationType.POST_LIKE);
        n.setMessage(actor.getFullName() + " ha messo like al tuo post");
        n.setRecipient(post.getAuthor());
        n.setActor(actor);
        n.setReferencePostId(post.getId());
        notificationRepository.save(n);
    }

    public PostResponse mapToResponse(Post post, User currentUser) {
        boolean liked = false;
        String reaction = null;
        if (currentUser != null) {
            Optional<Like> like = likeRepository.findByUserIdAndPostId(currentUser.getId(), post.getId());
            liked = like.isPresent();
            reaction = like.map(l -> l.getReactionType().name()).orElse(null);
        }
        List<String> hashtags = post.getHashtags() != null
            ? post.getHashtags().stream().map(Hashtag::getName).collect(Collectors.toList())
            : List.of();
        List<String> mediaUrls = post.getMediaFiles() != null
            ? post.getMediaFiles().stream().map(MediaFile::getUrl).collect(Collectors.toList())
            : List.of();

        return PostResponse.builder()
            .id(post.getId())
            .content(post.getContent())
            .type(post.getType())
            .visibility(post.getVisibility())
            .createdAt(post.getCreatedAt())
            .updatedAt(post.getUpdatedAt())
            .viewsCount(post.getViewsCount())
            .authorId(post.getAuthor().getId())
            .authorName(post.getAuthor().getFullName())
            .authorProfileImage(post.getAuthor().getProfileImageUrl())
            .likesCount(likeRepository.countByPostId(post.getId()))
            .commentsCount(post.getCommentsCount())
            .hashtags(hashtags)
            .mediaUrls(mediaUrls)
            .likedByCurrentUser(liked)
            .currentUserReaction(reaction)
            .build();
    }
}
