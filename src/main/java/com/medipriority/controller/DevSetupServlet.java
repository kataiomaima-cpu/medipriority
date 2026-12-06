package com.medipriority.controller;

import com.medipriority.service.AdminGuard;
import com.medipriority.service.DemoDataService;
import com.medipriority.util.SessionKeys;
import jakarta.ejb.EJB;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/**
 * OUTIL DE DÉVELOPPEMENT du Module C (à supprimer à l'intégration).
 *   GET  /dev/module-c           : crée les données fictives si besoin, "connecte" un admin, ouvre l'espace admin.
 *   POST /dev/module-c/simulate  : ajoute une nouvelle demande priorisée (bouton "Simuler" du tableau de bord).
 */
@WebServlet({"/dev/module-c", "/dev/module-c/simulate"})
public class DevSetupServlet extends HttpServlet {

    @EJB private DemoDataService demoData;
    @EJB private AdminGuard guard;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Long adminId = demoData.ensureAdmin();
        demoData.ensureHistory();
        req.getSession().setAttribute(SessionKeys.USER_ID, adminId);
        resp.sendRedirect(req.getContextPath() + "/admin");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Long userId = (Long) req.getSession().getAttribute(SessionKeys.USER_ID);
        if (!guard.isAdmin(userId)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        demoData.addRandomRequest();
        resp.setStatus(204);   // "OK, rien à afficher" : la page se met à jour toute seule
    }
}
