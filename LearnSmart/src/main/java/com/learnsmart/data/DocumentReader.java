package com.learnsmart.data;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Reads the text of a document, one string per page. */
public interface DocumentReader {
    List<String> readPages(Path file) throws IOException;

    /** The reader for a file, chosen from its extension (.pdf, .txt or .md). */
    static DocumentReader forFile(Path file) {
        String name = file.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        if (name.endsWith(".pdf")) return new PdfDocumentReader();
        if (name.endsWith(".txt") || name.endsWith(".md")) return new TextDocumentReader();
        throw new IllegalArgumentException("Choose a PDF or a text file (.pdf, .txt or .md).");
    }
}
