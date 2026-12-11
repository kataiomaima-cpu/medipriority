package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.medipriority.dao.PriorityAssessmentDAO;
import com.medipriority.entity.*;
import com.medipriority.util.BusinessRuleException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PriorityAssessmentServiceTest {

    @Mock EntityManager em;
    @Mock PriorityAssessmentDAO dao;
    @InjectMocks PriorityAssessmentService service;

    private User professional;
    private AppointmentRequest request;

    @BeforeEach
    void setUp() {
        professional = new User();
        professional.setRole(Role.PROFESSIONAL);
        request = new AppointmentRequest();
        request.setStatus(RequestStatus.UNDER_REVIEW);
        lenient().when(em.find(User.class, 1L)).thenReturn(professional);
        lenient().when(em.find(AppointmentRequest.class, 10L)).thenReturn(request);
    }

    @Test
    void professionalValidatesPriority() {
        PriorityAssessment result = service.validatePriority(1L, 10L, PriorityLevel.HIGH, "  Suivi rapproché ");

        assertEquals(PriorityLevel.HIGH, result.getLevel());
        assertEquals("Suivi rapproché", result.getJustification());
        assertSame(professional, result.getProfessional());      // l'auteur est enregistré
        assertEquals(RequestStatus.PRIORITIZED, request.getStatus());
        verify(dao).deactivateActive(10L);                      // l'ancienne décision est désactivée, pas supprimée
        verify(dao).save(result);
    }

    @Test
    void patientCannotValidate() {
        professional.setRole(Role.PATIENT);
        assertThrows(BusinessRuleException.class,
                () -> service.validatePriority(1L, 10L, PriorityLevel.LOW, "ok"));
        verifyNoInteractions(dao);
    }

    @Test
    void justificationIsMandatory() {
        assertThrows(BusinessRuleException.class, () -> service.validatePriority(1L, 10L, PriorityLevel.HIGH, null));
        assertThrows(BusinessRuleException.class, () -> service.validatePriority(1L, 10L, PriorityLevel.HIGH, "  "));
        verifyNoInteractions(dao);
    }

    @Test
    void levelIsMandatory() {
        assertThrows(BusinessRuleException.class, () -> service.validatePriority(1L, 10L, null, "justification"));
    }

    @Test
    void scheduledRequestCannotChange() {
        request.setStatus(RequestStatus.SCHEDULED);
        assertThrows(BusinessRuleException.class,
                () -> service.validatePriority(1L, 10L, PriorityLevel.URGENT, "justification"));
        verifyNoInteractions(dao);
    }
}
