package com.socialdashboard.repository;

import com.socialdashboard.entity.Hashtag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HashtagRepository extends JpaRepository<Hashtag, Long> {

    Optional<Hashtag> findByName(String name);

    boolean existsByName(String name);

    // Top N hashtag per utilizzo (trending topics)
    @Query("SELECT h FROM Hashtag h ORDER BY h.usageCount DESC")
    List<Hashtag> findTopHashtags(org.springframework.data.domain.Pageable pageable);

    // Cerca hashtag per prefisso (autocomplete)
    @Query("SELECT h FROM Hashtag h WHERE LOWER(h.name) LIKE LOWER(CONCAT(:prefix, '%')) ORDER BY h.usageCount DESC")
    List<Hashtag> findByNameStartingWith(@Param("prefix") String prefix);
}
