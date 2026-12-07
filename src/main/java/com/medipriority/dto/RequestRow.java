package com.medipriority.dto;

import com.medipriority.entity.Appointment;
import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.AppointmentStatus;
import com.medipriority.entity.RequestStatus;
import com.medipriority.util.Labels;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Une demande prête à être affichée (même idée que QueueRow dans le module C).
 *
 * Pourquoi un DTO ? Les JSP n'ont ainsi que des textes simples à afficher : libellé français du statut,
 * date lisible, étapes de la timeline... Et on évite de toucher à des relations JPA après la fin de la transaction.
 *
 * La timeline est déduite UNIQUEMENT du statut réel de la demande (RequestStatus) :
 * aucune étape n'est affichée comme terminée si le statut ne le confirme pas.
 */
public class RequestRow {

    // Les 4 valeurs de RequestStatus, dans l'ordre du parcours, avec leur libellé français.
    private static final RequestStatus[] STEPS = {
        RequestStatus.SUBMITTED, RequestStatus.UNDER_REVIEW, RequestStatus.PRIORITIZED, RequestStatus.SCHEDULED
    };

    private final Long id;
    private final String reference;
    private final String specialtyName;
    private final String specialtyIcon;
    private final String reason;
    private final String reasonShort;
    private final String createdText;
    private final String createdFullText;
    private final RequestStatus status;
    private final String statusLabel;
    private final String statusCss;
    private final String statusMessage;
    private final List<TimelineStep> steps;

    private final boolean hasAppointment;
    private String appointmentDay = "";
    private String appointmentStart = "";
    private String appointmentEnd = "";
    private String appointmentStatusLabel = "";
    private String appointmentStatusCss = "";

    public RequestRow(AppointmentRequest request) {
        this(request, null);
    }

    /** appointment peut être null : la demande n'a pas encore de rendez-vous. */
    public RequestRow(AppointmentRequest request, Appointment appointment) {
        this.id = request.getId();
        this.reference = reference(request);
        this.specialtyName = request.getSpecialty() == null ? "Non précisée" : request.getSpecialty().getName();
        this.specialtyIcon = iconFor(specialtyName);
        this.reason = request.getReason() == null ? "" : request.getReason();
        this.reasonShort = reason.length() > 80 ? reason.substring(0, 80) + "…" : reason;
        this.createdText = Labels.day(request.getCreatedAt());
        this.createdFullText = Labels.dateTime(request.getCreatedAt());
        this.status = request.getStatus();
        this.statusLabel = statusLabel(status);
        this.statusCss = statusCss(status);
        this.statusMessage = statusMessage(status);
        this.steps = buildSteps(status);

        this.hasAppointment = appointment != null;
        if (appointment != null) {
            this.appointmentDay = Labels.day(appointment.getSlotStart());
            this.appointmentStart = Labels.time(appointment.getSlotStart());
            this.appointmentEnd = Labels.time(appointment.getSlotEnd());
            this.appointmentStatusLabel = Labels.status(appointment.getStatus());
            this.appointmentStatusCss = appointmentStatusCss(appointment.getStatus());
        }
    }

    // =================== Libellés (valeurs exactes de l'enum RequestStatus) ===================

    public static String statusLabel(RequestStatus status) {
        switch (status) {
            case SUBMITTED: return "Demande envoyée";
            case UNDER_REVIEW: return "En cours d'examen";
            case PRIORITIZED: return "Demande évaluée";
            case SCHEDULED: return "Rendez-vous attribué";
            default: return status.name();
        }
    }

    /** Nom de la classe CSS du badge (patient.css). */
    public static String statusCss(RequestStatus status) {
        switch (status) {
            case SUBMITTED: return "submitted";
            case UNDER_REVIEW: return "review";
            case PRIORITIZED: return "evaluated";
            case SCHEDULED: return "scheduled";
            default: return "submitted";
        }
    }

