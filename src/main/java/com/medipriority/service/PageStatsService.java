package com.medipriority.service;

import com.medipriority.dao.AppointmentDAO;
import com.medipriority.dao.SlotDAO;
import com.medipriority.dto.SpecialtyRow;
import com.medipriority.entity.*;
import com.medipriority.util.Labels;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Module C : les chiffres des cartes (KPI) et des panneaux de droite des pages.
 * Chaque méthode retourne une Map que la JSP lit avec ${kpi.nom}.
 */
@Stateless
public class PageStatsService {

    @EJB private SlotDAO slotDao;
    @EJB private AppointmentDAO appointmentDao;

    /** Pourcentage arrondi (0 si le total est 0). */
    public static long percent(long part, long total) {
        return total == 0 ? 0 : Math.round(part * 100.0 / total);
    }

    // ---------------- Page « Spécialités et services » ----------------
    public Map<String, Object> specialtyKpis(List<SpecialtyRow> rows, List<PriorityAssessment> queue) {
        LocalDateTime now = LocalDateTime.now();
        long active = rows.stream().filter(SpecialtyRow::isActive).count();
        long upcoming = rows.stream().mapToLong(SpecialtyRow::getSlotCount).sum();

        long open7 = 0;
        for (Slot s : slotDao.findAvailable()) if (s.getSlotStart().isBefore(now.plusDays(7))) open7++;

        LocalDateTime monthStart = now.toLocalDate().withDayOfMonth(1).atStartOfDay();
        long thisMonth = 0, lastMonth = 0;
        for (Appointment a : appointmentDao.findAll()) {
            if (a.getStatus() == AppointmentStatus.CANCELLED || a.getSlotStart() == null) continue;
            if (!a.getSlotStart().isBefore(monthStart) && a.getSlotStart().isBefore(monthStart.plusMonths(1))) thisMonth++;
            else if (!a.getSlotStart().isBefore(monthStart.minusMonths(1)) && a.getSlotStart().isBefore(monthStart)) lastMonth++;
        }

        Map<String, Object> k = new LinkedHashMap<>();
        k.put("active", active);
        k.put("total", rows.size());
        k.put("open7", open7);
        k.put("upcoming", upcoming);
        k.put("waiting", queue.size());
        k.put("urgent", queue.stream().filter(a -> a.getLevel() == PriorityLevel.URGENT).count());
        k.put("monthCount", thisMonth);
        k.put("monthTrend", DashboardService.trendPercent(thisMonth, lastMonth));   // null = pas de mois précédent
        return k;
    }

    // ---------------- Page « Créneaux disponibles » ----------------
    public Map<String, Object> slotKpis() {
        LocalDateTime now = LocalDateTime.now();
        List<Slot> upcoming = new ArrayList<>();
        long open7 = 0, booked7 = 0;
        for (Slot s : slotDao.findAll()) {
            if (s.getSlotStart().isBefore(now)) continue;
            upcoming.add(s);
            if (s.getSlotStart().isBefore(now.plusDays(7))) {
                if (s.isAvailable()) open7++; else booked7++;
            }
        }
        Map<String, Object> k = new LinkedHashMap<>();
        k.put("open7", open7);
        k.put("booked7", booked7);
        k.put("occupancy", percent(booked7, open7 + booked7));
        k.put("target", 80);
        k.put("upcoming", upcoming.size());
        k.put("conflicts", AdminService.countConflicts(upcoming));
        return k;
    }

