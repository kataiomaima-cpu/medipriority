package com.medipriority.controller;

import com.medipriority.dto.ReviewRow;
import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.MedicalDocument;
import com.medipriority.entity.PriorityAssessment;
import com.medipriority.entity.PriorityLevel;
import com.medipriority.entity.RequestStatus;
import com.medipriority.service.DocumentService;
import com.medipriority.service.PriorityAssessmentService;
import com.medipriority.service.ReviewService;
import com.medipriority.util.BusinessRuleException;
import com.medipriority.util.CsrfToken;
import com.medipriority.util.Labels;
import com.medipriority.util.SessionKeys;
import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Module B : espace professionnel. Le contrôleur reçoit la requête, appelle les services, puis affiche une JSP.
 * (L'accès est déjà protégé par ProfessionalAuthFilter : ici on sait que l'utilisateur est un professionnel.)
 *
 *   GET  /professional            : tableau de bord (liste des demandes)
 *   GET  /professional/review?id= : une demande (documents, analyse, décision, historique)
 *   GET  /professional/documents?id= : ouvre un document joint
 *   POST /professional/analyze, /correct, /priority
 */
@WebServlet("/professional/*")
public class ProfessionalController extends HttpServlet {

    @EJB private ReviewService reviewService;
    @EJB private PriorityAssessmentService priorityService;
    @EJB private DocumentService documentService;

    // ---------------------------------------------------------------- GET

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        moveFlashMessagesToRequest(req);

