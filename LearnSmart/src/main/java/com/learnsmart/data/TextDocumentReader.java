package com.learnsmart.data;

import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads a plain text file. Form feeds mark pages; otherwise the text is cut
 * into pages of about 1500 characters at paragraph breaks.
 */
public class TextDocumentReader implements DocumentReader {
    private static final int PAGE_SIZE = 1500;

    @Override
    public List<String> readPages(Path file) throws IOException {
        String text;
        try {
            text = Files.readString(file, StandardCharsets.UTF_8);
        } catch (MalformedInputException ex) {
            throw new IllegalArgumentException("Save the file as UTF-8 text and try again.");
        }
        return pages(text);
    }

    static List<String> pages(String text) {
        List<String> pages = new ArrayList<>();
        for (String block : text.replace("﻿", "").split("\f")) {
            StringBuilder page = new StringBuilder();
            for (String paragraph : block.split("\\R\\s*\\R")) {
                if (page.length() > 0 && page.length() + paragraph.length() > PAGE_SIZE) {
                    pages.add(page.toString().trim());
                    page.setLength(0);
                }
                page.append(paragraph.trim()).append("\n\n");
            }
            if (!page.toString().isBlank()) pages.add(page.toString().trim());
        }
        return pages;
    }
}
