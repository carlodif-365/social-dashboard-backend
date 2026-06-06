package com.socialdashboard.controller;

import com.socialdashboard.dto.request.PostRequest;
import com.socialdashboard.dto.response.PostResponse;
import com.socialdashboard.entity.Like;
import com.socialdashboard.entity.User;
import com.socialdashboard.service.impl.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * CONTROLLER: PostController
 *
 * Gestisce tutti gli endpoint relativi ai post.
 *
 * @AuthenticationPrincipal User currentUser:
 * Spring Security inietta automaticamente l'utente autenticato
 * estratto dal JWT nel SecurityContext.
 * Se l'endpoint è pubblico e nessun JWT è presente, currentUser sarà null.
 *
 * Paginazione: usiamo Pageable con parametri ?page=0&size=10&sort=createdAt,desc
 * Spring Data JPA gestisce automaticamente LIMIT e OFFSET nel DB.
 */
@RestController
@RequestMapping("/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    /**
     * POST /api/posts
     * Crea un nuovo post. Richiede autenticazione.
     */
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PostResponse> createPost(
        @Valid @RequestBody PostRequest request,
        @AuthenticationPrincipal User currentUser
    ) {
        PostResponse response = postService.createPost(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/posts/feed?page=0&size=10
     * Feed dell'utente autenticato (post degli utenti seguiti).
     */
    @GetMapping("/feed")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<PostResponse>> getFeed(
        @AuthenticationPrincipal User currentUser,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(postService.getFeed(currentUser, pageable));
    }

    /**
     * GET /api/posts/{id}
     * Dettaglio di un singolo post. Pubblico.
     * currentUser può essere null (utente non autenticato).
     */
    @GetMapping("/{id}")
    public ResponseEntity<PostResponse> getPost(
        @PathVariable Long id,
        @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(postService.getPostById(id, currentUser));
    }

    /**
     * GET /api/posts/user/{userId}?page=0&size=10
     * Post pubblici di un utente specifico.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<Page<PostResponse>> getPostsByUser(
        @PathVariable Long userId,
        @AuthenticationPrincipal User currentUser,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(postService.getPostsByAuthor(userId, currentUser, pageable));
    }

    /**
     * PUT /api/posts/{id}
     * Aggiorna un post. Solo l'autore può modificarlo.
     */
    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PostResponse> updatePost(
        @PathVariable Long id,
        @Valid @RequestBody PostRequest request,
        @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(postService.updatePost(id, request, currentUser));
    }

    /**
     * DELETE /api/posts/{id}
     * Elimina un post (soft delete). Autore, Admin, Moderator.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, String>> deletePost(
        @PathVariable Long id,
        @AuthenticationPrincipal User currentUser
    ) {
        postService.deletePost(id, currentUser);
        return ResponseEntity.ok(Map.of("message", "Post eliminato con successo"));
    }

    /**
     * POST /api/posts/{id}/like?reactionType=LIKE
     * Toggle like su un post.
     * Restituisce se il like è stato aggiunto (true) o rimosso (false).
     */
    @PostMapping("/{id}/like")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> toggleLike(
        @PathVariable Long id,
        @RequestParam(defaultValue = "LIKE") Like.ReactionType reactionType,
        @AuthenticationPrincipal User currentUser
    ) {
        boolean liked = postService.toggleLike(id, currentUser, reactionType);
        return ResponseEntity.ok(Map.of(
            "liked", liked,
            "message", liked ? "Like aggiunto" : "Like rimosso"
        ));
    }

    /**
     * GET /api/posts/trending?limit=10
     * Post in trending nelle ultime 24 ore. Pubblico.
     */
    @GetMapping("/trending")
    public ResponseEntity<List<PostResponse>> getTrending(
        @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(postService.getTrendingPosts(Math.min(limit, 50)));
    }

    /**
     * GET /api/posts/search?q=java&page=0&size=10
     * Ricerca post per contenuto.
     */
    @GetMapping("/search")
    public ResponseEntity<Page<PostResponse>> searchPosts(
        @RequestParam String q,
        @AuthenticationPrincipal User currentUser,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(postService.searchPosts(q, currentUser, pageable));
    }

    /**
     * GET /api/posts/hashtag/{name}?page=0&size=10
     * Post per hashtag.
     */
    @GetMapping("/hashtag/{name}")
    public ResponseEntity<Page<PostResponse>> getPostsByHashtag(
        @PathVariable String name,
        @AuthenticationPrincipal User currentUser,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(postService.getPostsByHashtag(name, currentUser, pageable));
    }
}
