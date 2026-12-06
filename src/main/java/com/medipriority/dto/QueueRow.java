package com.medipriority.dto;

import com.medipriority.entity.PriorityAssessment;
import com.medipriority.util.Labels;
import com.medipriority.util.SpecialtyStyle;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Une ligne de la file d'attente, déjà prête à être affichée par la JSP. */
public class QueueRow {
    private final Long requestId;
    private final String patientName;
    private final String initials;
    private final int avatar;             // 0..5 : couleur de la pastille
    private final String patientInfo;     // "54 ans · 06 12 34 56 78"
    private final Long specialtyId;       // peut être null si la demande n'a pas de spécialité
    private final String specialtyName;
    private final String specialtyColor;
    private final String levelLabel;
    private final String cssClass;        // urgent / high / medium / low (couleur du badge)
    private final String justification;
    private final String createdText;
    private final String waitText;        // "2 h 05", "3 j"
    private final long createdMillis;

    public QueueRow(PriorityAssessment a) {
        var request = a.getRequest();
        var patient = request.getPatient();
        this.requestId = request.getId();
        this.patientName = patient.getUser().getFullName();
        this.initials = Labels.initials(patientName);
        this.avatar = (int) Math.floorMod(patient.getId() == null ? 0L : patient.getId(), 6L);
        String age = Labels.age(patient.getBirthDate());
        String phone = patient.getPhone() == null ? "" : patient.getPhone();
        this.patientInfo = age.isEmpty() ? phone : (phone.isEmpty() ? age : age + " · " + phone);
        this.specialtyId = request.getSpecialty() == null ? null : request.getSpecialty().getId();
        this.specialtyName = request.getSpecialty() == null ? "Non précisée" : request.getSpecialty().getName();
        this.specialtyColor = SpecialtyStyle.color(specialtyName);
        this.levelLabel = Labels.priority(a.getLevel());
        this.cssClass = a.getLevel().name().toLowerCase();
        this.justification = a.getJustification();
        LocalDateTime created = request.getCreatedAt();
        this.createdText = Labels.dateTime(created);
        this.waitText = created == null ? "" : Labels.duration(Duration.between(created, LocalDateTime.now()));
        this.createdMillis = created == null ? 0 : created.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public Long getRequestId() { return requestId; }
    public String getPatientName() { return patientName; }
    public String getInitials() { return initials; }
    public int getAvatar() { return avatar; }
    public String getPatientInfo() { return patientInfo; }
    public Long getSpecialtyId() { return specialtyId; }
    public String getSpecialtyName() { return specialtyName; }
    public String getSpecialtyColor() { return specialtyColor; }
    public String getLevelLabel() { return levelLabel; }
    public String getCssClass() { return cssClass; }
    public String getJustification() { return justification; }
    public String getCreatedText() { return createdText; }
    public String getWaitText() { return waitText; }
    public long getCreatedMillis() { return createdMillis; }
}
