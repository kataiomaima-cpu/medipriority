package com.medipriority.controller;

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
//java.* is for java tools like (files, path), streams (outputstream), encoding of names, dates, lists and maps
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
        for (AppointmentRequest r : reviewService.getRequests()/*every request that hasn't an appointment */) {
            PriorityAssessment active = priorityService.getActiveAssessment(r.getId());
            rows.add(new ReviewRow(r, active));

            if (r.getStatus() == RequestStatus.SUBMITTED || r.getStatus() == RequestStatus.UNDER_REVIEW) {
                toExamine++;
                if (firstToExamine == null) firstToExamine = r.getId();
            }
            if (active != null) {
                evaluated++; // not used or displayed 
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
            //-----------step1: which request?
            Long id = parseId(req.getParameter("id"));// id in the path, string, become digit
            AppointmentRequest request = reviewService.getRequest(id);//loading the request, BusinessRuleException if it's not working
            //--------------step2: collect everything the page needs
            req.setAttribute("appRequest", request);//used for patient name, the name apprequest is to avoid the clash
            req.setAttribute("documents", reviewService.getDocuments(id));// attached files
            req.setAttribute("analyses", reviewService.getAnalyses(id));//information extraite card
            req.setAttribute("activeAssessment", priorityService.getActiveAssessment(id));//used for priorite actuelle
            req.setAttribute("history", priorityService.getHistory(id));
            req.setAttribute("priorityLabels", priorityLabels());// urgent, medium...
            req.setAttribute("detail", new com.medipriority.dto.RequestRow(request));//used for reference, date, speciality, status label
            show(req, resp, "review", "Examen de la demande", "home");
        } catch (BusinessRuleException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    /** Envoie le fichier d'un document (même principe que l'espace patient : le fichier n'a pas d'adresse publique). */
    private void sendDocument(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Path file; //box that holds the location of a file on the disk
        MedicalDocument document; //box that holds the document record from the db
        //-------------step1: which document?
        Long documentId = parseId(req.getParameter("id"));// to digit
        if (documentId == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        //-------------step2: find and check permission
        try {
            document = documentService.getDocumentForProfessional(userId(req), documentId);// module A method(dial Assia)
            //checks if the user is professional
            file = documentService.getFilePath(document);// returns the path where the files exists on the server's disk
        } catch (BusinessRuleException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        //------------step3: is the file really on the disk?
        if (!Files.exists(file)) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        //------------step4: prepare the answer---
        boolean download = "1".equals(req.getParameter("download"));// that 1 is to choose the download format, which is in this case attachment
        //the browser saves the file to the Downloads folder
        String encodedName = URLEncoder.encode(document.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");

        resp.setContentType(document.getContentType());
        resp.setHeader("X-Content-Type-Options", "nosniff");// tells the browser what the file is(pdf, png...), and it must trust that type
        resp.setHeader("Cache-Control", "private, no-store");
        resp.setHeader("Content-Disposition", (download ? "attachment" : "inline") + "; filename*=UTF-8''" + encodedName);
        //inline shows the file in the browser, attachment downloads it
        resp.setContentLengthLong(Files.size(file));//tells the browser the size of the file
        //send the bytes
        try (OutputStream out = resp.getOutputStream()) {
            //output stream: abc class for writing a stream of 8-bit bytes to a destination like a file, memory buffer...
            Files.copy(file, out);
        }
    }

    // ---------------------------------------------------------------- POST

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // 3 acts: /pro/analyze: calls reviewService.analyse
        // /pro/correct: calls reviewService.correct
        // /pro/priority: priorityService.validatePriority
        /*----------------------Step1: protect the form (csrf attack) */
        req.setCharacterEncoding("UTF-8");
        if (!CsrfToken.isValid(req)) { // verification, secret token(unique, rand and scrt value generated by a server)
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        /*-------------------Step2: read the basics------ */
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        HttpSession session = req.getSession();
        Long requestId = parseId(req.getParameter("requestId"));
        // 3 branches
        try {
            if ("/analyze".equals(path)) {// analyze doc, store a success msg in the session
                reviewService.analyze(requestId);
                session.setAttribute("success", "Analyse des documents terminée. Vérifiez les informations extraites.");

            } else if ("/correct".equals(path)) {// reads the 4 fields the doctor typed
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
                        level == null || level.isBlank() ? null : PriorityLevel.valueOf(level),//enum value (urgente)
                        req.getParameter("justification"));//btw the rules are in service, not here ofc
                session.setAttribute("success", "Priorité validée.");
            }
            //block of errors
        } catch (BusinessRuleException e) {
            session.setAttribute("error", e.getMessage());
        } catch (IllegalArgumentException e) {          // niveau de priorité inconnu ou date invalide
            session.setAttribute("error", "Valeur invalide dans le formulaire.");
        }
        resp.sendRedirect(req.getContextPath() + "/professional/review?id=" + requestId);
    }

    // ---------------------------------------------------------------- petites méthodes

    private Long userId(HttpServletRequest req) { //reads the logged in user's number from the session
    //the id never comes from the form, so nobody can pretend to be another doctor
        return (Long) req.getSession().getAttribute(SessionKeys.USER_ID);
    }

    private Long parseId(String value) {//turns "7" to the number 7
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
