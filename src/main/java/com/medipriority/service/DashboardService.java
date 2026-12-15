package com.medipriority.service;

import com.medipriority.dao.AppointmentDAO;
import com.medipriority.dao.QueueDAO;
import com.medipriority.dao.SlotDAO;
import com.medipriority.dao.SpecialtyDAO;
import com.medipriority.entity.Appointment;
import com.medipriority.entity.PriorityAssessment;
import com.medipriority.entity.PriorityLevel;
import com.medipriority.entity.Slot;
import com.medipriority.entity.Specialty;
import com.medipriority.util.Labels;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Module C : calcule TOUTES les données du tableau de bord à partir de la base MySQL.
 * Le résultat est une Map (clé -> valeur) que l'on transforme en JSON (classe Json) :
 *   - au chargement de la page (JSON intégré dans le HTML),
 */
@Stateless
public class DashboardService {

    @EJB private QueueService queueService;
    @EJB private QueueDAO queueDao;
    @EJB private SlotDAO slotDao;
    @EJB private AppointmentDAO appointmentDao;
    @EJB private SpecialtyDAO specialtyDao;
//construit une grande Chaque bloc :Map qui devient du JSON
    public Map<String, Object> build(String adminName) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        DateTimeFormatter dayLabel = DateTimeFormatter.ofPattern("dd/MM");
        //file d attente triée par priorité
        List<PriorityAssessment> queue = queueService.getQueue();

        // ---------- File d'attente par priorité ----------
        Map<String, Object> priority = new LinkedHashMap<>();
        for (PriorityLevel level : List.of(PriorityLevel.URGENT, PriorityLevel.HIGH, PriorityLevel.MEDIUM, PriorityLevel.LOW)) {
            //nombre de demandes par niveau de priorité
            long n = queue.stream().filter(a -> a.getLevel() == level).count();
            priority.put(level.name().toLowerCase(), n);
        }
        long urgent = (Long) priority.get("urgent");

        // ---------- Créneaux : libres / pris, par spécialité ----------
        Map<String, long[]> bySpecialty = new LinkedHashMap<>();   // nom -> {libres, pris, en attente}
        //Initialise une entrée même pour les spécialités 
        for (Specialty s : specialtyDao.findAll()) bySpecialty.put(s.getName(), new long[3]);
        long freeSlots = 0, takenSlots = 0;
        for (Slot slot : slotDao.findAll()) {
             // on ignore le passé
            if (slot.getSlotStart().toLocalDate().isBefore(today)) continue;  
            // Récupère (ou crée) le compteur de la spécialité du créneau. 
            long[] counters = bySpecialty.computeIfAbsent(slot.getSpecialty().getName(), k -> new long[3]);
            if (slot.isAvailable() && slot.getSlotStart().isAfter(now)) { counters[0]++; freeSlots++; }
            else if (!slot.isAvailable()) { counters[1]++; takenSlots++; }
        }
        for (PriorityAssessment a : queue) {
            if (a.getRequest().getSpecialty() != null) {
                bySpecialty.computeIfAbsent(a.getRequest().getSpecialty().getName(), k -> new long[3])[2]++;
            }
        }
        //Transforme la Map interne en liste de lignes JSON {name, free, taken, waiting}
        List<Object> specialties = new ArrayList<>();
        for (Map.Entry<String, long[]> e : bySpecialty.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", e.getKey());
            row.put("free", e.getValue()[0]);
            row.put("taken", e.getValue()[1]);
            row.put("waiting", e.getValue()[2]);
            specialties.add(row);
        }

