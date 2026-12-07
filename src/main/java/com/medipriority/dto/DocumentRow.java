package com.medipriority.dto;

import com.medipriority.entity.MedicalDocument;
import com.medipriority.util.Labels;
import java.util.Locale;

/**
 * Un document prêt à être affiché. Il ne contient volontairement PAS le chemin du fichier (storedPath) :
 * la page ne connaît que l'identifiant du document, et c'est le serveur qui retrouve le fichier.
 */
public class DocumentRow {

    private final Long id;
    private final String fileName;
    private final String typeLabel;
    private final String sizeText;
    private final String uploadedText;

    public DocumentRow(MedicalDocument document) {
        this.id = document.getId();
        this.fileName = document.getFileName();
        this.typeLabel = typeLabel(document.getContentType());
        this.sizeText = formatSize(document.getSizeBytes());
        this.uploadedText = Labels.day(document.getUploadedAt());
    }

    /** 800 -> "800 o", 20480 -> "20 Ko", 1 258 291 -> "1,2 Mo". */
    public static String formatSize(Long bytes) {
        if (bytes == null) return "";
        if (bytes < 1024) return bytes + " o";
        if (bytes < 1024 * 1024) return Math.round(bytes / 1024.0) + " Ko";
        return String.format(Locale.FRANCE, "%.1f Mo", bytes / (1024.0 * 1024.0));
    }

    private static String typeLabel(String contentType) {
        if ("application/pdf".equals(contentType)) return "PDF";
        if ("image/png".equals(contentType)) return "Image PNG";
        if ("image/jpeg".equals(contentType)) return "Image JPEG";
        return "Document";
    }

    public Long getId() { return id; }
    public String getFileName() { return fileName; }
    public String getTypeLabel() { return typeLabel; }
    public String getSizeText() { return sizeText; }
    public String getUploadedText() { return uploadedText; }
}
