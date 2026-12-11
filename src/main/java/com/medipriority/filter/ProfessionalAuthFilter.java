package com.medipriority.filter;

import com.medipriority.service.ProfessionalGuard;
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
import java.io.IOException;

/**
 * Gardien placé devant TOUTES les URL /professional/* (même principe que PatientAuthFilter) :
 *   - pas connecté                      -> redirection vers /login ;
 *   - connecté mais pas professionnel   -> erreur 403 ;
 *   - sinon on laisse passer, et on prépare le jeton CSRF des formulaires.
 */
@WebFilter("/professional/*")
public class ProfessionalAuthFilter implements Filter {

    @EJB private ProfessionalGuard guard;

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
            guard.requireProfessional(userId);       // lève une exception si ce n'est pas un professionnel actif
        } catch (BusinessRuleException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        resp.setHeader("Cache-Control", "no-store");
        req.setAttribute("csrfToken", CsrfToken.get(session));
        chain.doFilter(request, response);
    }
}