        // ---------- Demandes des 7 derniers jours ----------
        List<LocalDateTime> created = queueDao.requestDatesSince(today.minusDays(6).atStartOfDay());
        List<Object> reqLabels = new ArrayList<>(), reqValues = new ArrayList<>();
        long requestsToday = 0, requestsYesterday = 0;
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            // compte combien de demandes
            long n = created.stream().filter(d -> d.toLocalDate().equals(day)).count();
            reqLabels.add(day.format(dayLabel));
            reqValues.add(n);
            //Mémorise aujourd’hui (i==0) et hier (i==1) 
            if (i == 0) requestsToday = n;
            if (i == 1) requestsYesterday = n;
        }

        // ---------- Rendez-vous des 7 prochains jours ----------
        List<LocalDateTime> planned = appointmentDao.plannedStartsBetween(today.atStartOfDay(), today.plusDays(7).atStartOfDay());
        List<Object> appLabels = new ArrayList<>(), appValues = new ArrayList<>();
        long plannedToday = 0;
        for (int i = 0; i < 7; i++) {
            LocalDate day = today.plusDays(i);
            long n = planned.stream().filter(d -> d.toLocalDate().equals(day)).count();
            appLabels.add(day.format(dayLabel));
            appValues.add(n);
            if (i == 0) plannedToday = n;
        }

        // ---------- Prochains rendez-vous ----------
        List<Object> upcoming = new ArrayList<>();
        for (Appointment a : appointmentDao.findUpcoming(5)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", Labels.dateTime(a.getSlotStart()));
            row.put("patient", a.getRequest().getPatient().getUser().getFullName());
            row.put("specialty", a.getRequest().getSpecialty() == null ? "Non précisée" : a.getRequest().getSpecialty().getName());
            upcoming.add(row);
        }

        // ---------- Demandes à traiter + créneau suggéré (le plus proche, de la bonne spécialité) ----------
        Map<Long, Slot> earliest = new HashMap<>();
        for (Slot s : slotDao.findAvailable()) earliest.putIfAbsent(s.getSpecialty().getId(), s);   // liste déjà triée par date
        List<Object> queueRows = new ArrayList<>();
        long oldestHours = 0;
        for (PriorityAssessment a : queue) {
            LocalDateTime createdAt = a.getRequest().getCreatedAt();
            //le plus proche
            oldestHours = Math.max(oldestHours, Duration.between(createdAt, now).toHours());
            if (queueRows.size() >= 8) continue;
            Slot suggested = a.getRequest().getSpecialty() == null ? null : earliest.get(a.getRequest().getSpecialty().getId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("requestId", a.getRequest().getId());
            row.put("patient", a.getRequest().getPatient().getUser().getFullName());
            row.put("specialty", a.getRequest().getSpecialty() == null ? "Non précisée" : a.getRequest().getSpecialty().getName());
            row.put("label", Labels.priority(a.getLevel()));
            row.put("css", a.getLevel().name().toLowerCase());
            row.put("justification", a.getJustification());
            row.put("createdMillis", createdAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
            row.put("slotId", suggested == null ? null : suggested.getId());
            row.put("slotLabel", suggested == null ? "" : suggested.getLabel());
            queueRows.add(row);
        }

        // ---------- Alertes intelligentes ----------
        List<Object> insights = new ArrayList<>();
        if (urgent > 0) {
            insights.add(insight("danger", urgent + (urgent == 1 ? " demande urgente attend" : " demandes urgentes attendent") + " un créneau.", "/admin/queue", "Traiter"));
        }
        // Une seule alerte pour toutes les spécialités qui manquent de créneaux (au lieu d'une alerte par spécialité)
        List<String> lacking = new ArrayList<>();
        for (Map.Entry<String, long[]> e : bySpecialty.entrySet()) {
            long free = e.getValue()[0], waiting = e.getValue()[2];
            if (waiting > free) lacking.add(e.getKey() + " (" + waiting + ")");
        }
        if (!lacking.isEmpty()) {
            insights.add(insight("warn", "Manque de créneaux libres : " + String.join(", ", lacking) + ".", "/admin/slots", "Ajouter des créneaux"));
        }
        if (oldestHours >= 72) {
            insights.add(insight("warn", "Une demande attend depuis plus de " + (oldestHours / 24) + " jours.", "/admin/queue", "Voir la file"));
        }
        if (insights.isEmpty()) {
            insights.add(insight("ok", "Tout est sous contrôle : aucune alerte pour le moment.", null, null));
        }

        // ---------- Assemblage ----------
        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("requests", queueDao.countRequests());
        kpi.put("requestsToday", requestsToday);
        kpi.put("requestsTrend", trendPercent(requestsToday, requestsYesterday));
        kpi.put("waiting", queue.size());
        kpi.put("urgent", urgent);
        kpi.put("planned", appointmentDao.countByStatus(com.medipriority.entity.AppointmentStatus.PLANNED));
        kpi.put("plannedToday", plannedToday);
        kpi.put("freeSlots", freeSlots);
        kpi.put("occupancy", freeSlots + takenSlots == 0 ? 0 : Math.round(takenSlots * 100.0 / (freeSlots + takenSlots)));
        kpi.put("specialties", specialtyDao.count());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("serverTime", System.currentTimeMillis());
        data.put("admin", adminName);
        data.put("kpi", kpi);
        data.put("priority", priority);
        data.put("requests7", series(reqLabels, reqValues));
        data.put("appointments7", series(appLabels, appValues));
        data.put("specialties", specialties);
        data.put("queue", queueRows);
        data.put("upcoming", upcoming);
        data.put("insights", insights);
        return data;
    }

    /** Évolution en % entre hier et aujourd'hui. null = pas de comparaison possible (hier = 0). */
    public static Integer trendPercent(long today, long yesterday) {
        if (yesterday == 0) return null;
        return (int) Math.round((today - yesterday) * 100.0 / yesterday);
    }

    private static Map<String, Object> series(List<Object> labels, List<Object> values) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("labels", labels);
        m.put("values", values);
        return m;
    }

    private static Map<String, Object> insight(String type, String text, String link, String action) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("text", text);
        m.put("link", link);
        m.put("action", action);
        return m;
    }
}
