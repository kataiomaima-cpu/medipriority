package com.medipriority.service;

import com.medipriority.entity.Role;
import com.medipriority.entity.User;
import com.medipriority.util.BusinessRuleException;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Module C : l'endroit UNIQUE qui vérifie "cet utilisateur est un administrateur actif" (comme ProfessionalGuard pour B). */
@Stateless
public class AdminGuard {
    //Preciser le nom d unité de persistance à utiliser
    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public boolean isAdmin(Long userId) {
        User user = userId == null ? null : em.find(User.class, userId);
        return user != null && user.isActive() && user.getRole() == Role.ADMIN;
    }

    /** Retourne l'admin, ou lève une exception si l'utilisateur n'est pas administrateur. */
    public User requireAdmin(Long userId) {
        User user = userId == null ? null : em.find(User.class, userId);
        if (user == null || !user.isActive() || user.getRole() != Role.ADMIN) {
            throw new BusinessRuleException("Accès réservé aux administrateurs.");
        }
        return user;
    }
}
