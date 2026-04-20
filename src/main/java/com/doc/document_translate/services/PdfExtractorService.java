package com.doc.document_translate.services;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
public class PdfExtractorService {

    public Map<Integer, String> extractPages(byte[] pdfBytes) {
        Map<Integer, String> pages = new LinkedHashMap<>();

        try (PDDocument document = Loader.loadPDF(new RandomAccessReadBuffer(pdfBytes))) {
            int totalPages = document.getNumberOfPages();
            log.info("PDF tiene {} páginas", totalPages);

            PDFTextStripper stripper = new PDFTextStripper();

            for (int i = 1; i <= totalPages; i++) {
                stripper.setStartPage(i);
                stripper.setEndPage(i);
                String text = stripper.getText(document).trim();

                if (!text.isEmpty()) {
                    pages.put(i, text);
                } else {
                    log.warn("Página {} está vacía o solo contiene imágenes, se omite.", i);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Error al extraer texto del PDF: " + e.getMessage(), e);
        }

        if (pages.isEmpty()) {
            throw new RuntimeException("No se pudo extraer texto del PDF. El documento puede contener solo imágenes.");
        }

        return pages;
    }

    public int getPageCount(byte[] pdfBytes) {
        try (PDDocument document = Loader.loadPDF(new RandomAccessReadBuffer(pdfBytes))) {
            return document.getNumberOfPages();
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el PDF: " + e.getMessage(), e);
        }
    }
}
