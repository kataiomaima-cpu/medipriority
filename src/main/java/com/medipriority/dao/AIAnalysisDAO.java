package com.medipriority.dao;

import com.medipriority.entity.AIAnalysis;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@Stateless
public class AIAnalysisDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public AIAnalysis save(AIAnalysis analysis) {
        em.persist(analysis);
        return analysis;
    }

    public AIAnalysis findById(Long id) {
        return em.find(AIAnalysis.class, id);
    }

    /** Latest analysis of a document, or null if none. */
    public AIAnalysis findLatestByDocument(Long documentId) {
        List<AIAnalysis> list = em.createQuery(
                "SELECT a FROM AIAnalysis a WHERE a.document.id = :id ORDER BY a.createdAt DESC, a.id DESC",
                AIAnalysis.class)
            .setParameter("id", documentId)
            .setMaxResults(1)
            .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    public List<AIAnalysis> findByRequest(Long requestId) {
        return em.createQuery(
                "SELECT a FROM AIAnalysis a WHERE a.document.request.id = :id ORDER BY a.createdAt, a.id",
                AIAnalysis.class)
            .setParameter("id", requestId)
            .getResultList();
    }
}
