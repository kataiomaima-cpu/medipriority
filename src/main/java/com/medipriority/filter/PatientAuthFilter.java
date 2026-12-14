package com.medipriority.filter;

import java.io.IOException; /*to check if this is an active personal */
 
import com.medipriority.service.PatientGuard;
import com.medipriority.util.CsrfToken;
import com.medipriority.util.SessionKeys;

import jakarta.ejb.EJB;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Filtre = "gardien" placé devant TOUTES les URL /patient/*, avant les contrôleurs.
 *   - personne n'est connecté (pas d'id en session) -> redirection vers /login ;
 *   - connecté mais pas patient actif (par ex. un administrateur) -> erreur 403 ;
 *   - sinon on laisse passer.
 * Il prépare aussi le jeton CSRF utilisé par les formulaires et interdit la mise en cache des pages privées.
 */
@WebFilter("/patient/*")
public class PatientAuthFilter implements Filter {

    @EJB private PatientGuard guard; /*this is an injection
    we don't write new PatientGuard() 
    the annotation tells wildfly to create the objct and hand it to me*/

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        HttpSession session = req.getSession(false); /*give me the session if it exists
        but don't create one */
        Long userId = (session == null) ? null : (Long) session.getAttribute(SessionKeys.USER_ID);

        if (userId == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if (!guard.isPatient(userId)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        // Une page privée ne doit pas rester dans le cache du navigateur (bouton « retour » après déconnexion).
        resp.setHeader("Cache-Control", "no-store");
        req.setAttribute("csrfToken", CsrfToken.get(session));
        chain.doFilter(request, response);
    }
}
