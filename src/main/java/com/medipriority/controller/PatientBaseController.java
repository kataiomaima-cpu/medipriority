package com.medipriority.controller;

import com.medipriority.entity.Patient;
import com.medipriority.service.PatientService;
import com.medipriority.util.Labels;
import com.medipriority.util.SessionKeys;
import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Petites méthodes communes aux contrôleurs de l'espace patient (pour ne pas les recopier trois fois).
 * Cette classe n'est associée à aucune URL : elle sert seulement de parent.
 */
public abstract class PatientBaseController extends HttpServlet {

    @EJB protected PatientService patientService;

    /** L'identifiant de l'utilisateur connecté (User.id, posé dans la session au moment de la connexion). */
    protected Long userId(HttpServletRequest req) {
        return (Long) req.getSession().getAttribute(SessionKeys.USER_ID);
    }

    /** Convertit un paramètre en nombre. Retourne null si le texte est vide ou invalide (jamais d'erreur 500). */
    protected Long parseId(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Un message laissé en session par une action précédente (après une redirection) est affiché une seule fois. */
    protected void moveFlashMessagesToRequest(HttpServletRequest req) {
        HttpSession session = req.getSession();
        req.setAttribute("success", session.getAttribute("success"));
        req.setAttribute("error", session.getAttribute("error"));
        session.removeAttribute("success");
        session.removeAttribute("error");//Supprime les messages de la session afin qu'ils ne soient pas affichés une deuxième fois lorsque le patient actualise la page.
    }

    /**
     * Affiche une JSP de l'espace patient.
     * active = élément du menu à surligner (home, new, requests, profile).
     */
    protected void show(HttpServletRequest req, HttpServletResponse resp, String view, String title, String active)
            throws ServletException, IOException {
        Patient patient = patientService.getPatient(userId(req));
        String fullName = patient.getUser().getFullName();

        req.setAttribute("currentName", fullName);          // affiché en haut à droite
        req.setAttribute("currentInitials", Labels.initials(fullName));   // "Lina Bennani" -> "LB" (méthode du socle commun)
        req.setAttribute("pageTitle", title);
        req.setAttribute("active", active);
        req.getRequestDispatcher("/WEB-INF/views/patient/" + view + ".jsp").forward(req, resp);//permet de transférer la requête du contrôleur vers une page JSP pour l'afficher au patient.
    }
}
