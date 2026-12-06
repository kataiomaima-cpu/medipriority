package com.medipriority.service;

import com.medipriority.dto.ExtractedInfo;
import com.medipriority.entity.MedicalDocument;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Simulated analysis: the result depends on keywords in the FILE NAME, so the demo is predictable.
 *  - "illisible" / "unreadable" / "blurry"  -> analysis fails (manual check)
 *  - "partiel" / "partial"                  -> readable but with uncertain information
 *  - "cardio", "neuro", "derma", "ortho"    -> mentioned specialty
 *  - "ordonnance", "analyse", "resultat"    -> document type
 */
@ApplicationScoped
public class MockDocumentAnalysisService implements DocumentAnalysisService {

    @Override
    public ExtractedInfo analyze(MedicalDocument document) {
        String name = document == null || document.getFileName() == null
                ? "" : document.getFileName().toLowerCase(Locale.ROOT);

        if (name.isBlank() || name.contains("illisible") || name.contains("unreadable") || name.contains("blurry")) {
            return ExtractedInfo.failed("Document illisible : vérification manuelle requise.");
        }

        String type = "Compte rendu médical";
        if (name.contains("ordonnance")) {
            type = "Ordonnance";
        } else if (name.contains("analyse") || name.contains("resultat")) {
            type = "Résultat d'examen";
        }

        String specialty = "Médecine générale";
        if (name.contains("cardio")) {
            specialty = "Cardiologie";
        } else if (name.contains("neuro")) {
            specialty = "Neurologie";
        } else if (name.contains("derma")) {
            specialty = "Dermatologie";
        } else if (name.contains("ortho")) {
            specialty = "Orthopédie";
        }

        LocalDate date = document.getUploadedAt() != null
                ? document.getUploadedAt().toLocalDate() : LocalDate.now();

        String uncertain = (name.contains("partiel") || name.contains("partial"))
                ? "Une partie du document est illisible" : "";

        return new ExtractedInfo(true, type, date, specialty, "Consultation de suivi", uncertain);
    }
}
