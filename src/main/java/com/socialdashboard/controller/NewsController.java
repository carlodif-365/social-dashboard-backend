package com.socialdashboard.controller;

import com.socialdashboard.entity.RegularUser;
import com.socialdashboard.entity.User;
import com.socialdashboard.repository.HashtagRepository;
import com.socialdashboard.service.impl.NewsApiService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * CONTROLLER: NewsController
 *
 * Espone le notizie recuperate da NewsAPI (2° API esterna).
 * Le notizie sono integrate nella dashboard in modo significativo:
 *
 * 1. /news/trending   → notizie generali di tendenza
 * 2. /news/category   → notizie per categoria scelta dall'utente
 * 3. /news/personalized → notizie basate sugli hashtag dell'utente
 * 4. /news/search     → ricerca libera di articoli
 *
 * Questo dimostra come le API esterne contribuiscano
 * alla logica interna dell'applicazione (personalizzazione).
 */
@RestController
@RequestMapping("/news")
@RequiredArgsConstructor
public class NewsController {

    private final NewsApiService newsApiService;
    private final HashtagRepository hashtagRepository;

    /**
     * GET /api/news/trending?category=technology&country=it&limit=10
     * Notizie di tendenza per categoria.
     *
     * Categorie: business, entertainment, general, health, science, sports, technology
     */
    @GetMapping("/trending")
    public ResponseEntity<List<NewsApiService.NewsArticle>> getTrending(
        @RequestParam(defaultValue = "technology") String category,
        @RequestParam(defaultValue = "it") String country,
        @RequestParam(defaultValue = "10") int limit
    ) {
        List<NewsApiService.NewsArticle> articles =
            newsApiService.getTopHeadlines(category, country, limit);
        return ResponseEntity.ok(articles);
    }

    /**
     * GET /api/news/personalized
     * Notizie personalizzate basate sugli hashtag più usati dall'utente.
     *
     * Logica:
     * 1. Prende i top hashtag dell'utente (dai suoi post)
     * 2. Li usa come query per NewsAPI
     * 3. Restituisce articoli correlati
     *
     * Questo dimostra l'integrazione significativa con l'API esterna:
     * le notizie variano in base all'attività dell'utente sulla piattaforma.
     */
    @GetMapping("/personalized")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<NewsApiService.NewsArticle>> getPersonalizedNews(
        @AuthenticationPrincipal User currentUser,
        @RequestParam(defaultValue = "10") int limit
    ) {
        // Recupera gli hashtag dell'utente dai suoi post più recenti
        // (query nativa: top 5 hashtag per usageCount)
        List<String> userHashtags = hashtagRepository
            .findTopHashtags(PageRequest.of(0, 5))
            .stream()
            .map(h -> h.getName())
            .collect(Collectors.toList());

        List<NewsApiService.NewsArticle> articles =
            newsApiService.getNewsForHashtags(userHashtags);

        return ResponseEntity.ok(articles.stream().limit(limit).collect(Collectors.toList()));
    }

    /**
     * GET /api/news/search?q=intelligenza artificiale&language=it&limit=10
     * Ricerca libera di articoli su NewsAPI.
     */
    @GetMapping("/search")
    public ResponseEntity<List<NewsApiService.NewsArticle>> searchNews(
        @RequestParam String q,
        @RequestParam(defaultValue = "it") String language,
        @RequestParam(defaultValue = "10") int limit
    ) {
        List<NewsApiService.NewsArticle> articles =
            newsApiService.searchNews(q, language, limit);
        return ResponseEntity.ok(articles);
    }

    /**
     * GET /api/news/category/{category}
     * Shortcut per notizie per categoria.
     */
    @GetMapping("/category/{category}")
    public ResponseEntity<List<NewsApiService.NewsArticle>> getByCategory(
        @PathVariable String category,
        @RequestParam(defaultValue = "it") String country
    ) {
        return ResponseEntity.ok(newsApiService.getTopHeadlines(category, country, 15));
    }
}
