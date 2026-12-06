package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.medipriority.dao.SlotDAO;
import com.medipriority.dao.SpecialtyDAO;
import com.medipriority.dto.SpecialtyRow;
import com.medipriority.entity.Appointment;
import com.medipriority.entity.Slot;
import java.time.LocalDateTime;
import java.util.List;
import com.medipriority.entity.Specialty;
import com.medipriority.util.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SpecialtyServiceTest {

    @Mock AdminGuard guard;
    @Mock SpecialtyDAO dao;
    @Mock SlotDAO slotDao;
    @InjectMocks SpecialtyService service;

    @Test
    void addSpecialty() {
        service.save(1L, null, "  Urologie ", "Voies urinaires");

        ArgumentCaptor<Specialty> captor = ArgumentCaptor.forClass(Specialty.class);
        verify(dao).save(captor.capture());
        assertEquals("Urologie", captor.getValue().getName());
    }

    @Test
    void modifySpecialty() {
        Specialty existing = new Specialty();
        existing.setId(5L);
        existing.setName("Urologie");
        when(dao.find(5L)).thenReturn(existing);

        service.save(1L, 5L, "Urologie adulte", "Modifiée");

        assertEquals("Urologie adulte", existing.getName());
        verify(dao).save(existing);
    }

    @Test
    void refuseBlankName() {
        assertThrows(BusinessRuleException.class, () -> service.save(1L, null, "  ", "x"));
        verify(dao, never()).save(any());
    }

    @Test
    void refuseDuplicateName() {
        Specialty other = new Specialty();
        other.setId(7L);
        when(dao.findByName("Cardiologie")).thenReturn(other);

        assertThrows(BusinessRuleException.class, () -> service.save(1L, null, "Cardiologie", ""));
    }

    @Test
    void refuseDeleteWhenSlotsExist() {
        Specialty s = new Specialty();
        s.setId(5L);
        when(dao.find(5L)).thenReturn(s);
        when(dao.countSlots(5L)).thenReturn(3L);

        assertThrows(BusinessRuleException.class, () -> service.delete(1L, 5L));
        verify(dao, never()).delete(any());
    }

    @Test
    void nonAdminIsRefused() {
        doThrow(new BusinessRuleException("Accès réservé aux administrateurs.")).when(guard).requireAdmin(2L);

        assertThrows(BusinessRuleException.class, () -> service.save(2L, null, "Urologie", ""));
        verifyNoInteractions(dao);
    }

    @Test
    void rowsCountUpcomingSlotsAndFlagInactiveSpecialties() {
        Specialty cardio = new Specialty(); cardio.setId(1L); cardio.setName("Cardiologie");
        Specialty radio = new Specialty(); radio.setId(2L); radio.setName("Radiologie");
        when(dao.findAll()).thenReturn(List.of(cardio, radio));

        Slot free = slot(cardio, LocalDateTime.now().plusDays(1));
        Slot taken = slot(cardio, LocalDateTime.now().plusDays(2));
        taken.setAppointment(new Appointment());
        Slot past = slot(cardio, LocalDateTime.now().minusDays(1));      // les créneaux passés ne comptent pas
        when(slotDao.findAll()).thenReturn(List.of(free, taken, past));

        List<SpecialtyRow> rows = service.rows();

        assertEquals(2, rows.get(0).getSlotCount());
        assertEquals(1, rows.get(0).getFreeCount());
        assertTrue(rows.get(0).isActive());
        assertEquals("0001", rows.get(0).getIdText());
        assertFalse(rows.get(1).isActive());                              // 0 créneau = inactive
    }

    private Slot slot(Specialty specialty, LocalDateTime start) {
        Slot s = new Slot();
        s.setSpecialty(specialty);
        s.setSlotStart(start);
        s.setSlotEnd(start.plusMinutes(30));
        return s;
    }
}
