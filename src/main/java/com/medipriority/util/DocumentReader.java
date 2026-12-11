package com.medipriority.util;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * Étape 1 de l'analyse : transformer un fichier (PDF ou image) en TEXTE.
 *   - PDF qui contient du texte  -> PDFBox lit ce texte directement (rapide et exact) ;
 *   - PDF scanné (pas de texte)  -> PDFBox dessine chaque page en image, puis OCR (Tesseract) ;
 *   - image JPG / PNG            -> OCR (Tesseract).
 * Ne décide de rien : elle rend seulement le texte, que DocumentParser analysera.
 */
public class DocumentReader {

    private static final int MIN_TEXT_LENGTH = 20;   // en dessous, on considère que le PDF n'a pas de vrai texte (scan)
    private static final int MAX_OCR_PAGES = 3;      // on ne lit que les 3 premières pages (l'OCR est lent)
    private static final float OCR_DPI = 200;

    /** Retourne le texte lu (éventuellement vide). Lève IOException si le fichier est abîmé ou si l'OCR est impossible. */
    public static String readText(Path file, String contentType) throws IOException {
        if ("application/pdf".equals(contentType)) {
            return readPdf(file);
        }
        return Ocr.read(file);   // image
    }

    private static String readPdf(Path file) throws IOException {
        try (PDDocument pdf = Loader.loadPDF(file.toFile())) {
            String text = new PDFTextStripper().getText(pdf);
            if (text != null && text.strip().length() >= MIN_TEXT_LENGTH) {
                return text;
            }

            // PDF scanné : chaque page est une image -> OCR
            PDFRenderer renderer = new PDFRenderer(pdf);
            StringBuilder all = new StringBuilder();
            int pages = Math.min(pdf.getNumberOfPages(), MAX_OCR_PAGES);
            for (int i = 0; i < pages; i++) {
                BufferedImage image = renderer.renderImageWithDPI(i, OCR_DPI);
                Path temp = Files.createTempFile("medipriority-ocr-", ".png");
                try {
                    ImageIO.write(image, "png", temp.toFile());
                    all.append(Ocr.read(temp)).append('\n');
                } finally {
                    Files.deleteIfExists(temp);
                }
            }
            return all.toString();
        }
    }
}
