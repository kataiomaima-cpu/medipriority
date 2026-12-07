package com.medipriority.dao;

import com.medipriority.entity.Appointment;
import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.AppointmentStatus;
import com.medipriority.entity.RequestStatus;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Module A : accès aux demandes de rendez-vous d'UN patient.
 * Toutes les requêtes contiennent "patient.id = :patientId" : un patient ne peut donc jamais lire la demande d'un autre,
 * même s'il modifie l'identifiant dans l'URL. Les valeurs sont toujours passées en paramètres (jamais collées dans le texte JPQL).
 */
@Stateless
public class RequestDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public void save(AppointmentRequest request) {
        em.persist(request);
    }

    /** La demande, uniquement si elle appartient à ce patient. Sinon null. */
    public AppointmentRequest findByIdAndPatient(Long requestId, Long patientId) {
        List<AppointmentRequest> list = em.createQuery(
                "SELECT r FROM AppointmentRequest r WHERE r.id = :id AND r.patient.id = :patientId",
                AppointmentRequest.class)
            .setParameter("id", requestId)
            .setParameter("patientId", patientId)
            .setMaxResults(1)
            .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * Les demandes d'un patient, de la plus récente à la plus ancienne.
     * status = null : tous les statuts. max = 0 : pas de limite.
     */
    public List<AppointmentRequest> findByPatient(Long patientId, RequestStatus status, int max) {
        String jpql = "SELECT r FROM AppointmentRequest r WHERE r.patient.id = :patientId";
        if (status != null) {
            jpql += " AND r.status = :status";
        }
        jpql += " ORDER BY r.createdAt DESC, r.id DESC";

        TypedQuery<AppointmentRequest> query = em.createQuery(jpql, AppointmentRequest.class);
        query.setParameter("patientId", patientId);
        if (status != null) {
            query.setParameter("status", status);
        }
        if (max > 0) {
            query.setMaxResults(max);
        }
        return query.getResultList();
    }

    /** Le prochain rendez-vous planifié du patient (dans le futur), ou null. */
    public Appointment findNextAppointment(Long patientId) {
        List<Appointment> list = em.createQuery(
                "SELECT a FROM Appointment a WHERE a.request.patient.id = :patientId"
                + " AND a.status = :status AND a.slotStart >= :now ORDER BY a.slotStart",
                Appointment.class)
            .setParameter("patientId", patientId)
            .setParameter("status", AppointmentStatus.PLANNED)
            .setParameter("now", LocalDateTime.now())
            .setMaxResults(1)
            .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }
}
