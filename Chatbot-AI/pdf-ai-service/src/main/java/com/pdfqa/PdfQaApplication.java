package com.pdfqa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Entry point for the AI PDF Question Answering System.
 *
 * <p>This application allows users to upload PDF documents, automatically extracts and
 * chunks their text, generates embeddings using a local Ollama model (nomic-embed-text),
 * stores everything in PostgreSQL, and answers natural-language questions using semantic
 * search over the PDF content combined with a local LLM (llama3.2). If no confident answer
 * is found in the uploaded PDFs, the system automatically falls back to an internet search
 * and clearly labels the source of every answer.</p>
 */
@SpringBootApplication
@EnableAsync
public class PdfQaApplication {

    public static void main(String[] args) {
        SpringApplication.run(PdfQaApplication.class, args);
    }
}
