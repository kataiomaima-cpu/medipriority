package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;

import com.medipriority.dto.ExtractedInfo;
import com.medipriority.entity.MedicalDocument;
import org.junit.jupiter.api.Test;

class MockDocumentAnalysisServiceTest {

    private final MockDocumentAnalysisService service = new MockDocumentAnalysisService();

    private MedicalDocument doc(String fileName) {
        MedicalDocument d = new MedicalDocument();
        d.setFileName(fileName);
        return d;
    }

    @Test
    void readableDocumentReturnsStableStructure() {
        for (String name : new String[] {"compte-rendu-cardio.pdf", "ordonnance.png", "analyse-sang.pdf", "scan.jpg"}) {
            ExtractedInfo info = service.analyze(doc(name));
            assertTrue(info.readable(), name);
            assertNotNull(info.documentType(), name);
            assertNotNull(info.documentDate(), name);
            assertNotNull(info.mentionedSpecialty(), name);
            assertNotNull(info.writtenRecommendation(), name);
            assertNotNull(info.uncertainInfo(), name);
        }
    }

    @Test
    void keywordsDriveSpecialtyAndType() {
        ExtractedInfo info = service.analyze(doc("ordonnance-cardio.pdf"));
        assertEquals("Cardiologie", info.mentionedSpecialty());
        assertEquals("Ordonnance", info.documentType());
    }

    @Test
    void unreadableDocumentFails() {
        ExtractedInfo info = service.analyze(doc("scan_illisible.pdf"));
        assertFalse(info.readable());
        assertNotNull(info.uncertainInfo());
    }

    @Test
    void partialDocumentIsReadableButUncertain() {
        ExtractedInfo info = service.analyze(doc("cardio_partiel.pdf"));
        assertTrue(info.readable());
        assertFalse(info.uncertainInfo().isBlank());
    }

    @Test
    void missingFileNameFails() {
        assertFalse(service.analyze(doc(null)).readable());
        assertFalse(service.analyze(null).readable());
    }
}
