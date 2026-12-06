package com.medipriority.util;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class LabelsTest {

    @Test
    void initialsUseFirstLettersOfTheFirstTwoWords() {
        assertEquals("SB", Labels.initials("Sara Benali"));
        assertEquals("Y", Labels.initials("youssef"));
        assertEquals("?", Labels.initials("  "));
        assertEquals("?", Labels.initials(null));
    }

    @Test
    void dayAndTimeAreFormattedInFrench() {
        LocalDateTime t = LocalDateTime.of(2026, 11, 24, 9, 5);
        assertEquals("24 nov. 2026", Labels.day(t));
        assertEquals("09:05", Labels.time(t));
        assertEquals("1 déc. 2026", Labels.day(LocalDateTime.of(2026, 12, 1, 0, 0)));
        assertEquals("", Labels.day(null));
    }

    @Test
    void durationIsReadable() {
        assertEquals("12 min", Labels.duration(Duration.ofMinutes(12)));
        assertEquals("3 h 05", Labels.duration(Duration.ofMinutes(185)));
        assertEquals("2 j", Labels.duration(Duration.ofHours(50)));
        assertEquals("0 min", Labels.duration(Duration.ofMinutes(-5)));
    }

    @Test
    void ageIsEmptyWithoutBirthDate() {
        assertEquals("", Labels.age(null));
        assertEquals("30 ans", Labels.age(LocalDate.now().minusYears(30).minusDays(3)));
    }

    @Test
    void auditActionsHaveFrenchLabels() {
        assertEquals("Rendez-vous attribué", Labels.action("APPOINTMENT_ASSIGNED"));
        assertEquals("AUTRE", Labels.action("AUTRE"));
    }

    @Test
    void specialtyStyleIsStableAndAccentInsensitive() {
        assertEquals("heart", SpecialtyStyle.icon("Cardiologie"));
        assertEquals("shield", SpecialtyStyle.icon("Pédiatrie"));
        assertEquals("plus-square", SpecialtyStyle.icon("Inconnue"));
        assertEquals(SpecialtyStyle.color("Urologie"), SpecialtyStyle.color("Urologie"));
        assertTrue(SpecialtyStyle.color("Urologie").startsWith("#"));
    }
}
