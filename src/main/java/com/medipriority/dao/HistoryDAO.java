package com.medipriority.dao;

import com.medipriority.entity.AuditLog;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

/** Module C : lecture de l'historique (journal commun) d'un rendez-vous. */
@Stateless
public class HistoryDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public List<AuditLog> forAppointment(Long appointmentId, Long requestId) {
        return em.createQuery(
                "SELECT l FROM AuditLog l WHERE (l.entityType = 'Appointment' AND l.entityId = :aid) "
                + "OR (l.entityType = 'AppointmentRequest' AND l.entityId = :rid AND l.action LIKE 'APPOINTMENT%') "
                + "ORDER BY l.createdAt", AuditLog.class)
                .setParameter("aid", appointmentId).setParameter("rid", requestId).getResultList();
    }
}
