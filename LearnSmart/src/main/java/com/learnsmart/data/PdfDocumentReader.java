package com.learnsmart.data;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * Reads the text of each page of a PDF with Apache PDFBox. Everything happens
 * on the computer; nothing is sent anywhere.
 */
public class PdfDocumentReader implements DocumentReader {

    @Override
    public List<String> readPages(Path file) throws IOException {
        try (PDDocument document = PDDocument.load(file.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            List<String> pages = new ArrayList<>();
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(stripper.getText(document));
            }
            return pages;
        } catch (InvalidPasswordException ex) {
            throw new IllegalArgumentException("This PDF is protected with a password.");
        }
    }
}
