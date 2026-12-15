package com.medipriority.service;

import com.medipriority.dao.MedicalDocumentDAO;
import com.medipriority.dto.UploadedFile;
import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.MedicalDocument;
import com.medipriority.entity.Patient;
import com.medipriority.util.BusinessRuleException;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Module A : gestion des documents médicaux (vérification, stockage sur disque, accès sécurisé).
 *
 * Règles du prototype (modifiables dans les constantes ci-dessous) :
 *  - formats : PDF, JPG, JPEG, PNG ;
 *  - 5 Mo maximum par fichier ;
 *  - 5 fichiers maximum par demande.
 *
 * Les fichiers sont enregistrés HORS du WAR, dans un dossier configurable (voir getStorageDirectory),
 * sous un nom aléatoire (UUID). La base ne garde que ce nom dans MedicalDocument.storedPath :
 * le chemin complet sur le disque n'apparaît jamais dans une URL ni dans une page.
 */
@Stateless
public class DocumentService {

    // ----- Limites (constantes faciles à modifier) -----
    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;   //convertir octet// 5 Mo //2*10
    public static final int MAX_FILES_PER_REQUEST = 5;
    public static final int MIN_FILES_PER_REQUEST = 0;                 // mettre 1 pour rendre un document obligatoire
    public static final String ALLOWED_FORMATS_TEXT = "PDF, JPG, JPEG ou PNG";

    // ----- Configuration du dossier de stockage -----
    public static final String STORAGE_DIR_PROPERTY = "medipriority.documents.dir";//jvm
    public static final String STORAGE_DIR_ENV = "MEDIPRIORITY_DOCUMENTS_DIR"; //windows(variable d'envirenement)

    private static final int MAX_NAME_LENGTH = 150; //caractere
    private static final Logger LOG = Logger.getLogger(DocumentService.class.getName());//(logs)journal

    @EJB private PatientGuard guard;
    @EJB private ProfessionalGuard professionalGuard;
    @EJB private MedicalDocumentDAO documentDao;

    // =================== VÉRIFICATION ===================

    /**
     * Vérifie tous les fichiers. Retourne un message d'erreur en français, ou null si tout est correct.
     * (Elle retourne le message au lieu de lancer une exception : l'appelant peut ainsi l'ajouter aux autres erreurs du formulaire.)
     */
    public String findFileProblem(List<UploadedFile> files) {
        int count = files == null ? 0 : files.size();
        if (count < MIN_FILES_PER_REQUEST) {
            return "Veuillez joindre au moins " + MIN_FILES_PER_REQUEST + " document(s).";
        }
        if (files == null) {
            return null;   // aucun document : autorisé tant que MIN_FILES_PER_REQUEST vaut 0
        }
        if (count > MAX_FILES_PER_REQUEST) {
            return "Vous pouvez joindre au maximum " + MAX_FILES_PER_REQUEST + " documents par demande.";
        }
        for (UploadedFile file : files) {
            String problem = findProblem(file);
            if (problem != null) return problem;
        }
        return null;
    }
 
    private String findProblem(UploadedFile file) { //validation des document medical
        String name = cleanFileName(file.originalName());
        if (name == null) {
            return "Le nom d'un des fichiers n'est pas valide.";
        }
        if (file.size() == 0) {
            return "Le fichier « " + name + " » est vide.";
        }
        if (file.size() > MAX_FILE_SIZE_BYTES) {
            return "Le fichier « " + name + " » dépasse " + (MAX_FILE_SIZE_BYTES / 1024 / 1024) + " Mo.";
        }
        String extension = extensionOf(name); //pdf jpg ..
        if (!extension.equals("pdf") && !extension.equals("jpg") && !extension.equals("jpeg") && !extension.equals("png")) {
            return "Le fichier « " + name + " » n'est pas autorisé. Formats acceptés : " + ALLOWED_FORMATS_TEXT + ".";
        }
        // On ne fait pas confiance au type annoncé par le navigateur : on lit les premiers octets du fichier.
        if (!detectRealType(file.content()).equals(typeForExtension(extension))) {
            return "Le contenu du fichier « " + name + " » ne correspond pas à son format.";
        }
        return null;
    }

    // =================== ENREGISTREMENT ===================

    /**
     * Écrit le fichier sur le disque puis enregistre le MedicalDocument en base.
     * Si l'enregistrement en base échoue, le fichier qui vient d'être écrit est supprimé.
     * Les fichiers doivent avoir été vérifiés avec findFileProblem avant.
     */
    public MedicalDocument saveDocument(AppointmentRequest request, UploadedFile file) {
        String displayName = cleanFileName(file.originalName());
        String extension = extensionOf(displayName);
        String storedName = UUID.randomUUID() + "." + (extension.equals("jpeg") ? "jpg" : extension);

        Path target = getStorageDirectory().resolve(storedName); //C:\Users\Dell\medipriority-documents\550e8400-e29b-41d4-a716-446655440000.pdf
        try {
            Files.createDirectories(target.getParent());//reupere le dossier parent de fichier 
            Files.write(target, file.content(), StandardOpenOption.CREATE_NEW); //Crée un nouveau fichier et refuse d'écraser un fichier existant.
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Écriture du document impossible", e);   // le détail reste dans le journal du serveur
            throw new BusinessRuleException("Le document n'a pas pu être enregistré. Veuillez réessayer plus tard.");
        }

        try {
            MedicalDocument document = new MedicalDocument(); //saub=vgarde sql
            document.setRequest(request);
            document.setFileName(displayName);
            document.setContentType(contentTypeFor(extension));   // déduit de la vérification, pas du navigateur
            document.setStoredPath(storedName);
            document.setSizeBytes(file.size());
            documentDao.save(document);
            return document;
        } catch (RuntimeException e) {
            deleteQuietly(target);
            throw e;
        }
    }

