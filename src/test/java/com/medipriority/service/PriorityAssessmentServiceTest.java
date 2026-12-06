package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.medipriority.dao.AuditLogDAO;
import com.medipriority.dao.PriorityAssessmentDAO;
import com.medipriority.dao.RequestReviewDAO;
import com.medipriority.entity.*;
import com.medipriority.util.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PriorityAssessmentServiceTest {

    @Mock ProfessionalGuard guard;
    @Mock RequestReviewDAO requestDao;
    @Mock PriorityAssessmentDAO assessmentDao;
    @Mock AuditLogDAO auditDao;
    @InjectMocks PriorityAssessmentService service;

    private User professional;
    private AppointmentRequest request;

    @BeforeEach
    void setUp() {
        professional = new User();
        professional.setId(1L);
        professional.setRole(Role.PROFESSIONAL);

        request = new AppointmentRequest();
        request.setId(10L);
        request.setStatus(RequestStatus.UNDER_REVIEW);
    }

    @Test
    void professionalCanValidatePriorityWithJustification() {
        when(guard.requireProfessional(1L)).thenReturn(professional);
        when(requestDao.findRequest(10L)).thenReturn(request);

        PriorityAssessment result =
                service.validatePriority(1L, 10L, PriorityLevel.HIGH, "  Suivi cardiaque rapproché  ");

        assertEquals(PriorityLevel.HIGH, result.getLevel());
        assertEquals("Suivi cardiaque rapproché", result.getJustification());
        assertSame(professional, result.getProfessional());   // author recorded
        assertNotNull(result.getAssessedAt());                // date recorded
        assertTrue(result.isActive());
        assertEquals(RequestStatus.PRIORITIZED, request.getStatus());
        verify(assessmentDao).deactivateActive(10L);
        verify(assessmentDao).save(any(PriorityAssessment.class));
        verify(auditDao).save(any(AuditLog.class));
    }

    @Test
    void nonProfessionalCannotValidate() {
        when(guard.requireProfessional(2L)).thenThrow(new BusinessRuleException("Accès refusé"));

        assertThrows(BusinessRuleException.class,
                () -> service.validatePriority(2L, 10L, PriorityLevel.LOW, "ok"));
        verifyNoInteractions(assessmentDao);
        assertEquals(RequestStatus.UNDER_REVIEW, request.getStatus());
    }

    @Test
    void justificationIsMandatory() {
        when(guard.requireProfessional(1L)).thenReturn(professional);

        assertThrows(BusinessRuleException.class,
                () -> service.validatePriority(1L, 10L, PriorityLevel.HIGH, null));
        assertThrows(BusinessRuleException.class,
                () -> service.validatePriority(1L, 10L, PriorityLevel.HIGH, "   "));
        verifyNoInteractions(assessmentDao);
    }

    @Test
    void levelIsMandatory() {
        when(guard.requireProfessional(1L)).thenReturn(professional);
        assertThrows(BusinessRuleException.class,
                () -> service.validatePriority(1L, 10L, null, "justif"));
    }

    @Test
    void scheduledRequestCannotBeReassessed() {
        when(guard.requireProfessional(1L)).thenReturn(professional);
        request.setStatus(RequestStatus.SCHEDULED);
        when(requestDao.findRequest(10L)).thenReturn(request);

        assertThrows(BusinessRuleException.class,
                () -> service.validatePriority(1L, 10L, PriorityLevel.URGENT, "justif"));
        verifyNoInteractions(assessmentDao);
    }

    @Test
    void reevaluationReplacesActiveAssessmentButKeepsHistory() {
        when(guard.requireProfessional(1L)).thenReturn(professional);
        when(requestDao.findRequest(10L)).thenReturn(request);

        service.validatePriority(1L, 10L, PriorityLevel.MEDIUM, "première évaluation");
        service.validatePriority(1L, 10L, PriorityLevel.URGENT, "nouveau document reçu");

        ArgumentCaptor<PriorityAssessment> captor = ArgumentCaptor.forClass(PriorityAssessment.class);
        verify(assessmentDao, times(2)).save(captor.capture());
        verify(assessmentDao, times(2)).deactivateActive(10L); // old one deactivated, never deleted
        assertEquals(PriorityLevel.URGENT, captor.getAllValues().get(1).getLevel());
    }
}