        if ("/review".equals(path)) {
            showReview(req, resp);
        } else if ("/documents".equals(path)) {
            sendDocument(req, resp);
        } else {
            showDashboard(req, resp);
        }
    }

    private void showDashboard(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        List<ReviewRow> rows = new ArrayList<>();
        int toExamine = 0, evaluated = 0, urgent = 0, high = 0, medium = 0, low = 0;
        Long firstToExamine = null;                     // la demande à examiner la plus ancienne (bouton de la bannière)
        for (AppointmentRequest r : reviewService.getRequests()) {
            PriorityAssessment active = priorityService.getActiveAssessment(r.getId());
            rows.add(new ReviewRow(r, active));

            if (r.getStatus() == RequestStatus.SUBMITTED || r.getStatus() == RequestStatus.UNDER_REVIEW) {
                toExamine++;
                if (firstToExamine == null) firstToExamine = r.getId();
            }
            if (active != null) {
                evaluated++;
                switch (active.getLevel()) {
                    case URGENT: urgent++; break;
                    case HIGH: high++; break;
                    case MEDIUM: medium++; break;
                    default: low++;
                }
            }
        }
        req.setAttribute("rows", rows);
        req.setAttribute("toExamine", toExamine);
        req.setAttribute("evaluated", evaluated);
        req.setAttribute("urgentCount", urgent);
        req.setAttribute("highCount", high);
        req.setAttribute("mediumCount", medium);
        req.setAttribute("lowCount", low);
        req.setAttribute("firstToExamine", firstToExamine);
        show(req, resp, "dashboard", "Demandes à examiner", "home");
    }

    private void showReview(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            Long id = parseId(req.getParameter("id"));
            AppointmentRequest request = reviewService.getRequest(id);
            req.setAttribute("appRequest", request);
            req.setAttribute("documents", reviewService.getDocuments(id));
            req.setAttribute("analyses", reviewService.getAnalyses(id));
            req.setAttribute("active", priorityService.getActiveAssessment(id));
            req.setAttribute("history", priorityService.getHistory(id));
            req.setAttribute("priorityLabels", priorityLabels());
            req.setAttribute("detail", new com.medipriority.dto.RequestRow(request));
            show(req, resp, "review", "Examen de la demande", "home");
        } catch (BusinessRuleException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    /** Envoie le fichier d'un document (même principe que l'espace patient : le fichier n'a pas d'adresse publique). */
    private void sendDocument(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Path file;
        MedicalDocument document;
        Long documentId = parseId(req.getParameter("id"));
        if (documentId == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            document = documentService.getDocumentForProfessional(userId(req), documentId);
            file = documentService.getFilePath(document);
        } catch (BusinessRuleException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (!Files.exists(file)) {                      // document de démonstration : pas de vrai fichier sur le disque
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        boolean download = "1".equals(req.getParameter("download"));
        String encodedName = URLEncoder.encode(document.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");

        resp.setContentType(document.getContentType());
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Cache-Control", "private, no-store");
        resp.setHeader("Content-Disposition", (download ? "attachment" : "inline") + "; filename*=UTF-8''" + encodedName);
        resp.setContentLengthLong(Files.size(file));
        try (OutputStream out = resp.getOutputStream()) {
            Files.copy(file, out);
        }
    }

    // ---------------------------------------------------------------- POST

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        if (!CsrfToken.isValid(req)) {                  // formulaire qui ne vient pas de notre site
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        HttpSession session = req.getSession();
        Long requestId = parseId(req.getParameter("requestId"));

        try {
            if ("/analyze".equals(path)) {
                reviewService.analyze(requestId);
                session.setAttribute("success", "Analyse des documents terminée. Vérifiez les informations extraites.");
            } else if ("/correct".equals(path)) {
                String date = req.getParameter("documentDate");
                reviewService.correct(parseId(req.getParameter("analysisId")),
                        req.getParameter("documentType"),
                        date == null || date.isBlank() ? null : LocalDate.parse(date),
                        req.getParameter("mentionedSpecialty"),
                        req.getParameter("writtenRecommendation"));
                session.setAttribute("success", "Informations corrigées.");
            } else if ("/priority".equals(path)) {
                String level = req.getParameter("level");
                priorityService.validatePriority(userId(req), requestId,
                        level == null || level.isBlank() ? null : PriorityLevel.valueOf(level),
                        req.getParameter("justification"));
                session.setAttribute("success", "Priorité validée.");
            }
        } catch (BusinessRuleException e) {
            session.setAttribute("error", e.getMessage());
        } catch (IllegalArgumentException e) {          // niveau de priorité inconnu ou date invalide
            session.setAttribute("error", "Valeur invalide dans le formulaire.");
        }
        resp.sendRedirect(req.getContextPath() + "/professional/review?id=" + requestId);
    }

    // ---------------------------------------------------------------- petites méthodes

    private Long userId(HttpServletRequest req) {
        return (Long) req.getSession().getAttribute(SessionKeys.USER_ID);
    }

    private Long parseId(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Un message laissé en session avant une redirection est affiché une seule fois. */
    private void moveFlashMessagesToRequest(HttpServletRequest req) {
        HttpSession session = req.getSession();
        req.setAttribute("success", session.getAttribute("success"));
        req.setAttribute("error", session.getAttribute("error"));
        session.removeAttribute("success");
        session.removeAttribute("error");
    }

    /** NIVEAU -> texte français, dans l'ordre d'affichage (sert au menu déroulant et à l'historique). */
    private Map<String, String> priorityLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        for (PriorityLevel level : new PriorityLevel[] {PriorityLevel.URGENT, PriorityLevel.HIGH, PriorityLevel.MEDIUM, PriorityLevel.LOW}) {
            labels.put(level.name(), Labels.priority(level));
        }
        return labels;
    }

    /** Affiche une JSP de l'espace professionnel. active = élément du menu à surligner. */
    private void show(HttpServletRequest req, HttpServletResponse resp, String view, String title, String active)
            throws ServletException, IOException {
        String fullName = reviewService.getProfessionalName(userId(req));
        req.setAttribute("currentName", fullName);
        req.setAttribute("currentInitials", Labels.initials(fullName));
        req.setAttribute("pageTitle", title);
        req.setAttribute("active", active);
        req.getRequestDispatcher("/WEB-INF/views/professional/" + view + ".jsp").forward(req, resp);
    }
}
