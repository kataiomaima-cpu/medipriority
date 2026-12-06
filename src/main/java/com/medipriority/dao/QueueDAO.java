package com.medipriority.dao;

import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.PriorityAssessment;
import com.medipriority.entity.RequestStatus;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Module C : lecture des données produites par A et B.
 * Contrat : on ne lit que les demandes PRIORITIZED et leur PriorityAssessment ACTIF (décision du professionnel).
 * On ne touche JAMAIS à AIAnalysis.
 */
@Stateless
public class QueueDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public List<PriorityAssessment> findWaiting() {
        return em.createQuery(
                "SELECT a FROM PriorityAssessment a JOIN a.request r " +
                "WHERE a.active = true AND r.status = :status",
                PriorityAssessment.class)
                .setParameter("status", RequestStatus.PRIORITIZED)
                .getResultList();
    }

    public AppointmentRequest findRequest(Long id) {
        return em.find(AppointmentRequest.class, id);
    }

    public long countRequests() {
        return em.createQuery("SELECT COUNT(r) FROM AppointmentRequest r", Long.class).getSingleResult();
    }

    /** Dates de création des demandes depuis "from" (pour le graphique des 7 derniers jours). */
    public List<LocalDateTime> requestDatesSince(LocalDateTime from) {
        return em.createQuery("SELECT r.createdAt FROM AppointmentRequest r WHERE r.createdAt >= :from", LocalDateTime.class)
                .setParameter("from", from)
                .getResultList();
    }
}
