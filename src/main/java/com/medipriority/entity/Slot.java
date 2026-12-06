package com.medipriority.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ENTITÉ DU MODULE C : un créneau de rendez-vous proposé pour une spécialité.
 * Le modèle commun n'a pas de table de créneaux : C ajoute celle-ci SANS modifier les entités communes.
 * Un créneau est libre tant que "appointment" est vide ; quand l'admin l'attribue, il pointe vers le rendez-vous.
 */
@Entity
@Table(name = "slots", uniqueConstraints = @UniqueConstraint(columnNames = {"specialty_id", "slot_start"}))
public class Slot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "specialty_id")
    private Specialty specialty;

    @Column(name = "slot_start", nullable = false)
    private LocalDateTime slotStart;

    @Column(name = "slot_end", nullable = false)
    private LocalDateTime slotEnd;

    /** null = créneau libre. */
    @OneToOne
    @JoinColumn(name = "appointment_id")
    private Appointment appointment;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Specialty getSpecialty() { return specialty; }
    public void setSpecialty(Specialty specialty) { this.specialty = specialty; }
    public LocalDateTime getSlotStart() { return slotStart; }
    public void setSlotStart(LocalDateTime slotStart) { this.slotStart = slotStart; }
    public LocalDateTime getSlotEnd() { return slotEnd; }
    public void setSlotEnd(LocalDateTime slotEnd) { this.slotEnd = slotEnd; }
    public Appointment getAppointment() { return appointment; }
    public void setAppointment(Appointment appointment) { this.appointment = appointment; }

    public boolean isAvailable() { return appointment == null; }

    /** Texte pour les pages JSP : "21/11/2026 à 09:00". */
    public String getLabel() {
        return slotStart.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " à "
             + slotStart.format(DateTimeFormatter.ofPattern("HH:mm"));
    }
}
