package com.medipriority.dto;

import com.medipriority.entity.Appointment;
import com.medipriority.entity.AppointmentStatus;
import com.medipriority.util.Labels;
import com.medipriority.util.SpecialtyStyle;

/** Une ligne de la liste des rendez-vous, prête à être affichée par la JSP. */
public class AppointmentRow {
    private final Long id;
    private final String dateText;      // 03/12/2026 09:00
    private final String timeText;      // 09:00
    private final String dayText;       // 3 déc. 2026
    private final String isoDate;
    private final String patientName;
    private final String initials;
    private final int avatar;
    private final Long specialtyId;
    private final String specialtyName;
    private final String specialtyColor;
    private final String professional;
    private final String statusLabel;
    private final String cssClass;     // planned / done / cancelled
    private final boolean planned;     // true : on peut encore terminer ou annuler

    public AppointmentRow(Appointment a, String professional) {
        var patient = a.getRequest().getPatient();
        this.id = a.getId();
        this.dateText = Labels.dateTime(a.getSlotStart());
        this.timeText = Labels.time(a.getSlotStart());
        this.dayText = Labels.day(a.getSlotStart());
        this.isoDate = a.getSlotStart() == null ? "" : a.getSlotStart().toLocalDate().toString();
        this.patientName = patient.getUser().getFullName();
        this.initials = Labels.initials(patientName);
        this.avatar = (int) Math.floorMod(patient.getId() == null ? 0L : patient.getId(), 6L);
        this.specialtyId = a.getRequest().getSpecialty() == null ? null : a.getRequest().getSpecialty().getId();
        this.specialtyName = a.getRequest().getSpecialty() == null ? "Non précisée" : a.getRequest().getSpecialty().getName();
        this.specialtyColor = SpecialtyStyle.color(specialtyName);
        this.professional = professional == null || professional.isBlank() ? "" : professional;
        this.statusLabel = Labels.status(a.getStatus());
        this.cssClass = a.getStatus().name().toLowerCase();
        this.planned = a.getStatus() == AppointmentStatus.PLANNED;
    }

    public AppointmentRow(Appointment a) { this(a, ""); }

    public Long getId() { return id; }
    public String getDateText() { return dateText; }
    public String getTimeText() { return timeText; }
    public String getDayText() { return dayText; }
    public String getIsoDate() { return isoDate; }
    public String getPatientName() { return patientName; }
    public String getInitials() { return initials; }
    public int getAvatar() { return avatar; }
    public Long getSpecialtyId() { return specialtyId; }
    public String getSpecialtyName() { return specialtyName; }
    public String getSpecialtyColor() { return specialtyColor; }
    public String getProfessional() { return professional; }
    public String getStatusLabel() { return statusLabel; }
    public String getCssClass() { return cssClass; }
    public boolean isPlanned() { return planned; }
}
