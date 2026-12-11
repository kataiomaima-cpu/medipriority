package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;

import com.medipriority.entity.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Teste la transformation « texte lu -> analyse » (sans base de données, sans fichier). */
class ReviewServiceTest {

    private final ReviewService service = new ReviewService();
    private final List<String> specialties = List.of("Cardiologie", "Neurologie", "Pédiatrie");

    private MedicalDocument doc() {
        MedicalDocument d = new MedicalDocument();
        d.setFileName("document.pdf");
        return d;
    }

    @Test
    void completeDocumentIsExtracted() {
        String text = "ORDONNANCE\nDate : 12/11/2026\nService de cardiologie\nRecommandation : contrôle dans 3 mois";
        AIAnalysis a = service.buildAnalysis(doc(), text, specialties);

        assertEquals(AnalysisStatus.COMPLETED, a.getStatus());
        assertEquals("Ordonnance", a.getDocumentType());
        assertEquals(LocalDate.of(2026, 11, 12), a.getDocumentDate());
        assertEquals("Cardiologie", a.getMentionedSpecialty());
        assertEquals("contrôle dans 3 mois", a.getWrittenRecommendation());
        assertFalse(a.isManualReviewRequired());
    }

    @Test
    void emptyTextFailsAndNeedsManualReview() {
        AIAnalysis a = service.buildAnalysis(doc(), "  ", specialties);
        assertEquals(AnalysisStatus.FAILED, a.getStatus());
        assertTrue(a.isManualReviewRequired());
    }

    @Test
    void missingInformationNeedsManualReview() {
        AIAnalysis a = service.buildAnalysis(doc(), "Texte médical sans date ni type reconnaissable du tout.", specialties);
        assertEquals(AnalysisStatus.COMPLETED, a.getStatus());
        assertTrue(a.isManualReviewRequired());          // des informations manquent : le professionnel doit vérifier
    }
}
