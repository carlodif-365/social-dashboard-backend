package com.socialdashboard.controller;

import com.socialdashboard.entity.Hashtag;
import com.socialdashboard.repository.HashtagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * CONTROLLER: HashtagController
 *
 * Endpoint per il discovery degli hashtag.
 * Tutti pubblici: non serve autenticazione per esplorare i trend.
 */
@RestController
@RequestMapping("/hashtags")
@RequiredArgsConstructor
public class HashtagController {

    private final HashtagRepository hashtagRepository;

    /**
     * GET /api/hashtags/trending?limit=10
     * Top N hashtag per numero di utilizzi (trending topics).
     */
    @GetMapping("/trending")
    public ResponseEntity<List<HashtagResponse>> getTrending(
        @RequestParam(defaultValue = "10") int limit
    ) {
        List<Hashtag> hashtags = hashtagRepository.findTopHashtags(PageRequest.of(0, Math.min(limit, 50)));
        return ResponseEntity.ok(hashtags.stream().map(this::toResponse).collect(Collectors.toList()));
    }

    /**
     * GET /api/hashtags/autocomplete?prefix=spr
     * Autocomplete hashtag per la casella di input.
     * Usato durante la scrittura di un post.
     */
    @GetMapping("/autocomplete")
    public ResponseEntity<List<HashtagResponse>> autocomplete(
        @RequestParam String prefix
    ) {
        List<Hashtag> hashtags = hashtagRepository.findByNameStartingWith(prefix.toLowerCase());
        return ResponseEntity.ok(hashtags.stream()
            .limit(10)
            .map(this::toResponse)
            .collect(Collectors.toList()));
    }

    public record HashtagResponse(Long id, String name, long usageCount) {}

    private HashtagResponse toResponse(Hashtag h) {
        return new HashtagResponse(h.getId(), h.getName(), h.getUsageCount());
    }
}
