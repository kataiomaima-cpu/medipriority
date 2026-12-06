package com.medipriority.service;

import com.medipriority.dao.AppointmentDAO;
import com.medipriority.dao.QueueDAO;
import com.medipriority.dao.SlotDAO;
import com.medipriority.dao.SpecialtyDAO;
import com.medipriority.dto.DashboardStats;
import com.medipriority.entity.AppointmentStatus;
import com.medipriority.entity.PriorityAssessment;
import com.medipriority.entity.Slot;
import com.medipriority.entity.Specialty;
import com.medipriority.util.BusinessRuleException;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Module C : gestion des créneaux et statistiques simples. */
@Stateless
public class AdminService {

    /** Durée d'un créneau en minutes. */
    public static final int SLOT_MINUTES = 30;

    @EJB private AdminGuard guard;
    @EJB private SlotDAO slotDao;
    @EJB private SpecialtyDAO specialtyDao;
    @EJB private AppointmentDAO appointmentDao;
    @EJB private QueueDAO queueDao;
    @EJB private QueueService queueService;

    // ---------- Créneaux ----------
    public List<Slot> listSlots() { return slotDao.findAll(); }

    public List<Slot> listAvailableSlots() { return slotDao.findAvailable(); }

    /** La date et l'heure arrivent du formulaire sous forme de texte (2026-11-25 et 09:30). */
    public void addSlot(Long adminUserId, Long specialtyId, String date, String time) {
        guard.requireAdmin(adminUserId);

        Specialty specialty = specialtyId == null ? null : specialtyDao.find(specialtyId);
        if (specialty == null) throw new BusinessRuleException("Choisissez une spécialité.");

        LocalDateTime start;
        try {
            start = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(time));
        } catch (DateTimeParseException | NullPointerException e) {
            throw new BusinessRuleException("Date ou heure invalide.");
        }
        if (start.isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Le créneau doit être dans le futur.");
        }
        if (slotDao.exists(specialtyId, start)) {
            throw new BusinessRuleException("Ce créneau existe déjà pour cette spécialité.");
        }

