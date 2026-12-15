package com.medipriority.controller;

import com.medipriority.service.AdminGuard;
import com.medipriority.util.SessionKeys;
import jakarta.ejb.EJB;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;

/**
 * Filtre = "gardien" placé devant TOUTES les URL /admin/*.
 * Avant AdminController, on vérifie :
 *   - un utilisateur est connecté (id en session) ?  sinon -> page de connexion (/login)
 *   - c'est un ADMIN ?                                sinon -> erreur 403
 */
@WebFilter("/admin/*")
public class AuthFilter implements Filter {
    //Injecte le service qui dit si c un admin
    @EJB private AdminGuard guard;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        //recupère la session sans créer une
        HttpSession session = req.getSession(false);
        Long userId = (session == null) ? null : (Long) session.getAttribute(SessionKeys.USER_ID);
        //pas connecté(redirect)
        if (userId == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
        } else if (!guard.isAdmin(userId)) {
            // pas admin (mssg forbidden)
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            req.getRequestDispatcher("/WEB-INF/views/admin/forbidden.jsp").forward(req, resp);
        } else {
            chain.doFilter(request, response);   // OK : on laisse passer vers AdminController
        }
    }
}