    /** Supprime du disque les fichiers de ces documents (nettoyage si la création de la demande échoue). */
    public void deleteStoredFiles(List<MedicalDocument> documents) {
        for (MedicalDocument document : documents) {
            Path path = resolveInsideStorage(document.getStoredPath());
            if (path != null) deleteQuietly(path);
        }
    }

    // =================== ACCÈS AUX DOCUMENTS ===================

    /** Le document d'un patient, uniquement si la demande lui appartient. */
    public MedicalDocument getDocumentForPatient(Long userId, Long documentId) {
        Patient patient = guard.requirePatient(userId);
        MedicalDocument document = documentId == null ? null : documentDao.findByIdAndPatient(documentId, patient.getId());
        if (document == null) {
            throw new BusinessRuleException("Document introuvable.");   // même message si le document est celui d'un autre patient
        }
        return document;
    }

    /**
     * POINT D'INTÉGRATION avec le module B : un professionnel autorisé peut ouvrir n'importe quel document.
     * Le futur contrôleur de B appelle cette méthode puis getFilePath() pour envoyer le fichier.
     */
    public MedicalDocument getDocumentForProfessional(Long userId, Long documentId) {
        professionalGuard.requireProfessional(userId);
        MedicalDocument document = documentDao.find(documentId);
        if (document == null) {
            throw new BusinessRuleException("Document introuvable.");
        }
        return document;
    }

    /** L'emplacement réel du fichier sur le disque. À n'utiliser que côté serveur (jamais affiché). */
    public Path getFilePath(MedicalDocument document) {
        Path path = resolveInsideStorage(document.getStoredPath()); //construire le chemin
        if (path == null || !Files.isRegularFile(path)) { //méthode prédéfinie de Java qui vérifie que le chemin désigne un fichier
            throw new BusinessRuleException("Le fichier de ce document est introuvable.");
        }
        return path;
    }

    // =================== OUTILS ===================

    /**
     * Dossier de stockage, choisi dans cet ordre :
     *  1. la propriété Java  -Dmedipriority.documents.dir=...
     *  2. la variable d'environnement MEDIPRIORITY_DOCUMENTS_DIR
     *  3. par défaut : le dossier « medipriority-documents » du répertoire personnel de l'utilisateur qui lance WildFly.
     */
    public Path getStorageDirectory() {
        String configured = System.getProperty(STORAGE_DIR_PROPERTY);//méthode prédéfinie de Java qui récupère une propriété système de la JVM
        if (configured == null || configured.isBlank()) {
            configured = System.getenv(STORAGE_DIR_ENV); //System.getenv() est une méthode prédéfinie de Java qui récupère une variable d'environnement du système d'exploitation
        }
        if (configured == null || configured.isBlank()) {
            configured = Paths.get(System.getProperty("user.home"), "medipriority-documents").toString();
        }
        return Paths.get(configured).toAbsolutePath().normalize(); //supprimer les . 
    }

    /**
     * Protection contre les chemins malveillants : le nom stocké doit rester DANS le dossier de stockage.
     * Un nom comme « ../../etc/passwd » est refusé (retourne null).
     */
    private Path resolveInsideStorage(String storedName) {
        if (storedName == null || storedName.isBlank()) return null;
        Path directory = getStorageDirectory();
        Path path = directory.resolve(storedName).normalize();
        return path.startsWith(directory) && !path.equals(directory) ? path : null;
    }

    /** Garde seulement le nom du fichier (sans dossier ni caractères de contrôle). Retourne null si le nom est inutilisable. */
    static String cleanFileName(String rawName) {
        if (rawName == null) return null;
        String name = rawName;
        name = name.substring(name.lastIndexOf('/') + 1);    // supprime un éventuel dossier : "../../a.pdf" -> "a.pdf"
        name = name.substring(name.lastIndexOf('\\') + 1);   // idem pour les chemins Windows
        name = name.replaceAll("\\p{Cntrl}", "").trim();
        if (name.isEmpty() || name.equals(".") || name.equals("..") || name.length() > MAX_NAME_LENGTH) return null;
        return name;
    }

    private static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String typeForExtension(String extension) {
        return extension.equals("jpeg") ? "jpg" : extension;
    }

    private static String contentTypeFor(String extension) {
        switch (typeForExtension(extension)) {
            case "pdf": return "application/pdf";
            case "png": return "image/png";
            default: return "image/jpeg";
        }
    }

    /** Reconnaît le vrai format d'après les premiers octets du fichier ("octets magiques"). Retourne "pdf", "jpg", "png" ou "inconnu". */
    private static String detectRealType(byte[] content) {
        if (startsWith(content, 0x25, 0x50, 0x44, 0x46, 0x2D)) return "pdf";                      // %PDF-
        if (startsWith(content, 0xFF, 0xD8, 0xFF)) return "jpg";                                  // JPEG
        if (startsWith(content, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) return "png";   // PNG
        return "inconnu";
    }

    private static boolean startsWith(byte[] content, int... expected) {
        if (content == null || content.length < expected.length) return false;
        for (int i = 0; i < expected.length; i++) {
            if ((content[i] & 0xFF) != expected[i]) return false;
        }
        return true;
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Suppression impossible d'un fichier temporaire", e);
        }
    }
}
