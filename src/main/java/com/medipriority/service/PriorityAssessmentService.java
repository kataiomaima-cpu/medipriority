package com.medipriority.service;

import com.medipriority.dao.AuditLogDAO;
import com.medipriority.dao.PriorityAssessmentDAO;
import com.medipriority.dao.RequestReviewDAO;
import com.medipriority.entity.*;
import com.medipriority.util.BusinessRuleException;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Module B: the ONLY place where a priority becomes official.
 * Only an authorized professional, with a justification, can do it. Nothing is ever decided automatically.
 */
@Stateless
public class PriorityAssessmentService {

    @EJB private ProfessionalGuard guard;
    @EJB private RequestReviewDAO requestDao;
    @EJB private PriorityAssessmentDAO assessmentDao;
    @EJB private AuditLogDAO auditDao;

    /** Validates (or re-validates) the priority of a request. Previous decisions stay in the history. */
    public PriorityAssessment validatePriority(Long professionalUserId, Long requestId,
                                               PriorityLevel level, String justification) {
        User professional = guard.requireProfessional(professionalUserId);

        if (level == null) {
            throw new BusinessRuleException("Le niveau de priorité est obligatoire.");
        }
        if (justification == null || justification.isBlank()) {
            throw new BusinessRuleException("La justification est obligatoire.");
        }
        AppointmentRequest request = requestId == null ? null : requestDao.findRequest(requestId);
        if (request == null) {
            throw new BusinessRuleException("Demande introuvable.");
        }
        if (request.getStatus() == RequestStatus.SCHEDULED) {
            throw new BusinessRuleException(
                    "Cette demande a déjà un rendez-vous : la priorité ne peut plus être modifiée.");
        }

        assessmentDao.deactivateActive(requestId);

        PriorityAssessment assessment = new PriorityAssessment();
        assessment.setRequest(request);
        assessment.setProfessional(professional);
        assessment.setLevel(level);
        assessment.setJustification(justification.trim());
        assessment.setAssessedAt(LocalDateTime.now());
        assessment.setActive(true);
        assessmentDao.save(assessment);

        request.setStatus(RequestStatus.PRIORITIZED);
        auditDao.save(AuditLog.of(professional, "PRIORITY_VALIDATED", "AppointmentRequest",
                requestId, "level=" + level));
        return assessment;
    }

    public PriorityAssessment getActiveAssessment(Long requestId) {
        return assessmentDao.findActiveByRequest(requestId);
    }

    public List<PriorityAssessment> getHistory(Long professionalUserId, Long requestId) {
        guard.requireProfessional(professionalUserId);
        return assessmentDao.findHistory(requestId);
    }
}
