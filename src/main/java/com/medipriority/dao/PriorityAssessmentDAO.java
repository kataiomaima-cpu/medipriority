package com.medipriority.dao;

import java.util.List;

import com.medipriority.entity.PriorityAssessment;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class PriorityAssessmentDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public PriorityAssessment save(PriorityAssessment assessment) {
        em.persist(assessment);// insert the decision
        return assessment;
    }

    /** Marks every previous assessment of the request as no longer active (history is kept). */
    public void deactivateActive(Long requestId) { // the old decision stays but is no longer in force
        em.createQuery("UPDATE PriorityAssessment p SET p.active = false WHERE p.request.id = :id AND p.active = true")
            .setParameter("id", requestId)
            .executeUpdate();
    }

    /** The currently valid assessment of a request, or null. */
    public PriorityAssessment findActiveByRequest(Long requestId) {// returns the decision in force or null
        List<PriorityAssessment> list = em.createQuery(
                "SELECT p FROM PriorityAssessment p WHERE p.request.id = :id AND p.active = true",
                PriorityAssessment.class)
            .setParameter("id", requestId)
            .setMaxResults(1)
            .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    /** Full decision history, newest first. */
    public List<PriorityAssessment> findHistory(Long requestId) {// all decisions of the request, newest first
        return em.createQuery(
                "SELECT p FROM PriorityAssessment p WHERE p.request.id = :id ORDER BY p.assessedAt DESC, p.id DESC",
                PriorityAssessment.class)
            .setParameter("id", requestId)
            .getResultList();
    }
}
