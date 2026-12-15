package com.medipriority.controller;

import com.medipriority.dto.DocumentRow;
import com.medipriority.dto.RequestRow;
import com.medipriority.dto.UploadedFile;
import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.MedicalDocument;
import com.medipriority.entity.RequestStatus;
import com.medipriority.service.DocumentService;
import com.medipriority.service.RequestService;
import com.medipriority.util.BusinessRuleException;
import com.medipriority.util.CsrfToken;
import com.medipriority.util.ValidationException;
import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Le CONTROLLER des demandes de rendez-vous du patient.
 *   GET  /patient/requests           : liste « Mes demandes » (filtre facultatif ?status=UNDER_REVIEW)
 *   GET  /patient/requests/new       : formulaire de nouvelle demande
 *   POST /patient/requests/new       : enregistre la demande et ses documents (formulaire multipart)
 *   GET  /patient/requests/details   : détails et suivi d'une demande (?id=12)
 *
 * @MultipartConfig active la lecture des fichiers envoyés (Jakarta Servlet) et fixe les limites de taille.
 * Ces limites sont une première barrière : DocumentService revérifie tout.
 */
@WebServlet("/patient/requests/*")
@MultipartConfig(
        fileSizeThreshold = 1024 * 1024, // au-delà de 1 Mo, le fichier passe par le disque temporaire
        maxFileSize = DocumentService.MAX_FILE_SIZE_BYTES, // 5 Mo par fichier
        maxRequestSize = DocumentService.MAX_FILE_SIZE_BYTES * DocumentService.MAX_FILES_PER_REQUEST + 1024 * 1024)//26 Mo
public class RequestController extends PatientBaseController {

    @EJB private RequestService requestService;

    // =================== AFFICHER ===================
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();//écupère la partie supplémentaire de l'UR
        try {
            switch (path) {
                case "/":
                    showList(req, resp);
                    break;
                case "/new":
                    showForm(req, resp);
                    break;
                case "/details":
                    showDetails(req, resp);
                    break;
                default:
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (BusinessRuleException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);   // demande inexistante OU appartenant à un autre patient
        }
    }

    private void showList(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        RequestStatus filter = parseStatus(req.getParameter("status"));

        List<RequestRow> rows = new ArrayList<>();
        for (AppointmentRequest request : requestService.getMyRequests(userId(req), filter)) {
            rows.add(new RequestRow(request));
        }
        req.setAttribute("requests", rows);
        req.setAttribute("statusOptions", RequestRow.statusOptions());
        req.setAttribute("selectedStatus", filter == null ? "" : filter.name());
        moveFlashMessagesToRequest(req);//Elle transfère les messages de succès et d'erreur de la session vers la requête,
        show(req, resp, "requests", "Mes demandes", "requests");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        prepareFormPage(req);
        show(req, resp, "request-form", "Nouvelle demande", "new");
    }

    private void showDetails(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long userId = userId(req);
        Long requestId = parseId(req.getParameter("id"));

        AppointmentRequest request = requestService.getMyRequest(userId, requestId);   // refuse la demande d'un autre patient
        req.setAttribute("detail", new RequestRow(request, requestService.getAppointment(userId, requestId)));

        List<DocumentRow> documents = new ArrayList<>();
        for (MedicalDocument document : requestService.getDocuments(userId, requestId)) {
            documents.add(new DocumentRow(document));
        }
        req.setAttribute("documents", documents);
        moveFlashMessagesToRequest(req);//Transfère les messages de succès et d'erreur de la session vers la requête
        show(req, resp, "request-details", "Détails de la demande", "requests");
    }

    // =================== EXÉCUTER UNE ACTION ===================
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        if (!"/new".equals(req.getPathInfo())) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }

        // 1. Lecture des fichiers. Si un fichier dépasse la limite du conteneur, on affiche un message clair.
        List<UploadedFile> files;
        try {
            files = readUploadedFiles(req);
        } catch (IllegalStateException | ServletException e) {
            prepareFormPage(req);
            Map<String, String> errors = new LinkedHashMap<>();
            errors.put("documents", "Les documents sont trop volumineux (" + (DocumentService.MAX_FILE_SIZE_BYTES / 1024 / 1024)
                    + " Mo maximum par fichier, " + DocumentService.MAX_FILES_PER_REQUEST + " fichiers maximum).");
            req.setAttribute("errors", errors);
            show(req, resp, "request-form", "Nouvelle demande", "new");
            return;
        }

        // 2. Protection CSRF (le champ caché est lu après la lecture du formulaire multipart)
        if (!CsrfToken.isValid(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        // 3. Création de la demande. Le patient est celui de la SESSION : aucun identifiant de patient n'est lu dans le formulaire.
        try {
            AppointmentRequest created = requestService.createRequest(
                    userId(req), parseId(req.getParameter("specialtyId")), req.getParameter("reason"), files);

            // Post/Redirect/Get : si le patient actualise la page, la demande n'est pas envoyée une seconde fois.
            req.getSession().setAttribute("success", "Votre demande " + new RequestRow(created).getReference() + " a bien été envoyée.");
            resp.sendRedirect(req.getContextPath() + "/patient/requests/details?id=" + created.getId());

        } catch (ValidationException e) {
            prepareFormPage(req);
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("specialtyValue", parseId(req.getParameter("specialtyId")));
            req.setAttribute("reasonValue", req.getParameter("reason"));
            show(req, resp, "request-form", "Nouvelle demande", "new");
        } catch (BusinessRuleException e) {//errerur metier
            prepareFormPage(req);
            req.setAttribute("error", e.getMessage());
            req.setAttribute("specialtyValue", parseId(req.getParameter("specialtyId")));
            req.setAttribute("reasonValue", req.getParameter("reason"));
            show(req, resp, "request-form", "Nouvelle demande", "new");
        }
    }

    /** Transforme les « parts » du formulaire (champ "documents") en objets UploadedFile. Les champs sans fichier sont ignorés. */
    private List<UploadedFile> readUploadedFiles(HttpServletRequest req) throws IOException, ServletException {
        List<UploadedFile> files = new ArrayList<>();
        for (Part part : req.getParts()) {
            boolean isDocumentField = "documents".equals(part.getName());
            String submittedName = part.getSubmittedFileName();
            if (isDocumentField && submittedName != null && !submittedName.isEmpty()) {
                try (InputStream in = part.getInputStream()) { //inputdtram class java permet de lire un flus d'octet
                    files.add(new UploadedFile(submittedName, in.readAllBytes()));
                }
            }
        }
        return files;
    }

    // =================== OUTILS ===================

    /** Données communes du formulaire : liste des spécialités (lues en base) et limites affichées au patient. */
    private void prepareFormPage(HttpServletRequest req) {
        req.setAttribute("specialties", requestService.getSpecialties());
        req.setAttribute("maxFiles", DocumentService.MAX_FILES_PER_REQUEST);
        req.setAttribute("maxFileMb", DocumentService.MAX_FILE_SIZE_BYTES / 1024 / 1024);
        req.setAttribute("maxReason", RequestService.MAX_REASON_LENGTH);
        req.setAttribute("formats", DocumentService.ALLOWED_FORMATS_TEXT);
    }

    /** Un filtre inconnu est simplement ignoré (on affiche toutes les demandes). */
    private RequestStatus parseStatus(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return RequestStatus.valueOf(value);// ""
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
