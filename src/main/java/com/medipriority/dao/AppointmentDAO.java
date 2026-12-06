package com.medipriority.dao;

import com.medipriority.entity.Appointment;
import com.medipriority.entity.AppointmentStatus;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.List;

/** Module C : accès aux rendez-vous. */
@Stateless
public class AppointmentDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public List<Appointment> findAll() {
        return em.createQuery(
                "SELECT a FROM Appointment a ORDER BY a.slotStart",
                Appointment.class)
                .getResultList();
    }

    public Appointment find(Long id) {
        return em.find(Appointment.class, id);
    }

    /** Le rendez-vous d'une demande (il y en a au maximum UN : relation 1-1 du modèle commun). */
    public Appointment findByRequest(Long requestId) {
        List<Appointment> list = em.createQuery("SELECT a FROM Appointment a WHERE a.request.id = :id", Appointment.class)
                .setParameter("id", requestId)
                .setMaxResults(1)
                .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    public void save(Appointment appointment) {
        if (appointment.getId() == null) em.persist(appointment);
        else em.merge(appointment);
    }

    public long countByStatus(AppointmentStatus status) {
        return em.createQuery("SELECT COUNT(a) FROM Appointment a WHERE a.status = :s", Long.class)
                .setParameter("s", status).getSingleResult();
    }

    /** Les prochains rendez-vous planifiés (tableau de bord). */
    public List<Appointment> findUpcoming(int max) {
        return em.createQuery(
                "SELECT a FROM Appointment a WHERE a.status = :s AND a.slotStart >= :now ORDER BY a.slotStart",
                Appointment.class)
                .setParameter("s", AppointmentStatus.PLANNED)
                .setParameter("now", LocalDateTime.now())
                .setMaxResults(max)
                .getResultList();
    }

    /** Heures de début des rendez-vous planifiés entre deux dates (graphique des 7 prochains jours). */
    public List<LocalDateTime> plannedStartsBetween(LocalDateTime from, LocalDateTime to) {
        return em.createQuery(
                "SELECT a.slotStart FROM Appointment a WHERE a.status = :s AND a.slotStart >= :from AND a.slotStart < :to",
                LocalDateTime.class)
                .setParameter("s", AppointmentStatus.PLANNED)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }
}
