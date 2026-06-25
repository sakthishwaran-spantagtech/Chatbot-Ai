package com.pdfqa.util;

import com.pdfqa.exception.PdfProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;

/**
 * Extracts raw text from PDF files using Apache PDFBox.
 */
@Slf4j
@Component
public class PdfTextExtractor {

    /**
     * Extracts all text content from a PDF file on disk.
     *
     * @param file the PDF file
     * @return the extracted, whitespace-normalized text
     */
    public String extractText(File file) {
        try (PDDocument document = Loader.loadPDF(file)) {
            if (document.isEncrypted()) {
                throw new PdfProcessingException("The PDF is password-protected/encrypted and cannot be processed.");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String rawText = stripper.getText(document);
            log.info("Extracted {} characters from {} pages of '{}'",
                    rawText.length(), document.getNumberOfPages(), file.getName());
            return normalize(rawText);
        } catch (IOException e) {
            throw new PdfProcessingException("Failed to extract text from PDF: " + e.getMessage(), e);
        }
    }

    private String normalize(String text) {
        if (text == null) return "";
        return text.replaceAll("\\r\\n", "\n")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }
}
