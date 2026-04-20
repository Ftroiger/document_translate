package com.doc.document_translate.services;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.AreaBreak;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.properties.AreaBreakType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

@Slf4j
@Service
public class PdfGeneratorService {

    public byte[] generatePdf(Map<Integer, String> translatedPages) {
        log.info("Generando PDF traducido con {} páginas", translatedPages.size());

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc, PageSize.A4);

            PdfFont font = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            document.setFont(font);
            document.setFontSize(11);
            document.setMargins(50, 50, 50, 50);

            boolean firstPage = true;
            for (Map.Entry<Integer, String> entry : translatedPages.entrySet()) {
                if (!firstPage) {
                    document.add(new AreaBreak(AreaBreakType.NEXT_PAGE));
                }
                firstPage = false;

                String pageText = entry.getValue();
                String[] paragraphs = pageText.split("\n\n");

                for (String para : paragraphs) {
                    String trimmed = para.trim();
                    if (!trimmed.isEmpty()) {
                        document.add(new Paragraph(trimmed).setMarginBottom(8));
                    }
                }
            }

            document.close();
            log.info("PDF traducido generado exitosamente ({} bytes)", baos.size());
            return baos.toByteArray();

        } catch (IOException e) {
            throw new RuntimeException("Error al generar el PDF traducido: " + e.getMessage(), e);
        }
    }
}
