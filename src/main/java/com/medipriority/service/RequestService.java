package com.medipriority.service;

import com.medipriority.dao.MedicalDocumentDAO;
import com.medipriority.dao.RequestDAO;
import com.medipriority.dao.SpecialtyDAO;
import com.medipriority.dao.AppointmentDAO;
import com.medipriority.dto.UploadedFile;
import com.medipriority.entity.Appointment;
import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.MedicalDocument;
import com.medipriority.entity.Patient;
import com.medipriority.entity.RequestStatus;
import com.medipriority.entity.Specialty;
import com.medipriority.util.BusinessRuleException;
import com.medipriority.util.ValidationException;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Module A : création et consultation des demandes de rendez-vous d'un patient.
 *
 * Deux règles de sécurité importantes :
 *  - on part toujours du patient CONNECTÉ (userId de la session), jamais d'un identifiant envoyé par le formulaire ;
 *  - toute lecture d'une demande passe par une requête limitée à ce patient (RequestDAO.findByIdAndPatient).
 *
 * Ce service ne touche jamais à la priorité, à l'analyse ni aux rendez-vous : ils appartiennent aux modules B et C.
 */
@Stateless
public class RequestService {

    public static final int MIN_REASON_LENGTH = 10;
    public static final int MAX_REASON_LENGTH = 1000;   // même limite que la colonne AppointmentRequest.reason

    @EJB private PatientGuard guard;
    @EJB private RequestDAO requestDao;
    @EJB private MedicalDocumentDAO documentDao;
    @EJB private SpecialtyDAO specialtyDao;          // DAO existant (module C), réutilisé en lecture
    @EJB private AppointmentDAO appointmentDao;      // DAO existant (module C), réutilisé en lecture
    @EJB private DocumentService documentService;

    // =================== CRÉATION ===================

    /**
     * Crée la demande (statut SUBMITTED) et enregistre ses documents. Tout est dans la même transaction :
     * si quelque chose échoue, la base est annulée ET les fichiers déjà écrits sur le disque sont supprimés.
     */
    public AppointmentRequest createRequest(Long userId, Long specialtyId, String reason, List<UploadedFile> files) {
        Patient patient = guard.requirePatient(userId);

        // 1. Vérifications (aucune écriture tant qu'il reste une erreur)
        Map<String, String> errors = new LinkedHashMap<>();
        Specialty specialty = checkSpecialty(errors, specialtyId);
        String cleanReason = checkReason(errors, reason);
        String fileProblem = documentService.findFileProblem(files);
        if (fileProblem != null) {
            errors.put("documents", fileProblem);
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        // 2. La demande : le patient connecté, la spécialité, le motif, la date et le statut initial.
        //    Le patient ne choisit ni son statut ni sa priorité.
        AppointmentRequest request = new AppointmentRequest();
        request.setPatient(patient);
        request.setSpecialty(specialty);
        request.setReason(cleanReason);
        request.setStatus(RequestStatus.SUBMITTED);
        request.setCreatedAt(LocalDateTime.now());
        requestDao.save(request);

        // 3. Les documents. En cas d'erreur, on supprime les fichiers déjà écrits avant de relancer l'exception.
        List<MedicalDocument> savedDocuments = new ArrayList<>();
        try {
            if (files != null) {
                for (UploadedFile file : files) {
                    savedDocuments.add(documentService.saveDocument(request, file));
                }
            }
        } catch (RuntimeException e) {
            documentService.deleteStoredFiles(savedDocuments);
            throw e;
        }
        return request;
    }

    /** Les spécialités proposées dans le formulaire (lues en base, jamais écrites dans le HTML). */
    public List<Specialty> getSpecialties() {
        return specialtyDao.findAll();
    }

    // =================== CONSULTATION ===================

    /** Toutes les demandes du patient connecté, de la plus récente à la plus ancienne. status = null : tous les statuts. */
    public List<AppointmentRequest> getMyRequests(Long userId, RequestStatus status) {
        Patient patient = guard.requirePatient(userId);
        return requestDao.findByPatient(patient.getId(), status, 0);
    }

    /** Les dernières demandes (tableau de bord). */
    public List<AppointmentRequest> getRecentRequests(Long userId, int max) {
        Patient patient = guard.requirePatient(userId);
        return requestDao.findByPatient(patient.getId(), null, max);
    }

    /** Une demande du patient connecté. Si elle n'existe pas OU appartient à un autre patient : même erreur. */
    public AppointmentRequest getMyRequest(Long userId, Long requestId) {
        Patient patient = guard.requirePatient(userId);
        AppointmentRequest request = requestId == null ? null : requestDao.findByIdAndPatient(requestId, patient.getId());
        if (request == null) {
            throw new BusinessRuleException("Demande introuvable.");
        }
        return request;
    }

    public List<MedicalDocument> getDocuments(Long userId, Long requestId) {
        getMyRequest(userId, requestId);   // vérifie que la demande appartient bien au patient
        return documentDao.findByRequest(requestId);
    }

    /** Le rendez-vous attribué par le module C à cette demande, ou null s'il n'y en a pas encore. */
    public Appointment getAppointment(Long userId, Long requestId) {
        getMyRequest(userId, requestId);
        return appointmentDao.findByRequest(requestId);
    }

    public Appointment getNextAppointment(Long userId) {
        Patient patient = guard.requirePatient(userId);
        return requestDao.findNextAppointment(patient.getId());
    }

    // =================== VÉRIFICATIONS ===================

    private Specialty checkSpecialty(Map<String, String> errors, Long specialtyId) {
        if (specialtyId == null) {
            errors.put("specialty", "Veuillez choisir une spécialité médicale.");
            return null;
        }
        Specialty specialty = specialtyDao.find(specialtyId);
        if (specialty == null) {
            errors.put("specialty", "La spécialité choisie n'existe pas.");
        }
        return specialty;
    }

    /** Retourne le motif nettoyé (sans espaces au début et à la fin). */
    private String checkReason(Map<String, String> errors, String reason) {
        String clean = reason == null ? "" : reason.trim();
        if (clean.isEmpty()) {
            errors.put("reason", "Le motif de la consultation est obligatoire.");
        } else if (clean.length() < MIN_REASON_LENGTH) {
            errors.put("reason", "Décrivez le motif en quelques mots (au moins " + MIN_REASON_LENGTH + " caractères).");
        } else if (clean.length() > MAX_REASON_LENGTH) {
            errors.put("reason", "Le motif ne doit pas dépasser " + MAX_REASON_LENGTH + " caractères.");
        }
        return clean;
    }
}
//