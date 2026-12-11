package com.medipriority.util;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DocumentParserTest {

    private final List<String> specialties =
        List.of("Cardiologie", "Neurologie", "Gastro-entérologie", "ORL", "Médecine interne", "Pédiatrie");

    @Test
    void findsTypeDateSpecialtyAndRecommendation() {
        String text = "COMPTE RENDU DE CONSULTATION\nLe 5 novembre 2026\nPatiente suivie en gastro-entérologie.\n"
                + "Conclusion : endoscopie à programmer";
        DocumentParser.Result r = DocumentParser.parse(text, specialties);

        assertEquals("Compte rendu médical", r.type);
        assertEquals(LocalDate.of(2026, 11, 5), r.date);
        assertEquals("Gastro-entérologie", r.specialty);
        assertEquals("endoscopie à programmer", r.recommendation);
        assertTrue(r.notes.isEmpty());
    }

    @Test
    void accentsAndCapitalsDoNotMatter() {
        DocumentParser.Result r = DocumentParser.parse("ORDONNANCE du 2026-03-01 - NEUROLOGIE", specialties);
        assertEquals("Neurologie", r.specialty);
        assertEquals(LocalDate.of(2026, 3, 1), r.date);
    }

    @Test
    void shortSpecialtyNeedsTheWholeWord() {
        assertNull(DocumentParser.parse("ordonnance du 01/02/2026 pour le monde du travail", specialties).specialty);
        assertEquals("ORL", DocumentParser.parse("ordonnance du 01/02/2026 service ORL", specialties).specialty);
    }

    @Test
    void impossibleDateIsIgnored() {
        DocumentParser.Result r = DocumentParser.parse("ordonnance cardiologie 31/02/2026", specialties);
        assertNull(r.date);
        assertTrue(r.notes.contains("Date du document non trouvée."));
    }

    @Test
    void severalSpecialtiesAreFlagged() {
        DocumentParser.Result r = DocumentParser.parse("ordonnance 01/02/2026 cardiologie puis neurologie", specialties);
        assertTrue(r.notes.stream().anyMatch(n -> n.startsWith("Plusieurs spécialités")));
    }

    @Test
    void missingFieldsAreReported() {
        DocumentParser.Result r = DocumentParser.parse("du texte quelconque sans rien d'utile", specialties);
        assertNull(r.type);
        assertNull(r.date);
        assertNull(r.specialty);
        assertEquals(3, r.notes.size());
    }
}