        Slot slot = new Slot();
        slot.setSpecialty(specialty);
        slot.setSlotStart(start);
        slot.setSlotEnd(start.plusMinutes(SLOT_MINUTES));
        slotDao.save(slot);
    }

    public void deleteSlot(Long adminUserId, Long slotId) {
        guard.requireAdmin(adminUserId);
        Slot slot = slotId == null ? null : slotDao.find(slotId);
        if (slot == null) throw new BusinessRuleException("Créneau introuvable.");
        if (!slot.isAvailable()) {
            throw new BusinessRuleException("Ce créneau est attribué à un patient : annulez d'abord le rendez-vous.");
        }
        slotDao.delete(slot);
    }

    /** Supprime les créneaux cochés. Retourne {supprimés, ignorés} (un créneau attribué n'est jamais supprimé). */
    public int[] deleteSlots(Long adminUserId, List<Long> slotIds) {
        guard.requireAdmin(adminUserId);
        if (slotIds == null || slotIds.isEmpty()) throw new BusinessRuleException("Cochez au moins un créneau.");
        int deleted = 0, skipped = 0;
        for (Long id : slotIds) {
            Slot slot = id == null ? null : slotDao.find(id);
            if (slot == null || !slot.isAvailable()) { skipped++; continue; }
            slotDao.delete(slot);
            deleted++;
        }
        return new int[]{deleted, skipped};
    }

    /**
     * « Génération rapide » : crée des créneaux de 30 min, du lundi au vendredi, entre deux heures,
     * pendant N jours à partir d'une date. specialtyId == null : pour toutes les spécialités.
     * Les créneaux déjà existants ou passés sont ignorés. Retourne le nombre de créneaux créés.
     */
    public int generateSlots(Long adminUserId, Long specialtyId, String date, int days, String from, String to) {
        guard.requireAdmin(adminUserId);

        LocalDate firstDay;
        LocalTime start, end;
        try {
            firstDay = LocalDate.parse(date);
            start = LocalTime.parse(from);
            end = LocalTime.parse(to);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new BusinessRuleException("Date ou heure invalide.");
        }
        if (days < 1 || days > 31) throw new BusinessRuleException("Le nombre de jours doit être compris entre 1 et 31.");
        if (!end.isAfter(start)) throw new BusinessRuleException("L'heure de fin doit être après l'heure de début.");

        List<Specialty> targets = new ArrayList<>();
        if (specialtyId == null) {
            targets.addAll(specialtyDao.findAll());
        } else {
            Specialty s = specialtyDao.find(specialtyId);
            if (s != null) targets.add(s);
        }
        if (targets.isEmpty()) throw new BusinessRuleException("Aucune spécialité à planifier.");

        LocalDateTime now = LocalDateTime.now();
        int created = 0;
        for (LocalDateTime t : generateStarts(firstDay, days, start, end)) {
            if (t.isBefore(now)) continue;
            for (Specialty sp : targets) {
                if (slotDao.exists(sp.getId(), t)) continue;
                Slot slot = new Slot();
                slot.setSpecialty(sp);
                slot.setSlotStart(t);
                slot.setSlotEnd(t.plusMinutes(SLOT_MINUTES));
                slotDao.save(slot);
                created++;
            }
        }
        if (created == 0) throw new BusinessRuleException("Aucun nouveau créneau : ils existent déjà ou sont dans le passé.");
        return created;
    }

    /** Débuts de créneaux (pas de 30 min) du lundi au vendredi, entre start et end, sur N jours. */
    public static List<LocalDateTime> generateStarts(LocalDate firstDay, int days, LocalTime start, LocalTime end) {
        List<LocalDateTime> starts = new ArrayList<>();
        int from = start.toSecondOfDay() / 60, to = end.toSecondOfDay() / 60;
        for (int d = 0; d < days; d++) {
            LocalDate day = firstDay.plusDays(d);
            if (day.getDayOfWeek().getValue() >= 6) continue;                 // samedi, dimanche
            for (int m = from; m + SLOT_MINUTES <= to; m += SLOT_MINUTES) {
                starts.add(day.atTime(m / 60, m % 60));
            }
        }
        return starts;
    }

    /** Nombre de créneaux qui se chevauchent pour une même spécialité (« conflits détectés »). */
    public static int countConflicts(List<Slot> slots) {
        Map<Long, List<Slot>> bySpecialty = new HashMap<>();
        for (Slot s : slots) bySpecialty.computeIfAbsent(s.getSpecialty().getId(), k -> new ArrayList<>()).add(s);
        int conflicts = 0;
        for (List<Slot> list : bySpecialty.values()) {
            list.sort(Comparator.comparing(Slot::getSlotStart));
            for (int i = 1; i < list.size(); i++) {
                if (list.get(i).getSlotStart().isBefore(list.get(i - 1).getSlotEnd())) conflicts++;
            }
        }
        return conflicts;
    }

    // ---------- Statistiques simples ----------
    public DashboardStats stats() {
        DashboardStats s = new DashboardStats();
        s.setSpecialties(specialtyDao.count());
        s.setAvailableSlots(slotDao.countAvailable());
        s.setPlanned(appointmentDao.countByStatus(AppointmentStatus.PLANNED));
        s.setTotalRequests(queueDao.countRequests());

        List<PriorityAssessment> queue = queueService.getQueue();
        s.setWaiting(queue.size());
        for (PriorityAssessment a : queue) {
            switch (a.getLevel()) {
                case URGENT -> s.setUrgent(s.getUrgent() + 1);
                case HIGH -> s.setHigh(s.getHigh() + 1);
                case MEDIUM -> s.setMedium(s.getMedium() + 1);
                case LOW -> s.setLow(s.getLow() + 1);
            }
        }
        return s;
    }
}
