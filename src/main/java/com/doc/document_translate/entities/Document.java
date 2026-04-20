package com.doc.document_translate.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Getter @Setter
@Table(name = "documents")
public class Document {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotNull
    @Size(max = 255)
    @Column(name = "filename_original", nullable = false)
    private String filenameOriginal;

    @NotNull
    @Size(max = 255)
    @Column(name = "storage_path", nullable = false)
    private String storagePath;

    @NotNull
    @Column(name = "file_size_bytes", nullable = false)
    private Integer fileSizeBytes;

    @NotNull
    @Column(name = "page_count", nullable = false)
    private Integer pageCount;

    @NotNull
    @Size(max = 50)
    @Column(name = "source_language", nullable = false)
    private String sourceLanguage;

    @NotNull
    @Size(max = 50)
    @Column(name = "status", nullable = false)
    private String status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Translation> translations;
}
