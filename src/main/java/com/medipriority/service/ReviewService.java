package com.medipriority.service;

import com.medipriority.entity.*;
import com.medipriority.util.BusinessRuleException;
import com.medipriority.util.DocumentParser;
import com.medipriority.util.DocumentReader;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/** Module B : le professionnel examine une demande (documents + informations extraites). */
@Stateless
public class ReviewService {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    @EJB
    private DocumentService documentService;   // pour retrouver le fichier réel d'un document

    /** Nom du professionnel connecté (affiché en haut à droite). */
    public String getProfessionalName(Long userId) {
        User user = em.find(User.class, userId);
        return user == null ? "" : user.getFullName();
    }

    /** Toutes les demandes qui n'ont pas encore de rendez-vous (on peut réévaluer une demande déjà priorisée). */
    public List<AppointmentRequest> getRequests() {
        return em.createQuery(
                "SELECT r FROM AppointmentRequest r WHERE r.status <> :scheduled ORDER BY r.createdAt",
                AppointmentRequest.class)
            .setParameter("scheduled", RequestStatus.SCHEDULED)
            .getResultList();
    }

    public AppointmentRequest getRequest(Long requestId) {
        AppointmentRequest request = requestId == null ? null : em.find(AppointmentRequest.class, requestId);
        if (request == null) {
            throw new BusinessRuleException("Demande introuvable.");
        }
        return request;
    }

    public List<MedicalDocument> getDocuments(Long requestId) {
        return em.createQuery("SELECT d FROM MedicalDocument d WHERE d.request.id = :id ORDER BY d.id",
                MedicalDocument.class)
            .setParameter("id", requestId)
            .getResultList();
    }

    public List<AIAnalysis> getAnalyses(Long requestId) {
        return em.createQuery("SELECT a FROM AIAnalysis a WHERE a.document.request.id = :id ORDER BY a.id",
                AIAnalysis.class)
            .setParameter("id", requestId)
            .getResultList();
    }

    /** Analyse chaque document de la demande qui n'a pas encore d'analyse (lecture réelle du fichier). */
    public void analyze(Long requestId) {
        AppointmentRequest request = getRequest(requestId);
        List<String> specialties = em.createQuery("SELECT s.name FROM Specialty s ORDER BY s.name", String.class).getResultList();
        for (MedicalDocument doc : getDocuments(requestId)) {
            long existing = em.createQuery("SELECT COUNT(a) FROM AIAnalysis a WHERE a.document.id = :id", Long.class)
                .setParameter("id", doc.getId())
                .getSingleResult();
            if (existing == 0) {
                em.persist(analyzeDocument(doc, specialties));
            }
        }
        if (request.getStatus() == RequestStatus.SUBMITTED) {
            request.setStatus(RequestStatus.UNDER_REVIEW);
        }
    }

    /** Lit le vrai fichier (PDFBox / OCR) puis en tire les informations. Si la lecture échoue : analyse "échouée". */
    private AIAnalysis analyzeDocument(MedicalDocument doc, List<String> specialties) {
        try {
            Path file = documentService.getFilePath(doc);
            String text = DocumentReader.readText(file, doc.getContentType());
            return buildAnalysis(doc, text, specialties);
        } catch (BusinessRuleException e) {
            return failed(doc, "Fichier introuvable : vérification manuelle requise.");
        } catch (IOException e) {
            return failed(doc, "Lecture impossible (" + e.getMessage() + ") : vérification manuelle requise.");
        } catch (RuntimeException e) {                       // fichier très abîmé : jamais d'erreur 500, on demande une vérification
            return failed(doc, "Lecture impossible : vérification manuelle requise.");
        }
    }

    /**
     * Transforme le TEXTE d'un document en analyse. L'analyse extrait seulement : elle ne décide JAMAIS d'une priorité.
     * Texte vide ou presque (document illisible) -> analyse échouée ; champ introuvable -> information incertaine.
     */
    AIAnalysis buildAnalysis(MedicalDocument doc, String text, List<String> specialties) {
        if (text == null || text.strip().length() < 20) {
            return failed(doc, "Document illisible ou vide : vérification manuelle requise.");
        }
        DocumentParser.Result found = DocumentParser.parse(text, specialties);
        AIAnalysis a = new AIAnalysis();
        a.setDocument(doc);
        a.setStatus(AnalysisStatus.COMPLETED);
        a.setDocumentType(found.type);
        a.setDocumentDate(found.date);
        a.setMentionedSpecialty(found.specialty);
        a.setWrittenRecommendation(found.recommendation);
        a.setUncertainInfo(String.join(" ", found.notes));
        return a;
    }

    private AIAnalysis failed(MedicalDocument doc, String message) {
        AIAnalysis a = new AIAnalysis();
        a.setDocument(doc);
        a.setStatus(AnalysisStatus.FAILED);
        a.setUncertainInfo(message);
        return a;
    }

    /** Le professionnel corrige les informations extraites. */
    public void correct(Long analysisId, String type, LocalDate date, String specialty, String recommendation) {
        AIAnalysis a = getAnalysis(analysisId);
        a.setDocumentType(type);
        a.setDocumentDate(date);
        a.setMentionedSpecialty(specialty);
        a.setWrittenRecommendation(recommendation);
        a.setCorrectedByProfessional(true);
    }

    private AIAnalysis getAnalysis(Long analysisId) {
        AIAnalysis a = analysisId == null ? null : em.find(AIAnalysis.class, analysisId);
        if (a == null) {
            throw new BusinessRuleException("Analyse introuvable.");
        }
        return a;
    }
}
