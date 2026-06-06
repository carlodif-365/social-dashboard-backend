package com.socialdashboard.repository;

import com.socialdashboard.entity.Like;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LikeRepository extends JpaRepository<Like, Long> {

    // Verifica se un utente ha già messo like a un post
    Optional<Like> findByUserIdAndPostId(Long userId, Long postId);

    // Verifica se un utente ha già messo like a un commento
    Optional<Like> findByUserIdAndCommentId(Long userId, Long commentId);

    // Conta i like di un post
    long countByPostId(Long postId);

    // Conta i like di un commento
    long countByCommentId(Long commentId);

    // Distribuzione reazioni su un post (es. 10 LIKE, 3 LOVE, ...)
    @Query("SELECT l.reactionType, COUNT(l) FROM Like l WHERE l.post.id = :postId GROUP BY l.reactionType")
    List<Object[]> countReactionsByTypeForPost(@Param("postId") Long postId);

    // Elimina il like di un utente a un post
    void deleteByUserIdAndPostId(Long userId, Long postId);

    // Elimina il like di un utente a un commento
    void deleteByUserIdAndCommentId(Long userId, Long commentId);
}
