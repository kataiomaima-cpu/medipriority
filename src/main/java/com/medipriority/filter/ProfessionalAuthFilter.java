package com.medipriority.filter;

import java.io.IOException;

import com.medipriority.service.ProfessionalGuard; /*thrown when a rule is broken */
import com.medipriority.util.BusinessRuleException;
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
 * Gardien placé devant TOUTES les URL /professional/* (même principe que PatientAuthFilter) :
 *   - pas connecté                      -> redirection vers /login ;
 *   - connecté mais pas professionnel   -> erreur 403 ;
 *   - sinon on laisse passer, et on prépare le jeton CSRF des formulaires.
 */
@WebFilter("/professional/*")
public class ProfessionalAuthFilter implements Filter {

    @EJB private ProfessionalGuard guard;/*to not write new Profe...()
    if we do, it'll create a new java object, which will be missing everything wilfly
    adds to a stateless class */

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        HttpSession session = req.getSession(false);
        Long userId = (session == null) ? null : (Long) session.getAttribute(SessionKeys.USER_ID);
        if (userId == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        try {
            guard.requireProfessional(userId); /*this one loads the user from the db */      // lève une exception si ce n'est pas un professionnel actif
        } catch (BusinessRuleException e) { /*error if the usr is not a PRO orthe account is deactivated */
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);//HTTP 403 forbidden, you are known, but not allowed
            return;
        }

        resp.setHeader("Cache-Control", "no-store");// tells the browser to not keep a copy of the page, cuz med data shouldnt
        //stay in the cache
        req.setAttribute("csrfToken", CsrfToken.get(session));// 2 creates random secret once per session
        //1 stores it in the request. Anyone who's hidden token don't match session's gets refused
        chain.doFilter(request, response);
    }
}
