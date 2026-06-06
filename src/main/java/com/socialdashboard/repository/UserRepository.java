package com.socialdashboard.repository;

import com.socialdashboard.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);
    Optional<User> findByEmailAndEnabled(String email, boolean enabled);
    boolean existsByEmail(String email);

    @Query("SELECT u FROM User u WHERE " +
           "LOWER(u.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(u.lastName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<User> searchUsers(@Param("query") String query, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.registeredAt BETWEEN :start AND :end ORDER BY u.registeredAt DESC")
    List<User> findUsersRegisteredBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT TYPE(u), COUNT(u) FROM User u GROUP BY TYPE(u)")
    List<Object[]> countUsersByRole();

    @Query("SELECT u.followers FROM User u WHERE u.id = :userId")
    Page<User> findFollowersByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT u.following FROM User u WHERE u.id = :userId")
    Page<User> findFollowingByUserId(@Param("userId") Long userId, Pageable pageable);

    /**
     * Utenti suggeriti: non ancora seguiti dall'utente corrente.
     * Usa JPQL per compatibilità con PostgreSQL 18.
     */
    @Query("SELECT u FROM User u WHERE u.id != :userId " +
           "AND u.id NOT IN (SELECT f.id FROM User me JOIN me.following f WHERE me.id = :userId) " +
           "AND u.enabled = true " +
           "ORDER BY u.registeredAt DESC")
    List<User> findSuggestedUsers(@Param("userId") Long userId, Pageable pageable);

    @Modifying
    @Query("UPDATE User u SET u.lastLogin = :loginTime WHERE u.id = :userId")
    void updateLastLogin(@Param("userId") Long userId, @Param("loginTime") LocalDateTime loginTime);

    Page<User> findByEnabledFalse(Pageable pageable);

    @Query(value = """
        SELECT u.*, COUNT(p.id) as post_count
        FROM users u
        LEFT JOIN posts p ON p.author_id = u.id AND p.active = true
        WHERE u.enabled = true
        GROUP BY u.id
        ORDER BY post_count DESC
        LIMIT :limit
        """, nativeQuery = true)
    List<User> findMostActiveUsers(@Param("limit") int limit);

    @Modifying
    @Query(value = "UPDATE users SET role = 'MODERATOR', moderator_since = NOW() WHERE id = :userId", nativeQuery = true)
    void promoteToModerator(@Param("userId") Long userId);
}