    // ---------------- Page « File d'attente » : panneaux de droite ----------------
    public Map<String, Object> queueSide(List<PriorityAssessment> queue) {
        LocalDateTime now = LocalDateTime.now();
        Map<String, Object> side = new LinkedHashMap<>();

        long[] levels = new long[4];                       // urgent, high, medium, low
        for (PriorityAssessment a : queue) levels[indexOf(a.getLevel())]++;
        side.put("urgent", levels[0]);
        side.put("high", levels[1]);
        side.put("medium", levels[2]);
        side.put("low", levels[3]);
        side.put("waiting", queue.size());

        // Créneaux libres par spécialité
        Map<Long, long[]> free = new LinkedHashMap<>();
        Map<Long, String> names = new HashMap<>();
        for (Slot s : slotDao.findAvailable()) {
            free.computeIfAbsent(s.getSpecialty().getId(), id -> new long[1])[0]++;
            names.put(s.getSpecialty().getId(), s.getSpecialty().getName());
        }
        List<Object> freeList = new ArrayList<>();
        free.entrySet().stream().sorted((x, y) -> Long.compare(y.getValue()[0], x.getValue()[0])).forEach(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getKey());
            m.put("name", names.get(e.getKey()));
            m.put("count", e.getValue()[0]);
            freeList.add(m);
        });
        side.put("free", freeList);

        // Indicateurs de la file
        long totalMin = 0, oldestMin = 0;
        for (PriorityAssessment a : queue) {
            long min = Math.max(0, Duration.between(a.getRequest().getCreatedAt(), now).toMinutes());
            totalMin += min;
            oldestMin = Math.max(oldestMin, min);
        }
        side.put("avgWait", queue.isEmpty() ? "—" : Labels.duration(Duration.ofMinutes(totalMin / queue.size())));
        side.put("oldestWait", queue.isEmpty() ? "—" : Labels.duration(Duration.ofMinutes(oldestMin)));
        side.put("freeTotal", free.values().stream().mapToLong(v -> v[0]).sum());
        return side;
    }

    private static int indexOf(PriorityLevel level) {
        return switch (level) { case URGENT -> 0; case HIGH -> 1; case MEDIUM -> 2; case LOW -> 3; };
    }

    // ---------------- Page « Rendez-vous » ----------------
    public Map<String, Object> appointmentStats() {
        LocalDateTime now = LocalDateTime.now();
        List<Appointment> all = appointmentDao.findAll();
        long done = 0, planned = 0, cancelled = 0;
        Map<String, long[]> load = new LinkedHashMap<>();          // spécialité -> {nombre}
        List<Appointment> next = new ArrayList<>();
        for (Appointment a : all) {
            switch (a.getStatus()) {
                case DONE -> done++;
                case PLANNED -> planned++;
                case CANCELLED -> cancelled++;
            }
            if (a.getStatus() != AppointmentStatus.CANCELLED) {
                String name = a.getRequest().getSpecialty() == null ? "Non précisée" : a.getRequest().getSpecialty().getName();
                load.computeIfAbsent(name, k -> new long[1])[0]++;
            }
            if (a.getStatus() == AppointmentStatus.PLANNED && a.getSlotStart() != null && !a.getSlotStart().isBefore(now)) next.add(a);
        }
        next.sort(Comparator.comparing(Appointment::getSlotStart));

        Map<String, Object> k = new LinkedHashMap<>();
        long total = all.size();
        k.put("total", total);
        k.put("done", done);
        k.put("planned", planned);
        k.put("cancelled", cancelled);
        k.put("donePct", percent(done, total));
        k.put("cancelPct", percent(cancelled, total));

        List<Object> loadList = new ArrayList<>();
        long max = load.values().stream().mapToLong(v -> v[0]).max().orElse(1);
        load.entrySet().stream().sorted((x, y) -> Long.compare(y.getValue()[0], x.getValue()[0])).forEach(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", e.getKey());
            m.put("count", e.getValue()[0]);
            m.put("pct", percent(e.getValue()[0], max));
            loadList.add(m);
        });
        k.put("load", loadList);

        List<Object> nextList = new ArrayList<>();
        for (Appointment a : next.subList(0, Math.min(4, next.size()))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("time", Labels.time(a.getSlotStart()));
            m.put("patient", a.getRequest().getPatient().getUser().getFullName());
            String spec = a.getRequest().getSpecialty() == null ? "Non précisée" : a.getRequest().getSpecialty().getName();
            m.put("sub", spec + " · " + Labels.day(a.getSlotStart()));
            nextList.add(m);
        }
        k.put("next", nextList);
        return k;
    }
}
