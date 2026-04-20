package com.doc.document_translate.controllers;

import com.doc.document_translate.dtos.TranslationResponseDto;
import com.doc.document_translate.services.DocumentService;
import com.doc.document_translate.utils.FileValidator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Traducción de Documentos", description = "Endpoints para traducir documentos PDF")
public class TranslationController {

    private final DocumentService documentService;

    @PostMapping(value = "/translate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Traducir documento PDF",
            description = "Sube un archivo PDF y recibe como respuesta el PDF traducido al idioma destino."
    )
    public ResponseEntity<byte[]> translateDocument(
            @Parameter(description = "Archivo PDF a traducir (máx. 10 MB)")
            @RequestParam("file") MultipartFile file,
            @Parameter(description = "Idioma destino: 'es' (Español) o 'en' (Inglés)")
            @RequestParam("targetLanguage") String targetLanguage) throws IOException {

        FileValidator.validate(file);
        FileValidator.validateTargetLanguage(targetLanguage);

        log.info("Solicitud de traducción recibida: archivo='{}', tamaño={} bytes, destino='{}'",
                file.getOriginalFilename(), file.getSize(), targetLanguage);

        byte[] translatedPdf = documentService.translateDocument(file, targetLanguage);

        String outputFilename = "translated_" + file.getOriginalFilename();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + outputFilename + "\"")
                .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(translatedPdf.length))
                .body(translatedPdf);
    }

    @GetMapping("/documents")
    @Operation(summary = "Listar documentos", description = "Obtiene la lista de todos los documentos procesados.")
    public ResponseEntity<List<TranslationResponseDto>> listDocuments() {
        return ResponseEntity.ok(documentService.listDocuments());
    }

    @GetMapping("/documents/{id}")
    @Operation(summary = "Obtener documento", description = "Obtiene los detalles de un documento por su ID.")
    public ResponseEntity<TranslationResponseDto> getDocument(
            @PathVariable UUID id) {
        return ResponseEntity.ok(documentService.getDocument(id));
    }

    @GetMapping("/translations/{id}/download")
    @Operation(summary = "Descargar traducción", description = "Descarga el PDF traducido por ID de traducción.")
    public ResponseEntity<byte[]> downloadTranslation(
            @PathVariable UUID id) {
        byte[] pdfBytes = documentService.downloadTranslation(id);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"translation_" + id + ".pdf\"")
                .body(pdfBytes);
    }
}
