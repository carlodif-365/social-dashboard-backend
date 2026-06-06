package com.socialdashboard.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * SERVICE: CloudinaryService
 *
 * 1° API ESTERNA: Cloudinary
 *
 * Cloudinary è un servizio cloud per la gestione di immagini e video.
 * Usato per:
 * - Upload immagini di profilo
 * - Upload immagini/video nei post
 * - Trasformazioni automatiche (resize, crop, ottimizzazione)
 *
 * Flusso upload:
 * 1. Client invia il file come MultipartFile
 * 2. CloudinaryService fa upload su Cloudinary via SDK
 * 3. Cloudinary restituisce l'URL pubblico
 * 4. Salviamo l'URL nel DB (non il file!)
 *
 * Questo approccio è scalabile: i file non sono sul nostro server.
 */
@Service
@Slf4j
public class CloudinaryService {

    private final Cloudinary cloudinary;

    /**
     * Il costruttore inietta le credenziali da application.properties.
     * La classe Cloudinary (SDK) gestisce la connessione.
     */
    public CloudinaryService(
        @Value("${cloudinary.cloud-name}") String cloudName,
        @Value("${cloudinary.api-key}") String apiKey,
        @Value("${cloudinary.api-secret}") String apiSecret
    ) {
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
            "cloud_name", cloudName,
            "api_key", apiKey,
            "api_secret", apiSecret,
            "secure", true  // Usa sempre HTTPS per gli URL
        ));
    }

    /**
     * Carica un'immagine profilo su Cloudinary.
     *
     * Opzioni usate:
     * - folder: organizza i file per cartelle su Cloudinary
     * - transformation: ridimensiona automaticamente a 300x300 (foto profilo)
     * - crop: "fill" mantiene le proporzioni ritagliando
     * - gravity: "face" centra il ritaglio sul volto rilevato
     *
     * @param file Il file immagine da caricare
     * @param userId ID utente (per il nome del file su Cloudinary)
     * @return URL pubblico dell'immagine
     */
    public String uploadProfileImage(MultipartFile file, Long userId) {
        try {
            Map<String, Object> options = ObjectUtils.asMap(
                "folder", "social-dashboard/profiles",
                "public_id", "profile_" + userId,  // Sovrascrive la precedente
                "overwrite", true,
                "transformation", ObjectUtils.asMap(
                    "width", 300,
                    "height", 300,
                    "crop", "fill",
                    "gravity", "face"
                )
            );

            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(
                file.getBytes(),
                options
            );

            String url = (String) result.get("secure_url");
            log.info("Immagine profilo caricata per user {}: {}", userId, url);
            return url;

        } catch (IOException e) {
            log.error("Errore upload immagine profilo per user {}: {}", userId, e.getMessage());
            throw new RuntimeException("Impossibile caricare l'immagine. Riprova.", e);
        }
    }

    /**
     * Carica un'immagine per un post.
     *
     * @param file Il file da caricare
     * @param postId ID del post (per organizzazione)
     * @param order Ordine nell'eventuale carousel
     * @return URL pubblico
     */
    public String uploadPostImage(MultipartFile file, Long postId, int order) {
        try {
            Map<String, Object> options = ObjectUtils.asMap(
                "folder", "social-dashboard/posts",
                "public_id", "post_" + postId + "_" + order,
                // Ottimizzazione automatica qualità
                "quality", "auto",
                // Formato automatico (WebP per browser compatibili)
                "fetch_format", "auto"
            );

            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(
                file.getBytes(),
                options
            );

            return (String) result.get("secure_url");

        } catch (IOException e) {
            log.error("Errore upload immagine post {}: {}", postId, e.getMessage());
            throw new RuntimeException("Impossibile caricare l'immagine.", e);
        }
    }

    /**
     * Elimina un file da Cloudinary.
     * Chiamato quando un post o un profilo viene eliminato.
     *
     * @param publicId Il public_id del file su Cloudinary
     */
    public void deleteFile(String publicId) {
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            log.info("File eliminato da Cloudinary: {}", publicId);
        } catch (IOException e) {
            log.warn("Impossibile eliminare file Cloudinary {}: {}", publicId, e.getMessage());
            // Non lanciamo eccezione: l'eliminazione del file non-critica non deve bloccare il flusso
        }
    }

    /**
     * Genera una URL trasformata on-the-fly (senza caricare di nuovo).
     * Utile per generare thumbnail diverse dalla stessa immagine.
     *
     * @param publicId Public ID del file
     * @param width Larghezza desiderata
     * @param height Altezza desiderata
     * @return URL trasformata
     */
    public String generateThumbnailUrl(String publicId, int width, int height) {
        return cloudinary.url()
            .transformation(new com.cloudinary.Transformation()
                .width(width).height(height).crop("fill"))
            .generate(publicId);
    }
}
