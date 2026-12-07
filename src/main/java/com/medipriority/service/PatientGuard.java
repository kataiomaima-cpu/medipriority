package com.medipriority.service;

import com.medipriority.dao.PatientDAO;
import com.medipriority.entity.Patient;
import com.medipriority.entity.Role;
import com.medipriority.entity.User;
import com.medipriority.util.BusinessRuleException;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;

/**
 * Module A : l'endroit UNIQUE qui vérifie "cet utilisateur est un patient actif"
 * (même idée que ProfessionalGuard pour B et AdminGuard pour C).
 * On part de User.id (stocké en session) et on retrouve le Patient correspondant.
 */
@Stateless
public class PatientGuard {

    @EJB private PatientDAO patientDao;

    public boolean isPatient(Long userId) {
        return findActivePatient(userId) != null;
    }

    /** Retourne le patient connecté, ou lève une exception si le compte n'est pas un patient actif. */
    public Patient requirePatient(Long userId) {
        Patient patient = findActivePatient(userId);
        if (patient == null) {
            throw new BusinessRuleException("Accès réservé aux patients connectés.");
        }
        return patient;
    }

    private Patient findActivePatient(Long userId) {
        if (userId == null) return null;

        Patient patient = patientDao.findByUserId(userId);
        if (patient == null) return null;

        User user = patient.getUser();
        if (user == null || !user.isActive() || user.getRole() != Role.PATIENT) return null;
        return patient;
    }
}
