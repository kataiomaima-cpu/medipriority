

package com.medipriority.service;

import com.medipriority.dao.AppointmentDAO;
import com.medipriority.dao.AuditLogDAO;
import com.medipriority.dao.HistoryDAO;
import com.medipriority.dao.PriorityAssessmentDAO;
import com.medipriority.dao.QueueDAO;
import com.medipriority.dao.SlotDAO;
import com.medipriority.entity.*;
import com.medipriority.util.BusinessRuleException;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.util.List;


/**
 * Module C : attribution d'un créneau à une demande, puis suivi du statut du rendez-vous.
 * Chaque méthode s'exécute dans UNE transaction (EJB @Stateless) : si une exception est levée,
 * tout est annulé et la base reste cohérente.
 */
@Stateless
public class AppointmentService {

    @EJB private AdminGuard guard;
    @EJB private QueueDAO queueDao;
    @EJB private PriorityAssessmentDAO assessmentDao;   // DAO du Module B : lecture de la priorité validée
    @EJB private SlotDAO slotDao;
    @EJB private AppointmentDAO appointmentDao;
    @EJB private AuditLogDAO auditDao;                  // historique commun
    @EJB private HistoryDAO historyDao;                 // lecture de l'historique d'un rendez-vous

    public List<Appointment> list() { return appointmentDao.findAll(); }

    /** Historique d'un rendez-vous (attribution, fin, annulation...), du plus ancien au plus récent. */
    public List<AuditLog> history(Long appointmentId) {
        Appointment a = appointmentId == null ? null : appointmentDao.find(appointmentId);
        if (a == null) throw new BusinessRuleException("Rendez-vous introuvable.");
        return historyDao.forAppointment(a.getId(), a.getRequest().getId());
    }

    /** Attribue un créneau libre à une demande de la file. */
    public void assign(Long adminUserId, Long requestId, Long slotId) {
        User admin = guard.requireAdmin(adminUserId);
        //on cherche demande 
        AppointmentRequest request = requestId == null ? null : queueDao.findRequest(requestId);
        if (request == null) throw new BusinessRuleException("Demande introuvable.");

        // Règle : seule une priorité VALIDÉE par un professionnel permet d'attribuer un rendez-vous.
        if (request.getStatus() != RequestStatus.PRIORITIZED || assessmentDao.findActiveByRequest(requestId) == null) {
            throw new BusinessRuleException("Cette demande n'a pas de priorité validée par un professionnel.");
        }
        //on cherche le creneau
        Slot slot = slotId == null ? null : slotDao.findForUpdate(slotId);
        if (slot == null) throw new BusinessRuleException("Créneau introuvable.");
        if (!slot.isAvailable()) throw new BusinessRuleException("Ce créneau n'est plus disponible.");
        if (request.getSpecialty() == null || !slot.getSpecialty().getId().equals(request.getSpecialty().getId())) {
            throw new BusinessRuleException("Le créneau n'appartient pas à la spécialité de la demande.");
        }

        // Le modèle commun a une relation 1-1 demande/rendez-vous :
        //  si un rendez-vous annulé existe déjà, on le réutilise.
        Appointment appointment = appointmentDao.findByRequest(requestId);
        if (appointment == null) {
            appointment = new Appointment();
            appointment.setRequest(request);
        }
        //on modifie le debut et fin du RDV
        appointment.setSlotStart(slot.getSlotStart());
        appointment.setSlotEnd(slot.getSlotEnd());
        appointment.setStatus(AppointmentStatus.PLANNED);
        appointmentDao.save(appointment);

        slot.setAppointment(appointment);                // le créneau est pris
        request.setStatus(RequestStatus.SCHEDULED);      // la demande quitte la file

        auditDao.save(AuditLog.of(admin, "APPOINTMENT_ASSIGNED", "AppointmentRequest", requestId,
                "slot=" + slot.getLabel()));
    }

    /** Termine (DONE) ou annule (CANCELLED) un rendez-vous planifié. */
    public void changeStatus(Long adminUserId, Long appointmentId, AppointmentStatus newStatus) {
        User admin = guard.requireAdmin(adminUserId);

        Appointment appointment = appointmentId == null ? null : appointmentDao.find(appointmentId);
        if (appointment == null) throw new BusinessRuleException("Rendez-vous introuvable.");
        // deja terminé
        if (appointment.getStatus() != AppointmentStatus.PLANNED) {
            throw new BusinessRuleException("Ce rendez-vous est déjà clôturé.");
        }
        //verifier status
        if (newStatus != AppointmentStatus.DONE && newStatus != AppointmentStatus.CANCELLED) {
            throw new BusinessRuleException("Statut invalide.");
        }

        if (newStatus == AppointmentStatus.CANCELLED) {
            // Annulation : le créneau est libéré et la demande retourne dans la file.
            Slot slot = slotDao.findByAppointment(appointmentId);
            if (slot != null) slot.setAppointment(null);
            appointment.getRequest().setStatus(RequestStatus.PRIORITIZED);
        }
        appointment.setStatus(newStatus);

        auditDao.save(AuditLog.of(admin, "APPOINTMENT_" + newStatus.name(), "Appointment", appointmentId, null));
    }
}
