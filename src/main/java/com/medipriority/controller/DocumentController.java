package com.medipriority.controller;

import com.medipriority.entity.MedicalDocument;
import com.medipriority.service.DocumentService;
import com.medipriority.util.BusinessRuleException;
import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Le CONTROLLER qui envoie un document au patient.
 *   GET /patient/documents/view?id=5                 : affiche le document dans le navigateur
 *   GET /patient/documents/view?id=5&download=1      : le télécharge
 *
 * Le fichier est dans un dossier privé : il n'a PAS d'adresse publique. Le patient ne connaît que l'identifiant
 * du document, et le service vérifie que ce document appartient bien à l'une de SES demandes.
 * (URL sous /patient/* : elle est donc aussi protégée par PatientAuthFilter.)
 */
@WebServlet("/patient/documents/view")
public class DocumentController extends PatientBaseController {

    @EJB private DocumentService documentService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Path file;
        MedicalDocument document;
        try {
            document = documentService.getDocumentForPatient(userId(req), parseId(req.getParameter("id")));
            file = documentService.getFilePath(document);
        } catch (BusinessRuleException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);   // inexistant, ou document d'un autre patient
            return;
        }

        boolean download = "1".equals(req.getParameter("download"));

        resp.setContentType(document.getContentType());   // type vérifié à l'envoi (PDF, JPEG ou PNG), jamais du HTML
        resp.setHeader("X-Content-Type-Options", "nosniff");//nosniff indique au navigateur de respecter le type de contenu déclaré, sans essayer de le deviner.
        resp.setHeader("Cache-Control", "private, no-store");//Demande aux caches de ne pas conserver le document confidentiel.
        resp.setHeader("Content-Disposition", (download ? "attachment" : "inline") + "; " + fileNameHeader(document.getFileName()));//Choisit entre téléchargement (attachment) et affichage (inline
        resp.setContentLengthLong(Files.size(file));

        try (OutputStream out = resp.getOutputStream()) { //afficher vers le navig
            Files.copy(file, out); //resp.getOutputStream()recupere le flux de la sortie de la requette
        }//transmet le contenu binaire vers le navigateur
    }

    /** Partie « filename » de l'en-tête HTTP, encodée pour accepter les accents et empêcher toute injection dans l'en-tête. */
    private String fileNameHeader(String fileName) {//sécurise et adapte le nom du document pour son utilisation dans les en-têtes HTTP.
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");//	Bilan%20m%C3%A9dical.pdf
        return "filename*=UTF-8''" + encoded;
    }//filename* : indique que le nom du fichier est encodé
}
