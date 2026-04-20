package com.doc.document_translate.services;

import com.doc.document_translate.dtos.TranslationResponseDto;
import com.doc.document_translate.entities.Document;
import com.doc.document_translate.entities.Translation;
import com.doc.document_translate.entities.TranslationPages;
import com.doc.document_translate.repositories.DocumentRepository;
import com.doc.document_translate.repositories.TranslationPagesRepository;
import com.doc.document_translate.repositories.TranslationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final PdfExtractorService pdfExtractorService;
    private final GroqTranslationService groqTranslationService;
    private final PdfGeneratorService pdfGeneratorService;
    private final DocumentRepository documentRepository;
    private final TranslationRepository translationRepository;
    private final TranslationPagesRepository translationPagesRepository;

    @Value("${app.storage.base-path:./uploads}")
    private String storagBasePath;

    @Transactional
    public byte[] translateDocument(MultipartFile file, String targetLanguage) throws IOException {
        log.info("Iniciando traducción de '{}' al idioma '{}'", file.getOriginalFilename(), targetLanguage);

        byte[] pdfBytes = file.getBytes();
        int pageCount = pdfExtractorService.getPageCount(pdfBytes);

        // 1. Extract text per page
        Map<Integer, String> extractedPages = pdfExtractorService.extractPages(pdfBytes);

        // 2. Detect source language from first page content
        String firstPageText = extractedPages.values().iterator().next();
        String sourceLanguage = groqTranslationService.detectLanguage(firstPageText);

        // If source and target are the same, infer the opposite
        if (sourceLanguage.equals(targetLanguage.toLowerCase())) {
            sourceLanguage = targetLanguage.equalsIgnoreCase("es") ? "en" : "es";
            log.info("Idioma origen ajustado a '{}' (el destino es '{}')", sourceLanguage, targetLanguage);
        }

        // 3. Save original PDF to disk
        String originalPath = saveFile(pdfBytes, "originals", file.getOriginalFilename());

        // 4. Create Document entity
        Document document = new Document();
        document.setFilenameOriginal(file.getOriginalFilename());
        document.setStoragePath(originalPath);
        document.setFileSizeBytes((int) file.getSize());
        document.setPageCount(pageCount);
        document.setSourceLanguage(sourceLanguage);
        document.setStatus("PROCESSING");
        document = documentRepository.save(document);
        log.info("Documento guardado con ID: {}", document.getId());

        // 5. Create Translation entity
        Translation translation = new Translation();
        translation.setDocument(document);
        translation.setTargetLanguage(targetLanguage.toLowerCase());
        translation.setStatus("IN_PROGRESS");
        translation.setStartedAt(LocalDateTime.now());
        translation = translationRepository.save(translation);

        // 6. Translate each page
        Map<Integer, String> translatedPages = new LinkedHashMap<>();
        try {
            for (Map.Entry<Integer, String> entry : extractedPages.entrySet()) {
                int pageNum = entry.getKey();
                String pageText = entry.getValue();

                log.info("Traduciendo página {}/{}", pageNum, extractedPages.size());

                // Create page tracking record
                TranslationPages tp = new TranslationPages();
                tp.setTranslation(translation);
                tp.setPageNumber(pageNum);
                tp.setStatus("TRANSLATING");
                tp = translationPagesRepository.save(tp);

                String translatedText = groqTranslationService.translate(
                        pageText, sourceLanguage, targetLanguage.toLowerCase());
                translatedPages.put(pageNum, translatedText);

                tp.setStatus("COMPLETED");
                translationPagesRepository.save(tp);
            }
        } catch (Exception e) {
            log.error("Error durante la traducción: {}", e.getMessage());
            translation.setStatus("FAILED");
            translation.setErrorMessage(e.getMessage());
            translationRepository.save(translation);

            document.setStatus("ERROR");
            documentRepository.save(document);
            throw new RuntimeException("Error durante la traducción: " + e.getMessage(), e);
        }

        // 7. Generate translated PDF
        byte[] translatedPdfBytes = pdfGeneratorService.generatePdf(translatedPages);

        // 8. Save translated PDF to disk
        String translatedFilename = "translated_" + file.getOriginalFilename();
        String translatedPath = saveFile(translatedPdfBytes, "translations", translatedFilename);

        // 9. Update entities
        translation.setOutputStoragePath(translatedPath);
        translation.setStatus("COMPLETED");
        translation.setCompletedAt(LocalDateTime.now());
        translationRepository.save(translation);

        document.setStatus("COMPLETED");
        documentRepository.save(document);

        log.info("Traducción completada para documento ID: {}", document.getId());
        return translatedPdfBytes;
    }

    public List<TranslationResponseDto> listDocuments() {
        return documentRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    public TranslationResponseDto getDocument(UUID documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Documento no encontrado con ID: " + documentId));
        return toDto(document);
    }

    public byte[] downloadTranslation(UUID translationId) {
        Translation translation = translationRepository.findById(translationId)
                .orElseThrow(() -> new RuntimeException("Traducción no encontrada con ID: " + translationId));

        if (!"COMPLETED".equals(translation.getStatus())) {
            throw new RuntimeException("La traducción aún no está completada. Estado actual: " + translation.getStatus());
        }

        String outputPath = translation.getOutputStoragePath();
        if (outputPath == null || outputPath.isBlank()) {
            throw new RuntimeException("No se encontró el archivo de traducción.");
        }

        try {
            Path filePath = Paths.get(storagBasePath, outputPath);
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo traducido: " + e.getMessage(), e);
        }
    }

    private String saveFile(byte[] data, String subdirectory, String filename) throws IOException {
        Path dir = Paths.get(storagBasePath, subdirectory);
        Files.createDirectories(dir);

        String safeFilename = UUID.randomUUID() + "_" + sanitizeFilename(filename);
        Path filePath = dir.resolve(safeFilename);
        Files.write(filePath, data);

        return subdirectory + "/" + safeFilename;
    }

    private String sanitizeFilename(String filename) {
        if (filename == null) return "document.pdf";
        return filename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private TranslationResponseDto toDto(Document document) {
        Translation latestTranslation = null;
        if (document.getTranslations() != null && !document.getTranslations().isEmpty()) {
            latestTranslation = document.getTranslations().get(document.getTranslations().size() - 1);
        }

        return TranslationResponseDto.builder()
                .documentId(document.getId())
                .translationId(latestTranslation != null ? latestTranslation.getId() : null)
                .filenameOriginal(document.getFilenameOriginal())
                .sourceLanguage(document.getSourceLanguage())
                .targetLanguage(latestTranslation != null ? latestTranslation.getTargetLanguage() : null)
                .status(document.getStatus())
                .pageCount(document.getPageCount())
                .createdAt(document.getCreatedAt())
                .completedAt(latestTranslation != null ? latestTranslation.getCompletedAt() : null)
                .build();
    }
}
