package com.doc.document_translate.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TranslationResponseDto {
    private UUID documentId;
    private UUID translationId;
    private String filenameOriginal;
    private String sourceLanguage;
    private String targetLanguage;
    private String status;
    private Integer pageCount;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
