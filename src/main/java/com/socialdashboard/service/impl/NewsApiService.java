package com.socialdashboard.service.impl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

/**
 * SERVICE: NewsApiService
 *
 * 2° API ESTERNA: NewsAPI (https://newsapi.org)
 *
 * NewsAPI fornisce notizie da oltre 70.000 fonti.
 * Usato nella Social Dashboard per:
 * - Mostrare notizie di tendenza nella home dell'utente
 * - Permettere di condividere articoli come post
 * - Suggerire contenuti correlati agli hashtag dell'utente
 *
 * Usiamo Spring WebClient (reattivo) per le chiamate HTTP.
 * WebClient è il successore di RestTemplate in Spring 5+.
 *
 * Endpoint usati:
 * - /v2/top-headlines: notizie principali per categoria/paese
 * - /v2/everything: ricerca in tutte le notizie disponibili
 */
@Service
@Slf4j
public class NewsApiService {

    private final WebClient webClient;

    @Value("${newsapi.key}")
    private String apiKey;

    /**
     * WebClient.Builder viene iniettato da Spring WebFlux.
     * Configuriamo la base URL dal file di properties.
     */
    public NewsApiService(
        WebClient.Builder webClientBuilder,
        @Value("${newsapi.base-url}") String baseUrl
    ) {
        this.webClient = webClientBuilder
            .baseUrl(baseUrl)
            .build();
    }

    /**
     * Recupera le notizie principali per una categoria.
     *
     * Categorie disponibili: business, entertainment, general,
     * health, science, sports, technology
     *
     * @param category Categoria notizie
     * @param country  Paese (es. "it" per Italia)
     * @param pageSize Numero di articoli (max 100)
     * @return Lista di articoli
     */
    public List<NewsArticle> getTopHeadlines(String category, String country, int pageSize) {
        try {
            NewsApiResponse response = webClient.get()
                .uri(uriBuilder -> uriBuilder
                    .path("/top-headlines")
                    .queryParam("category", category)
                    .queryParam("country", country)
                    .queryParam("pageSize", Math.min(pageSize, 20))
                    .queryParam("apiKey", apiKey)
                    .build()
                )
                .retrieve()
                // Timeout di 5 secondi: se NewsAPI non risponde, non blocchiamo
                .bodyToMono(NewsApiResponse.class)
                .timeout(Duration.ofSeconds(5))
                // Se NewsAPI fallisce, restituisci una risposta vuota (fallback)
                .onErrorResume(e -> {
                    log.warn("NewsAPI non disponibile: {}", e.getMessage());
                    return Mono.just(new NewsApiResponse());
                })
                .block();

            if (response == null || response.getArticles() == null) {
                return List.of();
            }

            log.debug("Recuperate {} notizie per categoria={}", response.getArticles().size(), category);
            return response.getArticles();

        } catch (Exception e) {
            log.error("Errore chiamata NewsAPI: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * Cerca articoli per keyword.
     * Usato per trovare notizie correlate agli hashtag dell'utente.
     *
     * @param query    Parola chiave di ricerca
     * @param language Lingua (es. "it", "en")
     * @param pageSize Numero articoli
     * @return Lista articoli
     */
    public List<NewsArticle> searchNews(String query, String language, int pageSize) {
        try {
            NewsApiResponse response = webClient.get()
                .uri(uriBuilder -> uriBuilder
                    .path("/everything")
                    .queryParam("q", query)
                    .queryParam("language", language)
                    .queryParam("sortBy", "publishedAt")  // Più recenti prima
                    .queryParam("pageSize", Math.min(pageSize, 20))
                    .queryParam("apiKey", apiKey)
                    .build()
                )
                .retrieve()
                .bodyToMono(NewsApiResponse.class)
                .timeout(Duration.ofSeconds(5))
                .onErrorResume(e -> {
                    log.warn("Ricerca NewsAPI fallita per query '{}': {}", query, e.getMessage());
                    return Mono.just(new NewsApiResponse());
                })
                .block();

            return response != null && response.getArticles() != null
                ? response.getArticles()
                : List.of();

        } catch (Exception e) {
            log.error("Errore ricerca NewsAPI: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * Notizie correlate agli hashtag seguiti dall'utente.
     * Prende i primi 3 hashtag più usati e cerca notizie correlate.
     */
    public List<NewsArticle> getNewsForHashtags(List<String> hashtags) {
        if (hashtags == null || hashtags.isEmpty()) {
            return getTopHeadlines("technology", "it", 10);
        }
        // Usa i primi 3 hashtag come query di ricerca
        String query = hashtags.stream().limit(3).reduce((a, b) -> a + " OR " + b).orElse("");
        return searchNews(query, "it", 10);
    }

    // ===================== INNER CLASSES (DTO per NewsAPI) =====================

    /**
     * DTO che rappresenta la risposta JSON di NewsAPI.
     * @JsonIgnoreProperties(ignoreUnknown=true): ignora campi JSON
     * non mappati (es. nuovi campi aggiunti dall'API in futuro).
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NewsApiResponse {
        private String status;
        private int totalResults;
        private List<NewsArticle> articles;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NewsArticle {
        private NewsSource source;
        private String author;
        private String title;
        private String description;
        private String url;
        private String urlToImage;    // Immagine di anteprima
        private String publishedAt;
        private String content;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NewsSource {
        private String id;
        private String name;
    }
}
