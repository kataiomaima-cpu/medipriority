package com.medipriority.controller;

import com.medipriority.entity.Role;
import com.medipriority.entity.User;
import com.medipriority.service.AuthService;
import com.medipriority.service.PatientService;
import com.medipriority.util.BusinessRuleException;
import com.medipriority.util.CsrfToken;
import com.medipriority.util.SessionKeys;
import com.medipriority.util.ValidationException;
import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Le CONTROLLER de l'authentification (commun à tous les rôles) :
 *   GET  /login     : affiche le formulaire de connexion     POST /login    : vérifie les identifiants
 *   GET  /register  : affiche le formulaire d'inscription    POST /register : crée le compte patient
 *   POST /logout    : termine la session
 *
 * Il ne contient aucune règle métier : il lit les paramètres, appelle un Service, puis affiche une JSP ou redirige.
 */
@WebServlet({"/login", "/register", "/logout"})
public class AuthController extends HttpServlet {

    /**
     * POINT D'INTÉGRATION : l'espace professionnel (module B) n'a pas encore de page d'accueil.
     * Quand B aura son contrôleur, mettre true et vérifier l'URL dans homePathFor().
     */
    private static final boolean PROFESSIONAL_SPACE_AVAILABLE = true;

    @EJB private AuthService authService;
    @EJB private PatientService patientService;

    // =================== AFFICHER ===================
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();

        if (path.equals("/logout")) {   // la déconnexion se fait en POST (protégée par le jeton CSRF)
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        // Déjà connecté ? On l'envoie directement vers son espace.
        Long userId = currentUserId(req);
        User current = userId == null ? null : authService.getUser(userId);
        if (current != null && current.isActive() && (current.getRole() != Role.PROFESSIONAL || PROFESSIONAL_SPACE_AVAILABLE)) {
            resp.sendRedirect(req.getContextPath() + homePathFor(current.getRole()));
            return;
        }

        HttpSession session = req.getSession();
        req.setAttribute("csrfToken", CsrfToken.get(session));
        moveFlashMessagesToRequest(req, session);//tranmetre le message vers la requete

        if (path.equals("/register")) {
            req.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(req, resp);
        } else {
            req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
        }
    }

    // =================== EXÉCUTER UNE ACTION ===================
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");   // pour bien lire les accents du formulaire

        if (!CsrfToken.isValid(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        switch (req.getServletPath()) {
            case "/login":
                login(req, resp);
                break;
            case "/register":
                register(req, resp);
                break;
            case "/logout":
                req.getSession().invalidate();   // la session et tout ce qu'elle contient sont détruits
                resp.sendRedirect(req.getContextPath() + "/login");
                break;
            default:
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void login(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = req.getParameter("email");
        try {
            User user = authService.login(email, req.getParameter("password"));

            if (user.getRole() == Role.PROFESSIONAL && !PROFESSIONAL_SPACE_AVAILABLE) {
                throw new BusinessRuleException("L'espace professionnel n'est pas encore disponible dans cette version.");
            }

            // Nouvel identifiant de session après connexion : protège contre le vol de session ("session fixation").
            req.changeSessionId();
            HttpSession session = req.getSession();
            session.removeAttribute(CsrfToken.SESSION_KEY);   // nouveau jeton CSRF pour la session connectée
            session.setAttribute(SessionKeys.USER_ID, user.getId());   // on stocke User.id, comme convenu dans API_CONTRACTS.md
            resp.sendRedirect(req.getContextPath() + homePathFor(user.getRole()));

        } catch (BusinessRuleException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("emailValue", email);   // on garde l'e-mail saisi, jamais le mot de passe
            req.setAttribute("csrfToken", CsrfToken.get(req.getSession()));
            req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
        }
    }

    private void register(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            // Aucun paramètre "rôle" : le service crée toujours un compte PATIENT.
            patientService.register(
                    req.getParameter("fullName"), req.getParameter("email"), req.getParameter("phone"),
                    req.getParameter("birthDate"), req.getParameter("password"), req.getParameter("confirmPassword"));

            // Redirect après POST : un rafraîchissement de la page ne recrée pas le compte.
            req.getSession().setAttribute("success", "Votre compte a été créé. Vous pouvez maintenant vous connecter.");
            resp.sendRedirect(req.getContextPath() + "/login");

        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("fullNameValue", req.getParameter("fullName"));
            req.setAttribute("emailValue", req.getParameter("email"));
            req.setAttribute("phoneValue", req.getParameter("phone"));
            req.setAttribute("birthDateValue", req.getParameter("birthDate"));
            req.setAttribute("csrfToken", CsrfToken.get(req.getSession()));
            req.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(req, resp);
        }
    }

    // =================== OUTILS ===================

    /** Vers quel espace envoyer l'utilisateur après connexion, selon son rôle. */
    private String homePathFor(Role role) {
        switch (role) {
            case ADMIN: return "/admin";                // espace du module C
            case PROFESSIONAL: return "/professional";  // à brancher quand le module B aura son contrôleur
            default: return "/patient";
        }
    }

    private Long currentUserId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (Long) session.getAttribute(SessionKeys.USER_ID);
    }

    /** Un message laissé en session par une action précédente est affiché une seule fois. */
    private void moveFlashMessagesToRequest(HttpServletRequest req, HttpSession session) {
        req.setAttribute("success", session.getAttribute("success"));
        session.removeAttribute("success");
    }
}
