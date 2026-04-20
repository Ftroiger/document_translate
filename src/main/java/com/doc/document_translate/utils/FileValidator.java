package com.doc.document_translate.utils;

import org.springframework.web.multipart.MultipartFile;

public class FileValidator {

    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024; // 10 MB

    public static void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("El archivo es requerido y no puede estar vacío.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.equalsIgnoreCase(PDF_CONTENT_TYPE)) {
            throw new IllegalArgumentException("Solo se aceptan archivos PDF. Tipo recibido: " + contentType);
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    String.format("El archivo excede el tamaño máximo permitido de %d MB.", MAX_FILE_SIZE / (1024 * 1024)));
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("El archivo debe tener extensión .pdf");
        }
    }

    public static void validateTargetLanguage(String targetLanguage) {
        if (targetLanguage == null || targetLanguage.isBlank()) {
            throw new IllegalArgumentException("El idioma destino es requerido.");
        }
        String lang = targetLanguage.toLowerCase().trim();
        if (!lang.equals("es") && !lang.equals("en")) {
            throw new IllegalArgumentException("Solo se soportan los idiomas: 'es' (Español), 'en' (Inglés).");
        }
    }
}
