package com.medipriority.dao;

import com.medipriority.entity.Patient;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

/** Module A : accès aux patients. */
@Stateless //composant ejb
public class PatientDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;
 
    /** Le patient lié à un compte (User.id), ou null. Attention : User.id n'est PAS Patient.id. */
    public Patient findByUserId(Long userId) {
        List<Patient> list = em.createQuery("SELECT p FROM Patient p WHERE p.user.id = :userId", Patient.class)
                .setParameter("userId", userId)
                .setMaxResults(1)
                .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    public void save(Patient patient) {
        em.persist(patient);
    }

    public void update(Patient patient) {
        em.merge(patient);
    }
}
