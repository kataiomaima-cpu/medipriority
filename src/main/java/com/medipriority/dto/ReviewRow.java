package com.medipriority.dto;

import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.PriorityAssessment;
import com.medipriority.util.Labels;

/**
 * Une ligne du tableau de bord professionnel : la ligne « demande » de l'espace patient (RequestRow)
 * + le nom du patient + la priorité validée (s'il y en a une).
 */
public class ReviewRow {

    private final RequestRow request;
    private final String patientName;
    private final String priorityLabel;   // "" si aucune priorité validée
    private final String priorityCss;     // urgent / high / medium / low

    public ReviewRow(AppointmentRequest request, PriorityAssessment active) {
        this.request = new RequestRow(request);
        this.patientName = request.getPatient().getUser().getFullName();
        this.priorityLabel = active == null ? "" : Labels.priority(active.getLevel());
        this.priorityCss = active == null ? "" : active.getLevel().name().toLowerCase();
    }

    public RequestRow getRequest() { return request; }
    public String getPatientName() { return patientName; }
    public String getPriorityLabel() { return priorityLabel; }
    public String getPriorityCss() { return priorityCss; }
}
