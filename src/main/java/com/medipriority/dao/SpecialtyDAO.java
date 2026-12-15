package com.medipriority.dao;

import com.medipriority.entity.Specialty;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

/** Module C : accès aux spécialités. Un DAO ne contient AUCUNE règle métier, seulement des requêtes. */
@Stateless
public class SpecialtyDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public List<Specialty> findAll() {
        return em.createQuery("SELECT s FROM Specialty s ORDER BY s.name", Specialty.class).getResultList();
    }

    public Specialty find(Long id) {
        return em.find(Specialty.class, id);
    }

    public Specialty findByName(String name) {
        List<Specialty> list = em.createQuery("SELECT s FROM Specialty s WHERE LOWER(s.name) = :n", Specialty.class)
                .setParameter("n", name.toLowerCase())
                .setMaxResults(1)
                .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    public void save(Specialty specialty) {
        if (specialty.getId() == null) em.persist(specialty);
        else em.merge(specialty);
    }

    public void delete(Specialty specialty) {
        em.remove(em.contains(specialty) ? specialty : em.merge(specialty));
    }

    public long countSlots(Long specialtyId) {
        return em.createQuery("SELECT COUNT(s) FROM Slot s WHERE s.specialty.id = :id", Long.class)
                .setParameter("id", specialtyId).getSingleResult();
    }

    public long countRequests(Long specialtyId) {
        return em.createQuery("SELECT COUNT(r) FROM AppointmentRequest r WHERE r.specialty.id = :id", Long.class)
                .setParameter("id", specialtyId).getSingleResult();
    }

    public long count() {
        return em.createQuery("SELECT COUNT(s) FROM Specialty s", Long.class).getSingleResult();
    }

    /** Noms des professionnels (module B) par spécialité : id de la spécialité -> noms triés. */
    public java.util.Map<Long, java.util.List<String>> professionalNames() {
        java.util.Map<Long, java.util.List<String>> map = new java.util.HashMap<>();
        List<Object[]> rows = em.createQuery( //map c'est une stucture java qui assosier un clé a un valeur 
                "SELECT p.specialty.id, p.user.fullName FROM Professional p WHERE p.specialty IS NOT NULL ORDER BY p.user.fullName",
                Object[].class).getResultList();
        for (Object[] r : rows) map.computeIfAbsent((Long) r[0], k -> new java.util.ArrayList<>()).add((String) r[1]);
        return map;
    }
}
