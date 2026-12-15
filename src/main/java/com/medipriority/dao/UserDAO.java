package com.medipriority.dao;

import com.medipriority.entity.User;
import jakarta.ejb.Stateless;//un composant EJB:entreprise javabeans
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

/** Module A : accès aux comptes utilisateurs (connexion, inscription, profil). Aucune règle métier ici. */
@Stateless
public class UserDAO {

    @PersistenceContext(unitName = "medipriorityPU") //demande a wildfly de fournir automatiquemnt un etitymanager
    private EntityManager em; //interface jpa qui permet de rechercher enregister des entites

    public User find(Long id) {
        return em.find(User.class, id);
    }

    /** Cherche un compte par e-mail (sans tenir compte des majuscules). Retourne null s'il n'existe pas. */
    public User findByEmail(String email) {
        List<User> list = em.createQuery("SELECT u FROM User u WHERE LOWER(u.email) = :email", User.class)
                .setParameter("email", email.toLowerCase())
                .setMaxResults(1)
                .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    public void save(User user) {
        em.persist(user);
    }

    public void update(User user) {
        em.merge(user);
    }
}
