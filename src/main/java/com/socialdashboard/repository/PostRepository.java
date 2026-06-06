package com.socialdashboard.repository;

import com.socialdashboard.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {

    /**
     * Feed utente: post degli utenti seguiti, visibilità PUBLIC o FOLLOWERS.
     * Usa JPQL per massima compatibilità con qualsiasi versione di PostgreSQL.
     */
    @Query("SELECT p FROM Post p WHERE p.author.id IN " +
           "(SELECT u.id FROM User u JOIN u.followers f WHERE f.id = :userId) " +
           "AND p.active = true " +
           "AND (p.visibility = 'PUBLIC' OR p.visibility = 'FOLLOWERS') " +
           "ORDER BY p.createdAt DESC")
    Page<Post> findFeedForUser(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT p FROM Post p WHERE p.author.id = :authorId AND p.active = true AND p.visibility = 'PUBLIC' ORDER BY p.createdAt DESC")
    Page<Post> findPublicPostsByAuthor(@Param("authorId") Long authorId, Pageable pageable);

    @Query("SELECT p FROM Post p WHERE p.author.id = :authorId AND p.active = true ORDER BY p.createdAt DESC")
    Page<Post> findAllPostsByAuthor(@Param("authorId") Long authorId, Pageable pageable);

    @Query("SELECT p FROM Post p WHERE p.active = true AND p.visibility = 'PUBLIC' " +
           "AND LOWER(p.content) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "ORDER BY p.createdAt DESC")
    Page<Post> searchByContent(@Param("query") String query, Pageable pageable);

    @Query("SELECT p FROM Post p JOIN p.hashtags h " +
           "WHERE h.name = :hashtagName AND p.active = true AND p.visibility = 'PUBLIC' " +
           "ORDER BY p.createdAt DESC")
    Page<Post> findByHashtag(@Param("hashtagName") String hashtagName, Pageable pageable);

    /**
     * Trending posts nelle ultime 24 ore, ordinati per like + commenti.
     */
    @Query(value = """
        SELECT p.* FROM posts p
        LEFT JOIN likes l ON l.post_id = p.id
        LEFT JOIN comments c ON c.post_id = p.id AND c.active = true
        WHERE p.active = true AND p.visibility = 'PUBLIC' AND p.created_at >= :since
        GROUP BY p.id
        ORDER BY (COUNT(DISTINCT l.id) * 2 + COUNT(DISTINCT c.id)) DESC, p.created_at DESC
        LIMIT :limit
        """, nativeQuery = true)
    List<Post> findTrendingPosts(@Param("since") LocalDateTime since, @Param("limit") int limit);

    @Query("SELECT p.type, COUNT(p) FROM Post p WHERE p.active = true GROUP BY p.type")
    List<Object[]> countPostsByType();

    @Modifying
    @Query("UPDATE Post p SET p.viewsCount = p.viewsCount + 1 WHERE p.id = :postId")
    void incrementViewsCount(@Param("postId") Long postId);

    @Modifying
    @Query("UPDATE Post p SET p.active = false WHERE p.author.id = :authorId")
    void softDeleteByAuthor(@Param("authorId") Long authorId);

    long countByAuthorIdAndActiveTrue(Long authorId);
}
