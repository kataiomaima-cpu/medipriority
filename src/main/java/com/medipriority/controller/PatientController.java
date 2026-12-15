package com.medipriority.controller;

import com.medipriority.dto.RequestRow;
import com.medipriority.entity.Appointment;
import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.Patient;
import com.medipriority.service.RequestService;
import com.medipriority.util.BusinessRuleException;
import com.medipriority.util.CsrfToken;
import com.medipriority.util.ValidationException;
import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Le CONTROLLER de l'espace patient : tableau de bord et profil.
 *   GET  /patient          : tableau de bord
 *   GET  /patient/profile  : formulaire du profil        POST /patient/profile : enregistre les modifications
 *
 * Ces URL sont protégées par PatientAuthFilter (connexion + rôle PATIENT).
 * Le contrôleur ne contient aucune règle métier : il appelle les services puis affiche une JSP.
 */
@WebServlet({"/patient", "/patient/profile"})
public class PatientController extends PatientBaseController {

    private static final int RECENT_REQUESTS = 5;

    @EJB private RequestService requestService;

    // =================== AFFICHER ===================
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            if (req.getServletPath().equals("/patient/profile")) {
                showProfile(req, resp);
            } else {
                showDashboard(req, resp);
            }
        } catch (BusinessRuleException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);   // ex. ?suivi= vers la demande d'un autre patient
        }
    }

    private void showDashboard(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long userId = userId(req);
        Patient patient = patientService.getPatient(userId);

        // Les dernières demandes (tableau « Mes demandes »)
        List<AppointmentRequest> recent = requestService.getRecentRequests(userId, RECENT_REQUESTS);
        List<RequestRow> rows = new ArrayList<>();
        for (AppointmentRequest request : recent) {
            rows.add(new RequestRow(request));
        }

        // Demande suivie dans le panneau de droite : celle choisie (?suivi=12) ou, par défaut, la plus récente.
        // getMyRequest vérifie que la demande appartient bien au patient connecté.
        AppointmentRequest tracked = null;
        Long wantedId = parseId(req.getParameter("suivi"));//pareid()convetire identifiant en Long
        if (wantedId != null) {
            tracked = requestService.getMyRequest(userId, wantedId);
        } else if (!recent.isEmpty()) {
            tracked = recent.get(0);
        }
        if (tracked != null) {
            Appointment appointment = requestService.getAppointment(userId, tracked.getId());
            req.setAttribute("tracked", new RequestRow(tracked, appointment));
        }

        // Le prochain rendez-vous planifié, s'il existe
        Appointment next = requestService.getNextAppointment(userId);
        if (next != null) {
            req.setAttribute("nextAppointment", new RequestRow(next.getRequest(), next));
        }

        String fullName = patient.getUser().getFullName();
        req.setAttribute("firstName", fullName.trim().split("\\s+")[0]);
        req.setAttribute("requests", rows);
        moveFlashMessagesToRequest(req);//Elle sert à transférer les messages temporaires de la session vers la requête pour permettre leur affichage.
        show(req, resp, "dashboard", "Accueil", "home");
    }

    private void showProfile(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Patient patient = patientService.getPatient(userId(req));
        req.setAttribute("fullNameValue", patient.getUser().getFullName());
        req.setAttribute("emailValue", patient.getUser().getEmail());
        req.setAttribute("phoneValue", patient.getPhone());
        req.setAttribute("birthDateValue", patient.getBirthDate() == null ? "" : patient.getBirthDate().toString());
        moveFlashMessagesToRequest(req);
        show(req, resp, "profile", "Mon profil", "profile");
    }

    // =================== EXÉCUTER UNE ACTION ===================
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");   // pour bien lire les accents du formulaire

        if (!req.getServletPath().equals("/patient/profile")) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (!CsrfToken.isValid(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        try {
            // On ne lit QUE ces 4 champs : le rôle, l'identifiant et l'état du compte ne peuvent pas être modifiés par le formulaire.
            patientService.updateProfile(userId(req), req.getParameter("fullName"), req.getParameter("email"),
                    req.getParameter("phone"), req.getParameter("birthDate"));

            req.getSession().setAttribute("success", "Votre profil a été mis à jour.");
            resp.sendRedirect(req.getContextPath() + "/patient/profile");   // Post/Redirect/Get

        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("fullNameValue", req.getParameter("fullName"));
            req.setAttribute("emailValue", req.getParameter("email"));
            req.setAttribute("phoneValue", req.getParameter("phone"));
            req.setAttribute("birthDateValue", req.getParameter("birthDate"));
            show(req, resp, "profile", "Mon profil", "profile");
        }
    }
}
