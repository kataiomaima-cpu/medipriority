package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.medipriority.dao.*;
import com.medipriority.entity.*;
import com.medipriority.util.BusinessRuleException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock AdminGuard guard;
    @Mock SlotDAO slotDao;
    @Mock SpecialtyDAO specialtyDao;
    @Mock AppointmentDAO appointmentDao;
    @Mock QueueDAO queueDao;
    @Mock QueueService queueService;
    @InjectMocks AdminService service;

    private Specialty cardiology;
    private final String tomorrow = LocalDate.now().plusDays(1).toString();

    @BeforeEach
    void setUp() {
        cardiology = new Specialty();
        cardiology.setId(5L);
    }

    @Test
    void addSlotCreatesA30MinuteSlot() {
        when(specialtyDao.find(5L)).thenReturn(cardiology);

        service.addSlot(1L, 5L, tomorrow, "09:30");

        ArgumentCaptor<Slot> captor = forClass(Slot.class);
        verify(slotDao).save(captor.capture());
        Slot saved = captor.getValue();
        assertSame(cardiology, saved.getSpecialty());
        assertEquals(30, java.time.Duration.between(saved.getSlotStart(), saved.getSlotEnd()).toMinutes());
        assertTrue(saved.isAvailable());
    }

    @Test
    void addSlotRefusesPastDate() {
        when(specialtyDao.find(5L)).thenReturn(cardiology);
        assertThrows(BusinessRuleException.class, () -> service.addSlot(1L, 5L, "2020-01-01", "09:00"));
        verify(slotDao, never()).save(any());
    }

    @Test
    void addSlotRefusesInvalidDateAndMissingSpecialty() {
        when(specialtyDao.find(5L)).thenReturn(cardiology);
        assertThrows(BusinessRuleException.class, () -> service.addSlot(1L, 5L, "abc", "09:00"));
        assertThrows(BusinessRuleException.class, () -> service.addSlot(1L, null, tomorrow, "09:00"));
    }

    @Test
    void addSlotRefusesDuplicate() {
        when(specialtyDao.find(5L)).thenReturn(cardiology);
        when(slotDao.exists(eq(5L), any(LocalDateTime.class))).thenReturn(true);
        assertThrows(BusinessRuleException.class, () -> service.addSlot(1L, 5L, tomorrow, "09:30"));
    }

    @Test
    void takenSlotCannotBeDeleted() {
        Slot taken = new Slot();
        taken.setAppointment(new Appointment());
        when(slotDao.find(20L)).thenReturn(taken);

        assertThrows(BusinessRuleException.class, () -> service.deleteSlot(1L, 20L));
        verify(slotDao, never()).delete(any());
    }

    @Test
    void freeSlotCanBeDeleted() {
        Slot free = new Slot();
        when(slotDao.find(20L)).thenReturn(free);

        service.deleteSlot(1L, 20L);

        verify(slotDao).delete(free);
    }

    // ---------- Génération rapide, suppression groupée, conflits ----------
    @Test
    void generateStartsSkipsWeekendsAndStepsBy30Minutes() {
        LocalDate monday = LocalDate.of(2030, 1, 7);                       // un lundi
        List<LocalDateTime> starts = AdminService.generateStarts(monday, 7, LocalTime.of(9, 0), LocalTime.of(10, 0));

        assertEquals(10, starts.size());                                   // 5 jours ouvrés x 2 créneaux
        assertEquals(LocalDateTime.of(2030, 1, 7, 9, 0), starts.get(0));
        assertEquals(LocalDateTime.of(2030, 1, 7, 9, 30), starts.get(1));
        assertTrue(starts.stream().noneMatch(t -> t.getDayOfWeek().getValue() >= 6));
    }

    @Test
    void generateSlotsCreatesOnlyNewFutureSlots() {
        when(specialtyDao.find(5L)).thenReturn(cardiology);
        LocalDate monday = LocalDate.now().plusDays(14).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

        int created = service.generateSlots(1L, 5L, monday.toString(), 1, "09:00", "10:00");

        assertEquals(2, created);
        verify(slotDao, times(2)).save(any(Slot.class));
    }

    @Test
    void generateSlotsRefusesBadInput() {
        String d = LocalDate.now().plusDays(3).toString();
        assertThrows(BusinessRuleException.class, () -> service.generateSlots(1L, 5L, d, 0, "09:00", "10:00"));    // 0 jour
        assertThrows(BusinessRuleException.class, () -> service.generateSlots(1L, 5L, d, 3, "10:00", "09:00"));    // fin avant début
        assertThrows(BusinessRuleException.class, () -> service.generateSlots(1L, 5L, "abc", 3, "09:00", "10:00")); // date invalide
        verify(slotDao, never()).save(any());
    }

    @Test
    void deleteSlotsRemovesOnlyFreeOnes() {
        Slot free = new Slot();
        Slot taken = new Slot();
        taken.setAppointment(new Appointment());
        when(slotDao.find(1L)).thenReturn(free);
        when(slotDao.find(2L)).thenReturn(taken);

        int[] result = service.deleteSlots(1L, List.of(1L, 2L));

        assertEquals(1, result[0]);   // supprimé
        assertEquals(1, result[1]);   // ignoré (attribué)
        verify(slotDao).delete(free);
        verify(slotDao, never()).delete(taken);
        assertThrows(BusinessRuleException.class, () -> service.deleteSlots(1L, List.of()));
    }

    @Test
    void countConflictsDetectsOverlapsInTheSameSpecialtyOnly() {
        Specialty other = new Specialty();
        other.setId(9L);
        LocalDateTime nine = LocalDateTime.of(2030, 1, 7, 9, 0);

        Slot a = slot(cardiology, nine);
        Slot b = slot(cardiology, nine.plusMinutes(15));       // chevauche a (a finit à 9h30)
        Slot c = slot(cardiology, nine.plusMinutes(30));       // chevauche b (b finit à 9h45)
        Slot d = slot(other, nine.plusMinutes(15));            // autre spécialité : aucun conflit

        assertEquals(2, AdminService.countConflicts(List.of(a, b, c, d)));
        assertEquals(0, AdminService.countConflicts(List.of(a, d)));
    }

    private Slot slot(Specialty specialty, LocalDateTime start) {
        Slot s = new Slot();
        s.setSpecialty(specialty);
        s.setSlotStart(start);
        s.setSlotEnd(start.plusMinutes(AdminService.SLOT_MINUTES));
        return s;
    }
}
