package com.medipriority.service;

import com.medipriority.dao.UserDAO;
import com.medipriority.entity.User;
import com.medipriority.util.BusinessRuleException;
import com.medipriority.util.PasswordHasher;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;

/**
 * Connexion COMMUNE à tous les rôles (patient, professionnel, administrateur) : il n'y a qu'un seul système d'authentification.
 * Le service vérifie seulement l'e-mail, le mot de passe et l'état du compte.
 * C'est le contrôleur qui décide ensuite vers quel espace envoyer l'utilisateur, selon son rôle.
 */
@Stateless
public class AuthService {

    private static final String BAD_CREDENTIALS = "Adresse e-mail ou mot de passe incorrect.";

    @EJB private UserDAO userDao;

    /** Retourne l'utilisateur si les identifiants sont corrects et le compte actif. Sinon lève une exception. */
    public User login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new BusinessRuleException(BAD_CREDENTIALS);
        }

        User user = userDao.findByEmail(email.trim());

        // Même message si l'e-mail n'existe pas ou si le mot de passe est faux :
        // on ne révèle pas à un inconnu quelles adresses sont inscrites.
        if (user == null || !PasswordHasher.matches(password, user.getPasswordHash())) {
            throw new BusinessRuleException(BAD_CREDENTIALS);
        }
        if (!user.isActive()) {
            throw new BusinessRuleException("Ce compte est désactivé. Contactez l'administration.");
        }
        return user;
    }

    /** L'utilisateur correspondant à l'identifiant de session, ou null. */
    public User getUser(Long userId) {
        return userId == null ? null : userDao.find(userId);
    }
}
