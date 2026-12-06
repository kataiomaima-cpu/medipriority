package com.medipriority.dto;

import com.medipriority.entity.Slot;
import com.medipriority.util.Labels;
import com.medipriority.util.SpecialtyStyle;
import java.time.LocalDateTime;

/** Une ligne du tableau des créneaux, prête à être affichée par la JSP. */
public class SlotRow {
    private final Long id;
    private final Long specialtyId;
    private final String specialtyName;
    private final String color;
    private final String timeText;      // 09:00
    private final String dayText;       // 24 nov. 2026
    private final String isoDate;       // 2026-11-24 (pour le calendrier)
    private final String professional;  // "Dr. Salma Benali" ou "Dr. X +1"
    private final String state;         // free / taken / past
    private final String stateLabel;    // Libre / Réservé / Passé
    private final boolean available;    // aucun rendez-vous attaché (la page affiche 0/1 ou 1/1)
    private final boolean free;         // libre ET à venir : on peut le réserver ou le supprimer

    public SlotRow(Slot s, String professional, LocalDateTime now) {
        this.id = s.getId();
        this.specialtyId = s.getSpecialty().getId();
        this.specialtyName = s.getSpecialty().getName();
        this.color = SpecialtyStyle.color(s.getSpecialty().getName());
        this.timeText = Labels.time(s.getSlotStart());
        this.dayText = Labels.day(s.getSlotStart());
        this.isoDate = s.getSlotStart().toLocalDate().toString();
        this.professional = professional == null || professional.isBlank() ? "—" : professional;
        boolean past = s.getSlotStart().isBefore(now);
        if (!s.isAvailable()) { this.state = "taken"; this.stateLabel = "Réservé"; }
        else if (past) { this.state = "past"; this.stateLabel = "Passé"; }
        else { this.state = "free"; this.stateLabel = "Libre"; }
        this.available = s.isAvailable();
        this.free = s.isAvailable() && !past;
    }

    public Long getId() { return id; }
    public Long getSpecialtyId() { return specialtyId; }
    public String getSpecialtyName() { return specialtyName; }
    public String getColor() { return color; }
    public String getTimeText() { return timeText; }
    public String getDayText() { return dayText; }
    public String getIsoDate() { return isoDate; }
    public String getProfessional() { return professional; }
    public String getState() { return state; }
    public String getStateLabel() { return stateLabel; }
    public boolean isAvailable() { return available; }
    public boolean isFree() { return free; }
}
