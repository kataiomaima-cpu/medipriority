package com.medipriority.service;

import com.medipriority.dao.RequestReviewDAO;
import com.medipriority.entity.Role;
import com.medipriority.entity.User;
import com.medipriority.util.BusinessRuleException;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;

/** Single place that checks "this user is an authorized health professional". */
@Stateless
public class ProfessionalGuard {

    @EJB// the injection I revised
    private RequestReviewDAO requestDao;

    public User requireProfessional(Long userId) {
        User user = userId == null ? null : requestDao.findUserById(userId);
        if (user == null || !user.isActive() || user.getRole() != Role.PROFESSIONAL) {
            throw new BusinessRuleException("Accès réservé aux professionnels de santé autorisés.");
        }
        return user;
    }
}
