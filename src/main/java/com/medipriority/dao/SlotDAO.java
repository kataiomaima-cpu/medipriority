package com.medipriority.dao;

import com.medipriority.entity.Slot;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.List;

/** Module C : accès aux créneaux. */
@Stateless
public class SlotDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public List<Slot> findAll() {
        return em.createQuery("SELECT s FROM Slot s JOIN FETCH s.specialty ORDER BY s.slotStart", Slot.class)
                .getResultList();
    }

    /** Créneaux libres et pas encore passés. */
    public List<Slot> findAvailable() {
        return em.createQuery(
                "SELECT s FROM Slot s JOIN FETCH s.specialty WHERE s.appointment IS NULL AND s.slotStart > :now ORDER BY s.slotStart",
                Slot.class)
                .setParameter("now", LocalDateTime.now())
                .getResultList();
    }

    public Slot find(Long id) {
        return em.find(Slot.class, id);
    }

    /** Charge le créneau en le VERROUILLANT : deux admins ne peuvent pas l'attribuer en même temps. */
    public Slot findForUpdate(Long id) {
        return em.find(Slot.class, id, LockModeType.PESSIMISTIC_WRITE);
    }

    public Slot findByAppointment(Long appointmentId) {
        List<Slot> list = em.createQuery("SELECT s FROM Slot s WHERE s.appointment.id = :id", Slot.class)
                .setParameter("id", appointmentId)
                .setMaxResults(1)
                .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    public boolean exists(Long specialtyId, LocalDateTime start) {
        Long n = em.createQuery("SELECT COUNT(s) FROM Slot s WHERE s.specialty.id = :sp AND s.slotStart = :start", Long.class)
                .setParameter("sp", specialtyId)
                .setParameter("start", start)
                .getSingleResult();
        return n > 0;
    }

    public void save(Slot slot) {
        em.persist(slot);
    }

    public void delete(Slot slot) {
        em.remove(em.contains(slot) ? slot : em.merge(slot));
    }

    public long countAvailable() {
        return em.createQuery("SELECT COUNT(s) FROM Slot s WHERE s.appointment IS NULL AND s.slotStart > :now", Long.class)
                .setParameter("now", LocalDateTime.now())
                .getSingleResult();
    }
}
