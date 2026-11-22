package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.medipriority.dao.AIAnalysisDAO;
import com.medipriority.dao.AuditLogDAO;
import com.medipriority.dao.RequestReviewDAO;
import com.medipriority.dto.ExtractedInfo;
import com.medipriority.entity.*;
import com.medipriority.util.BusinessRuleException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock ProfessionalGuard guard;
    @Mock RequestReviewDAO requestDao;
    @Mock AIAnalysisDAO analysisDao;
    @Mock AuditLogDAO auditDao;
    @Mock DocumentAnalysisService analyzer;
    @InjectMocks ReviewService service;

    private User professional;
    private AppointmentRequest request;
    private MedicalDocument document;

    @BeforeEach
    void setUp() {
        professional = new User();
        professional.setId(1L);
        professional.setRole(Role.PROFESSIONAL);

        request = new AppointmentRequest();
        request.setId(10L);
        request.setStatus(RequestStatus.SUBMITTED);

        document = new MedicalDocument();
        document.setId(5L);
        document.setRequest(request);
        document.setFileName("compte-rendu.pdf");
    }

    private void professionalIsLoggedIn() {
        when(guard.requireProfessional(1L)).thenReturn(professional);
    }

    @Test
    void authorizedProfessionalCanListRequests() {
        professionalIsLoggedIn();
        when(requestDao.findPendingReview()).thenReturn(List.of(request));
        assertEquals(1, service.getPendingRequests(1L).size());
    }

    @Test
    void nonProfessionalCannotListRequests() {
        when(guard.requireProfessional(2L)).thenThrow(new BusinessRuleException("Accès refusé"));
        assertThrows(BusinessRuleException.class, () -> service.getPendingRequests(2L));
        verifyNoInteractions(requestDao);
    }

    @Test
    void successfulAnalysisIsSavedAndRequestMovesToUnderReview() {
        professionalIsLoggedIn();
        when(requestDao.findRequest(10L)).thenReturn(request);
        when(requestDao.findDocuments(10L)).thenReturn(List.of(document));
        when(analyzer.analyze(document)).thenReturn(
                new ExtractedInfo(true, "Compte rendu médical", null, "Cardiologie", "Suivi", ""));

        service.analyzeRequest(1L, 10L);

        ArgumentCaptor<AIAnalysis> captor = ArgumentCaptor.forClass(AIAnalysis.class);
        verify(analysisDao).save(captor.capture());
        assertEquals(AnalysisStatus.COMPLETED, captor.getValue().getStatus());
        assertFalse(captor.getValue().isManualReviewRequired());
        assertEquals(RequestStatus.UNDER_REVIEW, request.getStatus());
    }

    @Test
    void failedAnalysisTriggersManualReview() {
        professionalIsLoggedIn();
        when(requestDao.findRequest(10L)).thenReturn(request);
        when(requestDao.findDocuments(10L)).thenReturn(List.of(document));
        when(analyzer.analyze(document)).thenReturn(ExtractedInfo.failed("Document illisible"));

        service.analyzeRequest(1L, 10L);

        ArgumentCaptor<AIAnalysis> captor = ArgumentCaptor.forClass(AIAnalysis.class);
        verify(analysisDao).save(captor.capture());
        assertEquals(AnalysisStatus.FAILED, captor.getValue().getStatus());
        assertTrue(captor.getValue().isManualReviewRequired());
    }

    @Test
    void technicalErrorBecomesManualReviewNotLowPriority() {
        professionalIsLoggedIn();
        when(requestDao.findRequest(10L)).thenReturn(request);
        when(requestDao.findDocuments(10L)).thenReturn(List.of(document));
        when(analyzer.analyze(document)).thenThrow(new IllegalStateException("boom"));

        service.analyzeRequest(1L, 10L);

        ArgumentCaptor<AIAnalysis> captor = ArgumentCaptor.forClass(AIAnalysis.class);
        verify(analysisDao).save(captor.capture());
        assertTrue(captor.getValue().isManualReviewRequired());
    }

    @Test
    void uncertainInformationRequiresManualReview() {
        AIAnalysis analysis = new AIAnalysis();
        analysis.setStatus(AnalysisStatus.COMPLETED);
        analysis.setUncertainInfo("Une partie du document est illisible");
        assertTrue(analysis.isManualReviewRequired());
    }

    @Test
    void failedAnalysisCannotBeAcceptedWithoutCorrection() {
        professionalIsLoggedIn();
        AIAnalysis analysis = new AIAnalysis();
        analysis.setStatus(AnalysisStatus.FAILED);
        when(analysisDao.findById(7L)).thenReturn(analysis);

        assertThrows(BusinessRuleException.class,
                () -> service.setReviewState(1L, 7L, ReviewState.ACCEPTED));
    }

    @Test
    void professionalCanCorrectThenAcceptFailedAnalysis() {
        professionalIsLoggedIn();
        AIAnalysis analysis = new AIAnalysis();
        analysis.setStatus(AnalysisStatus.FAILED);
        when(analysisDao.findById(7L)).thenReturn(analysis);

        service.correctAnalysis(1L, 7L, "Ordonnance", null, "Cardiologie", "Contrôle");
        service.setReviewState(1L, 7L, ReviewState.ACCEPTED);

        assertTrue(analysis.isCorrectedByProfessional());
        assertEquals(ReviewState.ACCEPTED, analysis.getReviewState());
        verify(auditDao, times(2)).save(any(AuditLog.class));
    }
}
