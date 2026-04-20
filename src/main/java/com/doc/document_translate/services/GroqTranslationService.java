package com.doc.document_translate.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class GroqTranslationService {

    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_BACKOFF_MS = 1000L; // ← añadir esta línea
    private static final int MAX_CHARS_PER_CHUNK = 3000; // ~750 tokens

    private final WebClient webClient;
    private final String apiKey;
    private final String apiUrl;
    private final String model;

    public GroqTranslationService(
            WebClient webClient,
            @Value("${groq.api.key}") String apiKey,
            @Value("${groq.api.url}") String apiUrl,
            @Value("${groq.api.model}") String model) {
        this.webClient = webClient;
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.model = model;
    }

    public String translate(String text, String sourceLang, String targetLang) {
        log.debug("Traduciendo texto de {} a {} ({} caracteres)", sourceLang, targetLang, text.length());

        if (text.length() <= MAX_CHARS_PER_CHUNK) {
            return translateChunk(text, sourceLang, targetLang);
        }

        List<String> chunks = splitIntoChunks(text);
        log.info("Texto dividido en {} chunks para traducción (total {} caracteres)", chunks.size(), text.length());

        StringBuilder result = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            log.debug("Traduciendo chunk {}/{} ({} caracteres)", i + 1, chunks.size(), chunks.get(i).length());
            if (result.length() > 0) result.append("\n\n");
            result.append(translateChunk(chunks.get(i), sourceLang, targetLang));
        }
        return result.toString();
    }

    public String detectLanguage(String text) {
        String sampleText = text.length() > 500 ? text.substring(0, 500) : text;

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content",
                                "You are a language detection tool. Reply with ONLY the ISO 639-1 language code (e.g., 'es' or 'en'). Nothing else."),
                        Map.of("role", "user", "content", sampleText)
                ),
                "temperature", 0.1,
                "max_tokens", 10
        );

        try {
            Map<String, Object> response = executeWithRetry(requestBody);
            String detectedLang = extractTextFromResponse(response).trim().toLowerCase();
            log.info("Idioma detectado: {}", detectedLang);

            if (detectedLang.equals("es") || detectedLang.equals("en")) {
                return detectedLang;
            }
            return "es";

        } catch (Exception e) {
            log.warn("No se pudo detectar el idioma, usando 'es' por defecto: {}", e.getMessage());
            return "es";
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> executeWithRetry(Map<String, Object> requestBody) {
        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                return webClient.post()
                        .uri(apiUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + apiKey)
                        .bodyValue(requestBody)
                        .retrieve()
                        .bodyToMono(Map.class)
                        .block();
            } catch (WebClientResponseException e) {
                if (e.getStatusCode().value() == 429 && attempt < MAX_RETRIES) {
                    long backoff = INITIAL_BACKOFF_MS * (long) Math.pow(2, attempt);
                    log.warn("Rate limited (429). Reintentando en {}ms (intento {}/{})", backoff, attempt + 1, MAX_RETRIES);
                    try {
                        Thread.sleep(backoff);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Interrupción durante el backoff", ie);
                    }
                } else {
                    log.error("Error en la API de Groq: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
                    throw new RuntimeException("Error al comunicarse con Groq API: " + e.getMessage(), e);
                }
            }
        }
        throw new RuntimeException("Se agotaron los reintentos tras recibir 429 de Groq API");
    }

    @SuppressWarnings("unchecked")
    private String extractTextFromResponse(Map<String, Object> response) {
        if (response == null) {
            throw new RuntimeException("Respuesta vacía de Groq API");
        }

        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
        if (choices == null || choices.isEmpty()) {
            throw new RuntimeException("No se recibieron choices en la respuesta de Groq");
        }

        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        if (message == null) {
            throw new RuntimeException("Sin mensaje en la respuesta de Groq");
        }

        String content = (String) message.get("content");
        if (content == null || content.isBlank()) {
            throw new RuntimeException("Contenido vacío en la respuesta de Groq");
        }

        return content;
    }

    private String getLanguageName(String langCode) {
        return switch (langCode.toLowerCase()) {
            case "es" -> "Spanish";
            case "en" -> "English";
            default -> langCode;
        };
    }

    private List<String> splitIntoChunks(String text) {
        List<String> chunks = new ArrayList<>();
        String[] paragraphs = text.split("\\n\\n");
        StringBuilder current = new StringBuilder();

        for (String paragraph : paragraphs) {
            if (paragraph.length() > MAX_CHARS_PER_CHUNK) {
                if (current.length() > 0) { chunks.add(current.toString().trim()); current.setLength(0); }
                splitLargeParagraph(paragraph, chunks);
                continue;
            }
            int addedLength = current.length() == 0 ? paragraph.length() : current.length() + 2 + paragraph.length();
            if (addedLength > MAX_CHARS_PER_CHUNK && current.length() > 0) {
                chunks.add(current.toString().trim()); current.setLength(0);
            }
            if (current.length() > 0) current.append("\n\n");
            current.append(paragraph);
        }
        if (current.length() > 0) chunks.add(current.toString().trim());
        return chunks;
    }

    private void splitLargeParagraph(String paragraph, List<String> chunks) {
        String[] sentences = paragraph.split("(?<=[.!?])\\s+");
        StringBuilder current = new StringBuilder();

        for (String sentence : sentences) {
            int addedLength = current.length() == 0 ? sentence.length() : current.length() + 1 + sentence.length();
            if (addedLength > MAX_CHARS_PER_CHUNK && current.length() > 0) {
                chunks.add(current.toString().trim()); current.setLength(0);
            }
            if (sentence.length() > MAX_CHARS_PER_CHUNK) {
                if (current.length() > 0) { chunks.add(current.toString().trim()); current.setLength(0); }
                for (int i = 0; i < sentence.length(); i += MAX_CHARS_PER_CHUNK)
                    chunks.add(sentence.substring(i, Math.min(i + MAX_CHARS_PER_CHUNK, sentence.length())));
                continue;
            }
            if (current.length() > 0) current.append(" ");
            current.append(sentence);
        }
        if (current.length() > 0) chunks.add(current.toString().trim());
    }

    private String translateChunk(String text, String sourceLang, String targetLang) {
        String systemPrompt = String.format(
                "You are a professional translator. Translate the following text from %s to %s. " +
                        "Return ONLY the translated text, preserving paragraph breaks. Do not add explanations.",
                getLanguageName(sourceLang), getLanguageName(targetLang)
        );

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", text)
                ),
                "temperature", 0.3,
                "max_tokens", 4096
        );

        Map<String, Object> response = executeWithRetry(requestBody);
        return extractTextFromResponse(response);
    }
}
