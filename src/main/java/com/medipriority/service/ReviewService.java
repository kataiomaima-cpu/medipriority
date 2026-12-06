package com.medipriority.service;

import com.medipriority.dao.AIAnalysisDAO;
import com.medipriority.dao.AuditLogDAO;
import com.medipriority.dao.RequestReviewDAO;
import com.medipriority.dto.ExtractedInfo;
import com.medipriority.entity.*;
import com.medipriority.util.BusinessRuleException;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import java.time.LocalDate;
import java.util.List;

/** Module B: examination of requests by a professional (documents + extracted information). */
@Stateless
public class ReviewService {

    @EJB private ProfessionalGuard guard;
    @EJB private RequestReviewDAO requestDao;
    @EJB private AIAnalysisDAO analysisDao;
    @EJB private AuditLogDAO auditDao;
    @Inject private DocumentAnalysisService analyzer;

    public List<AppointmentRequest> getPendingRequests(Long professionalUserId) {
        guard.requireProfessional(professionalUserId);
        return requestDao.findPendingReview();
    }

    public AppointmentRequest getRequest(Long professionalUserId, Long requestId) {
        guard.requireProfessional(professionalUserId);
        return loadRequest(requestId);
    }

    public List<MedicalDocument> getDocuments(Long professionalUserId, Long requestId) {
        guard.requireProfessional(professionalUserId);
        return requestDao.findDocuments(requestId);
    }

    public List<AIAnalysis> getAnalyses(Long professionalUserId, Long requestId) {
        guard.requireProfessional(professionalUserId);
        return analysisDao.findByRequest(requestId);
    }

    /** Analyses every document of the request that has no analysis yet. A failure never stops the process. */
    public List<AIAnalysis> analyzeRequest(Long professionalUserId, Long requestId) {
        User professional = guard.requireProfessional(professionalUserId);
        AppointmentRequest request = loadRequest(requestId);

        for (MedicalDocument document : requestDao.findDocuments(requestId)) {
            if (analysisDao.findLatestByDocument(document.getId()) == null) {
                analysisDao.save(runAnalysis(document));
            }
        }
        if (request.getStatus() == RequestStatus.SUBMITTED) {
            request.setStatus(RequestStatus.UNDER_REVIEW);
        }
        auditDao.save(AuditLog.of(professional, "ANALYSIS_RUN", "AppointmentRequest", requestId, null));
        return analysisDao.findByRequest(requestId);
    }

    /** The professional corrects the extracted information. */
    public AIAnalysis correctAnalysis(Long professionalUserId, Long analysisId, String documentType,
                                      LocalDate documentDate, String mentionedSpecialty,
                                      String writtenRecommendation) {
        User professional = guard.requireProfessional(professionalUserId);
        AIAnalysis analysis = loadAnalysis(analysisId);
        analysis.setDocumentType(documentType);
        analysis.setDocumentDate(documentDate);
        analysis.setMentionedSpecialty(mentionedSpecialty);
        analysis.setWrittenRecommendation(writtenRecommendation);
        analysis.setCorrectedByProfessional(true);
        auditDao.save(AuditLog.of(professional, "ANALYSIS_CORRECTED", "AIAnalysis", analysisId, null));
        return analysis;
    }

    /** The professional accepts or rejects the extracted information. */
    public AIAnalysis setReviewState(Long professionalUserId, Long analysisId, ReviewState state) {
        User professional = guard.requireProfessional(professionalUserId);
        if (state == null || state == ReviewState.PENDING) {
            throw new BusinessRuleException("Choisissez « accepter » ou « refuser ».");
        }
        AIAnalysis analysis = loadAnalysis(analysisId);
        if (state == ReviewState.ACCEPTED
                && analysis.getStatus() == AnalysisStatus.FAILED
                && !analysis.isCorrectedByProfessional()) {
            throw new BusinessRuleException(
                    "Une analyse échouée doit être corrigée manuellement avant d'être acceptée.");
        }
        analysis.setReviewState(state);
        auditDao.save(AuditLog.of(professional, "ANALYSIS_" + state, "AIAnalysis", analysisId, null));
        return analysis;
    }

    // ---------------------------------------------------------------- helpers

    private AIAnalysis runAnalysis(MedicalDocument document) {
        AIAnalysis analysis = new AIAnalysis();
        analysis.setDocument(document);
        try {
            ExtractedInfo info = analyzer.analyze(document);
            if (info == null || !info.readable()) {
                analysis.setStatus(AnalysisStatus.FAILED);
                analysis.setUncertainInfo(info != null && info.uncertainInfo() != null
                        ? info.uncertainInfo()
                        : "Analyse impossible : vérification manuelle requise.");
            } else {
                analysis.setStatus(AnalysisStatus.COMPLETED);
                analysis.setDocumentType(info.documentType());
                analysis.setDocumentDate(info.documentDate());
                analysis.setMentionedSpecialty(info.mentionedSpecialty());
                analysis.setWrittenRecommendation(info.writtenRecommendation());
                analysis.setUncertainInfo(info.uncertainInfo());
            }
        } catch (RuntimeException e) {
            // A technical error is NEVER interpreted as "low priority": it becomes a manual check.
            analysis.setStatus(AnalysisStatus.FAILED);
            analysis.setUncertainInfo("Échec de l'analyse automatique : vérification manuelle requise.");
        }
        return analysis;
    }

    private AppointmentRequest loadRequest(Long requestId) {
        AppointmentRequest request = requestId == null ? null : requestDao.findRequest(requestId);
        if (request == null) {
            throw new BusinessRuleException("Demande introuvable.");
        }
        return request;
    }

    private AIAnalysis loadAnalysis(Long analysisId) {
        AIAnalysis analysis = analysisId == null ? null : analysisDao.findById(analysisId);
        if (analysis == null) {
            throw new BusinessRuleException("Analyse introuvable.");
        }
        return analysis;
    }
}
