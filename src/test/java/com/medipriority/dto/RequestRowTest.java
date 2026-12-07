package com.medipriority.dto;

import static org.junit.jupiter.api.Assertions.*;

import com.medipriority.entity.Appointment;
import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.AppointmentStatus;
import com.medipriority.entity.MedicalDocument;
import com.medipriority.entity.RequestStatus;
import com.medipriority.entity.Specialty;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** Test unitaire de l'affichage : libellés des statuts, timeline et rendez-vous. */
class RequestRowTest {

    private AppointmentRequest request(RequestStatus status) {
        Specialty pneumology = new Specialty();
        pneumology.setName("Pneumologie");
        AppointmentRequest request = new AppointmentRequest();
        request.setId(143L);
        request.setSpecialty(pneumology);
        request.setReason("Toux persistante");
        request.setCreatedAt(LocalDateTime.of(2026, 5, 12, 9, 30));
        request.setStatus(status);
        return request;
    }

    private String states(RequestRow row) {
        StringBuilder text = new StringBuilder();
        for (TimelineStep step : row.getSteps()) {
            text.append(text.length() == 0 ? "" : ",").append(step.getState());
        }
        return text.toString();
    }

    @Test
    void referenceCombinesTheYearAndTheId() {
        assertEquals("D-2026-0143", new RequestRow(request(RequestStatus.SUBMITTED)).getReference());
    }

    @Test
    void statusLabelsMatchTheRequestStatusEnum() {
        assertEquals("Demande envoyée", RequestRow.statusLabel(RequestStatus.SUBMITTED));
        assertEquals("En cours d'examen", RequestRow.statusLabel(RequestStatus.UNDER_REVIEW));
        assertEquals("Demande évaluée", RequestRow.statusLabel(RequestStatus.PRIORITIZED));
        assertEquals("Rendez-vous attribué", RequestRow.statusLabel(RequestStatus.SCHEDULED));
        assertEquals(4, RequestRow.statusOptions().size());   // aucun statut inventé
    }

    @Test
    void timelineOnlyShowsStepsConfirmedByTheRealStatus() {
        assertEquals("done,todo,todo,todo", states(new RequestRow(request(RequestStatus.SUBMITTED))));
        assertEquals("done,current,todo,todo", states(new RequestRow(request(RequestStatus.UNDER_REVIEW))));
        assertEquals("done,done,done,todo", states(new RequestRow(request(RequestStatus.PRIORITIZED))));
        assertEquals("done,done,done,done", states(new RequestRow(request(RequestStatus.SCHEDULED))));
    }

    @Test
    void requestWithoutAppointmentHasNoAppointmentInformation() {
        assertFalse(new RequestRow(request(RequestStatus.PRIORITIZED)).isHasAppointment());
    }

    @Test
    void appointmentInformationComesFromTheRealAppointment() {
        AppointmentRequest request = request(RequestStatus.SCHEDULED);
        Appointment appointment = new Appointment();
        appointment.setRequest(request);
        appointment.setSlotStart(LocalDateTime.of(2026, 12, 20, 9, 30));
        appointment.setSlotEnd(LocalDateTime.of(2026, 12, 20, 10, 0));
        appointment.setStatus(AppointmentStatus.PLANNED);

        RequestRow row = new RequestRow(request, appointment);

        assertTrue(row.isHasAppointment());
        assertEquals("09:30", row.getAppointmentStart());
        assertEquals("10:00", row.getAppointmentEnd());
        assertEquals("planned", row.getAppointmentStatusCss());
        assertFalse(row.getAppointmentStatusLabel().isEmpty());
    }

    @Test
    void longReasonIsShortenedInTheList() {
        AppointmentRequest request = request(RequestStatus.SUBMITTED);
        request.setReason("x".repeat(300));

        RequestRow row = new RequestRow(request);

        assertEquals(300, row.getReason().length());
        assertTrue(row.getReasonShort().length() < 100);
    }

    @Test
    void documentRowNeverContainsThePhysicalPath() {
        MedicalDocument document = new MedicalDocument();
        document.setId(3L);
        document.setFileName("ordonnance.pdf");
        document.setContentType("application/pdf");
        document.setStoredPath("a1b2c3.pdf");
        document.setSizeBytes(1258291L);
        document.setUploadedAt(LocalDateTime.of(2026, 5, 12, 9, 30));

        DocumentRow row = new DocumentRow(document);

        assertEquals("PDF", row.getTypeLabel());
        assertEquals("1,2 Mo", row.getSizeText());
        assertFalse(java.util.Arrays.stream(DocumentRow.class.getDeclaredFields()).anyMatch(f -> f.getName().equals("storedPath")));
    }
}
