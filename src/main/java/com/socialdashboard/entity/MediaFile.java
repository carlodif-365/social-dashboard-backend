package com.socialdashboard.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "media_files")
@Getter @Setter @NoArgsConstructor
public class MediaFile {

    public enum MediaType { IMAGE, VIDEO, GIF }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "url", nullable = false)
    private String url;

    @Column(name = "cloudinary_public_id")
    private String cloudinaryPublicId;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private MediaType mediaType;

    @Column(name = "original_filename")
    private String originalFilename;

    @Column(name = "file_size")
    private long fileSize;

    private Integer width;
    private Integer height;
    private Integer duration;

    @Column(name = "display_order")
    private int displayOrder = 0;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @PrePersist protected void onCreate() { uploadedAt = LocalDateTime.now(); }
}
