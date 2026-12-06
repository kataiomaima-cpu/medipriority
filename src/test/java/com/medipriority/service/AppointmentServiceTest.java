package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.medipriority.dao.*;
import com.medipriority.entity.*;
import com.medipriority.util.BusinessRuleException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock AdminGuard guard;
    @Mock QueueDAO queueDao;
    @Mock PriorityAssessmentDAO assessmentDao;
    @Mock SlotDAO slotDao;
    @Mock AppointmentDAO appointmentDao;
    @Mock AuditLogDAO auditDao;
    @InjectMocks AppointmentService service;

    private User admin;
    private Specialty cardiology;
    private AppointmentRequest request;
    private Slot slot;

    @BeforeEach
    void setUp() {
        admin = new User();
        admin.setId(1L);
        admin.setRole(Role.ADMIN);

        cardiology = new Specialty();
        cardiology.setId(5L);

        request = new AppointmentRequest();
        request.setId(10L);
        request.setSpecialty(cardiology);
        request.setStatus(RequestStatus.PRIORITIZED);

        slot = new Slot();
        slot.setId(20L);
        slot.setSpecialty(cardiology);
        slot.setSlotStart(LocalDateTime.now().plusDays(1));
        slot.setSlotEnd(LocalDateTime.now().plusDays(1).plusMinutes(30));
    }

    private void givenPrioritizedRequestAndFreeSlot() {
        when(guard.requireAdmin(1L)).thenReturn(admin);
        when(queueDao.findRequest(10L)).thenReturn(request);
        when(assessmentDao.findActiveByRequest(10L)).thenReturn(new PriorityAssessment());
        when(slotDao.findForUpdate(20L)).thenReturn(slot);
    }

    @Test
    void assignCreatesAppointmentTakesSlotAndSchedulesRequest() {
        givenPrioritizedRequestAndFreeSlot();

        service.assign(1L, 10L, 20L);

        assertFalse(slot.isAvailable());
        assertEquals(RequestStatus.SCHEDULED, request.getStatus());
        assertNotNull(slot.getAppointment());
        assertEquals(AppointmentStatus.PLANNED, slot.getAppointment().getStatus());
        assertEquals(slot.getSlotStart(), slot.getAppointment().getSlotStart());
        verify(appointmentDao).save(any(Appointment.class));
        verify(auditDao).save(any(AuditLog.class));
    }

    @Test
    void assignRefusesRequestWithoutValidatedPriority() {
        when(guard.requireAdmin(1L)).thenReturn(admin);
        when(queueDao.findRequest(10L)).thenReturn(request);
        when(assessmentDao.findActiveByRequest(10L)).thenReturn(null);   // aucun professionnel n'a validé

        assertThrows(BusinessRuleException.class, () -> service.assign(1L, 10L, 20L));
        verify(appointmentDao, never()).save(any());
    }

    @Test
    void assignRefusesRequestThatIsNotPrioritized() {
        request.setStatus(RequestStatus.UNDER_REVIEW);
        when(guard.requireAdmin(1L)).thenReturn(admin);
        when(queueDao.findRequest(10L)).thenReturn(request);

        assertThrows(BusinessRuleException.class, () -> service.assign(1L, 10L, 20L));
    }

    @Test
    void assignRefusesSlotAlreadyTaken() {
        givenPrioritizedRequestAndFreeSlot();
        slot.setAppointment(new Appointment());

        assertThrows(BusinessRuleException.class, () -> service.assign(1L, 10L, 20L));
        assertEquals(RequestStatus.PRIORITIZED, request.getStatus());
    }

    @Test
    void assignRefusesSlotOfAnotherSpecialty() {
        givenPrioritizedRequestAndFreeSlot();
        Specialty other = new Specialty();
        other.setId(99L);
        slot.setSpecialty(other);

        assertThrows(BusinessRuleException.class, () -> service.assign(1L, 10L, 20L));
    }

    @Test
    void nonAdminCannotAssign() {
        when(guard.requireAdmin(2L)).thenThrow(new BusinessRuleException("Accès réservé aux administrateurs."));

        assertThrows(BusinessRuleException.class, () -> service.assign(2L, 10L, 20L));
        verifyNoInteractions(queueDao, slotDao, appointmentDao);
    }

    @Test
    void cancelFreesTheSlotAndPutsTheRequestBackInTheQueue() {
        Appointment appointment = new Appointment();
        appointment.setId(30L);
        appointment.setRequest(request);
        appointment.setStatus(AppointmentStatus.PLANNED);
        request.setStatus(RequestStatus.SCHEDULED);
        slot.setAppointment(appointment);

        when(guard.requireAdmin(1L)).thenReturn(admin);
        when(appointmentDao.find(30L)).thenReturn(appointment);
        when(slotDao.findByAppointment(30L)).thenReturn(slot);

        service.changeStatus(1L, 30L, AppointmentStatus.CANCELLED);

        assertEquals(AppointmentStatus.CANCELLED, appointment.getStatus());
        assertTrue(slot.isAvailable());
        assertEquals(RequestStatus.PRIORITIZED, request.getStatus());
    }

    @Test
    void closedAppointmentCannotChangeAgain() {
        Appointment appointment = new Appointment();
        appointment.setStatus(AppointmentStatus.DONE);
        when(guard.requireAdmin(1L)).thenReturn(admin);
        when(appointmentDao.find(30L)).thenReturn(appointment);

        assertThrows(BusinessRuleException.class, () -> service.changeStatus(1L, 30L, AppointmentStatus.CANCELLED));
    }
}
