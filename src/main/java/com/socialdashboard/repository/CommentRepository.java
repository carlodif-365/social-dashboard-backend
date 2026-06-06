package com.socialdashboard.repository;

import com.socialdashboard.entity.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    // Commenti di primo livello (senza parent) di un post, paginati
    @Query("SELECT c FROM Comment c WHERE c.post.id = :postId AND c.parent IS NULL AND c.active = true ORDER BY c.createdAt ASC")
    Page<Comment> findTopLevelCommentsByPost(@Param("postId") Long postId, Pageable pageable);

    // Replies a un commento
    @Query("SELECT c FROM Comment c WHERE c.parent.id = :parentId AND c.active = true ORDER BY c.createdAt ASC")
    List<Comment> findRepliesByParent(@Param("parentId") Long parentId);

    // Soft delete di tutti i commenti di un post
    @Modifying
    @Query("UPDATE Comment c SET c.active = false WHERE c.post.id = :postId")
    void softDeleteByPost(@Param("postId") Long postId);

    // Conta commenti attivi di un post
    long countByPostIdAndActiveTrue(Long postId);
}
