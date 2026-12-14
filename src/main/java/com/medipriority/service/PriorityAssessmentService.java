package com.medipriority.service;

import com.medipriority.dao.PriorityAssessmentDAO;
import com.medipriority.entity.*;
import com.medipriority.util.BusinessRuleException;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

/**
 * Module B : seul endroit où une priorité devient officielle.
 * Seul un professionnel peut décider, avec une justification. Rien n'est jamais décidé automatiquement.
 */
@Stateless // btw each method is ONE TRANSACTION
public class PriorityAssessmentService {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    @EJB
    private PriorityAssessmentDAO dao;

    /** Valide (ou réévalue) la priorité. Les anciennes décisions restent dans l'historique. */
    public PriorityAssessment validatePriority(Long professionalId, Long requestId,
                                               PriorityLevel level, String justification) {
        User professional = professionalId == null ? null : em.find(User.class, professionalId);
        if (professional == null || professional.getRole() != Role.PROFESSIONAL) {
            throw new BusinessRuleException("Action réservée aux professionnels de santé.");
        }
        if (level == null) {
            throw new BusinessRuleException("Le niveau de priorité est obligatoire.");
        }
        if (justification == null || justification.isBlank()) {
            throw new BusinessRuleException("La justification est obligatoire.");
        }
        AppointmentRequest request = requestId == null ? null : em.find(AppointmentRequest.class, requestId);
        if (request == null) {
            throw new BusinessRuleException("Demande introuvable.");
        }
        if (request.getStatus() == RequestStatus.SCHEDULED) {
            throw new BusinessRuleException("Un rendez-vous existe déjà : la priorité ne peut plus changer.");
        }

        dao.deactivateActive(requestId);          // l'ancienne décision n'est plus "active" (mais reste en base)

        PriorityAssessment assessment = new PriorityAssessment();
        assessment.setRequest(request);
        assessment.setProfessional(professional);  // auteur de la décision
        assessment.setLevel(level);
        assessment.setJustification(justification.trim());
        dao.save(assessment);                      // la date est remplie automatiquement (@PrePersist)

        request.setStatus(RequestStatus.PRIORITIZED);
        return assessment;
    }

    /** Utilisé par le Module C (administrateur) : la priorité validée en vigueur, ou null. */
    public PriorityAssessment getActiveAssessment(Long requestId) {
        return dao.findActiveByRequest(requestId);
    }

    public List<PriorityAssessment> getHistory(Long requestId) {
        return dao.findHistory(requestId);
    }
}
