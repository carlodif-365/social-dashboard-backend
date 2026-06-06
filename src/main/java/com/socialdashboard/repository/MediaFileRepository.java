package com.socialdashboard.repository;

import com.socialdashboard.entity.MediaFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {

    // Tutti i file media di un post, ordinati per posizione
    List<MediaFile> findByPostIdOrderByDisplayOrderAsc(Long postId);

    // Elimina tutti i file media di un post
    void deleteByPostId(Long postId);
}