    private static String statusMessage(RequestStatus status) {
        switch (status) {
            case SUBMITTED: return "Votre demande a bien été envoyée. Un professionnel de santé va l'examiner.";
            case UNDER_REVIEW: return "Votre demande est en cours d'examen par un professionnel de santé.";
            case PRIORITIZED: return "Votre demande a été évaluée. Un rendez-vous vous sera attribué prochainement.";
            case SCHEDULED: return "Un rendez-vous vous a été attribué. Retrouvez-le dans les détails de la demande.";
            default: return "";
        }
    }

    private static String appointmentStatusCss(AppointmentStatus status) {
        switch (status) {
            case DONE: return "done";
            case CANCELLED: return "cancelled";
            default: return "planned";
        }
    }

    /**
     * Étapes de la timeline. Une étape est :
     *  - "done"    si la demande a déjà atteint ce statut (ou un statut plus avancé) ;
     *  - "current" pour UNDER_REVIEW tant que l'examen n'est pas terminé ;
     *  - "todo"    sinon.
     */
    private static List<TimelineStep> buildSteps(RequestStatus current) {
        int currentIndex = indexOf(current);
        List<TimelineStep> list = new ArrayList<>();
        for (int i = 0; i < STEPS.length; i++) {
            String state;
            if (i < currentIndex) {
                state = "done";
            } else if (i == currentIndex) {
                state = (current == RequestStatus.UNDER_REVIEW) ? "current" : "done";
            } else {
                state = "todo";
            }
            list.add(new TimelineStep(statusLabel(STEPS[i]), state));
        }
        return list;
    }

    private static int indexOf(RequestStatus status) {
        for (int i = 0; i < STEPS.length; i++) {
            if (STEPS[i] == status) return i;
        }
        return 0;
    }

    /** Numéro de demande lisible : D-2026-0143 (année de création + identifiant sur 4 chiffres). */
    private static String reference(AppointmentRequest request) {
        LocalDateTime created = request.getCreatedAt();
        int year = created == null ? LocalDateTime.now().getYear() : created.getYear();
        long number = request.getId() == null ? 0 : request.getId();
        return "D-" + year + "-" + String.format("%04d", number);
    }

    /** Nom de l'icône du sprite SVG (includes/header.jsp), choisie d'après le nom de la spécialité. */
    private static String iconFor(String specialtyName) {
        String n = Normalizer.normalize(specialtyName, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
        if (n.contains("cardio")) return "heart";
        if (n.contains("pneumo")) return "lungs";
        if (n.contains("neuro")) return "brain";
        if (n.contains("ophtalmo")) return "eye";
        if (n.contains("gastro")) return "stomach";
        if (n.contains("dermato")) return "skin";
        return "stethoscope";
    }

    // =================== Filtre par statut (page « Mes demandes ») ===================

    /** Une option du filtre : valeur Java (SUBMITTED...) + libellé français. */
    public static class StatusOption {
        private final String value;
        private final String label;

        public StatusOption(String value, String label) {
            this.value = value;
            this.label = label;
        }

        public String getValue() { return value; }
        public String getLabel() { return label; }
    }

    public static List<StatusOption> statusOptions() {
        List<StatusOption> options = new ArrayList<>();
        for (RequestStatus s : STEPS) {
            options.add(new StatusOption(s.name(), statusLabel(s)));
        }
        return options;
    }

    // =================== Getters (utilisés par les JSP) ===================

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public String getSpecialtyName() { return specialtyName; }
    public String getSpecialtyIcon() { return specialtyIcon; }
    public String getReason() { return reason; }
    public String getReasonShort() { return reasonShort; }
    public String getCreatedText() { return createdText; }
    public String getCreatedFullText() { return createdFullText; }
    public RequestStatus getStatus() { return status; }
    public String getStatusLabel() { return statusLabel; }
    public String getStatusCss() { return statusCss; }
    public String getStatusMessage() { return statusMessage; }
    public List<TimelineStep> getSteps() { return steps; }
    public boolean isHasAppointment() { return hasAppointment; }
    public String getAppointmentDay() { return appointmentDay; }
    public String getAppointmentStart() { return appointmentStart; }
    public String getAppointmentEnd() { return appointmentEnd; }
    public String getAppointmentStatusLabel() { return appointmentStatusLabel; }
    public String getAppointmentStatusCss() { return appointmentStatusCss; }
}
