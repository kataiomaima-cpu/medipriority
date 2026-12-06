package com.medipriority.util;

import com.medipriority.entity.AppointmentStatus;
import com.medipriority.entity.PriorityLevel;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;

/** Textes français affichés dans les pages du Module C (les enums communes ne contiennent pas de libellés). */
public class Labels {

    private static final String[] MONTHS = {"janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc."};

    public static String priority(PriorityLevel level) {
        return switch (level) {
            case URGENT -> "Urgente";
            case HIGH -> "Élevée";
            case MEDIUM -> "Moyenne";
            case LOW -> "Faible";
        };
    }

    public static String status(AppointmentStatus status) {
        return switch (status) {
            case PLANNED -> "Planifié";
            case DONE -> "Terminé";
            case CANCELLED -> "Annulé";
        };
    }

    /** 24/11/2026 09:30 */
    public static String dateTime(LocalDateTime value) {
        return value == null ? "" : value.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    /** 24 nov. 2026 */
    public static String day(LocalDateTime value) {
        return value == null ? "" : value.getDayOfMonth() + " " + MONTHS[value.getMonthValue() - 1] + " " + value.getYear();
    }

    /** 09:30 */
    public static String time(LocalDateTime value) {
        return value == null ? "" : value.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    /** "Sara Benali" -> "SB" (pour les pastilles rondes). */
    public static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) return "?";
        String[] p = fullName.trim().split("\\s+");
        return (p[0].substring(0, 1) + (p.length > 1 ? p[1].substring(0, 1) : "")).toUpperCase();
    }

    /** "54 ans" (vide si la date de naissance est inconnue). */
    public static String age(LocalDate birthDate) {
        return birthDate == null ? "" : Period.between(birthDate, LocalDate.now()).getYears() + " ans";
    }

    /** Durée lisible : "12 min", "3 h 05", "2 j". */
    public static String duration(Duration d) {
        long min = Math.max(0, d.toMinutes());
        if (min < 60) return min + " min";
        long h = min / 60;
        if (h < 48) return h + " h " + (min % 60 < 10 ? "0" : "") + (min % 60);
        return (h / 24) + " j";
    }

    /** Libellé de l'historique (journal d'audit). */
    public static String action(String code) {
        if (code == null) return "";
        return switch (code) {
            case "APPOINTMENT_ASSIGNED" -> "Rendez-vous attribué";
            case "APPOINTMENT_DONE" -> "Consultation terminée";
            case "APPOINTMENT_CANCELLED" -> "Rendez-vous annulé";
            default -> code;
        };
    }
}
