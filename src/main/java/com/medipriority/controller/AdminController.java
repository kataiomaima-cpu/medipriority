package com.medipriority.controller;

import com.medipriority.dto.AppointmentRow;
import com.medipriority.dto.QueueRow;
import com.medipriority.dto.SlotRow;
import com.medipriority.dto.SpecialtyRow;
import com.medipriority.entity.Appointment;
import com.medipriority.entity.AppointmentStatus;
import com.medipriority.entity.AuditLog;
import com.medipriority.entity.PriorityAssessment;
import com.medipriority.entity.PriorityLevel;
import com.medipriority.entity.Slot;
import com.medipriority.entity.User;
import com.medipriority.service.*;
import com.medipriority.util.BusinessRuleException;
import com.medipriority.util.Json;
import com.medipriority.util.Labels;
import com.medipriority.util.SessionKeys;
import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Le CONTROLLER du Module C : reçoit les requêtes HTTP de l'administrateur.
 *   - doGet  : AFFICHER une page   (on prépare les données puis on "forward" vers une JSP)
 *   - doPost : EXÉCUTER une action (ajout, suppression, attribution...) puis on "redirect"
 * Il ne contient aucune règle métier : il appelle les Services.
 *
 * URL gérées :
 *   GET  /admin, /admin/specialties, /admin/slots, /admin/queue, /admin/appointments
 *   GET  /admin/api/dashboard        : données du tableau de bord en JSON (rafraîchies toutes les 8 s)
 *   GET  /admin/api/history?id=      : historique d'un rendez-vous en JSON
 *   GET  /admin/export?type=         : CSV (queue, specialties, slots, appointments) - s'ouvre dans Excel
 *   POST /admin/specialties/save | /admin/specialties/delete
 *   POST /admin/slots/save | /admin/slots/delete | /admin/slots/delete-many | /admin/slots/generate
 *   POST /admin/queue/assign
 *   POST /admin/appointments/status
 */
@WebServlet("/admin/*")
public class AdminController extends HttpServlet {

    @EJB private AdminGuard guard;
    @EJB private SpecialtyService specialtyService;
    @EJB private AdminService adminService;
    @EJB private QueueService queueService;
    @EJB private AppointmentService appointmentService;
    @EJB private DashboardService dashboardService;
    @EJB private PageStatsService statsService;

    // =================== AFFICHER ===================
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path == null || path.equals("/")) path = "/dashboard";

        // Ces URL ne renvoient pas une page HTML : on répond directement.
        if (path.equals("/api/dashboard")) { sendDashboardJson(req, resp); return; }
        if (path.equals("/api/history")) { sendHistoryJson(req, resp); return; }
        if (path.equals("/export")) { sendCsv(req, resp); return; }

        // Message (succès / erreur) laissé par la dernière action POST
        HttpSession session = req.getSession();
        req.setAttribute("success", session.getAttribute("success"));
        req.setAttribute("error", session.getAttribute("error"));
        session.removeAttribute("success");
        session.removeAttribute("error");

        // Utilisateur affiché en haut à droite + compteurs du menu (badge rouge et cloche)
        User me = guard.requireAdmin(userId(req));
        req.setAttribute("currentName", me.getFullName());
        req.setAttribute("currentInitials", Labels.initials(me.getFullName()));
        List<PriorityAssessment> queue = queueService.getQueue();
        req.setAttribute("waitingCount", queue.size());
        req.setAttribute("urgentCount", queue.stream().filter(a -> a.getLevel() == PriorityLevel.URGENT).count());

        switch (path) {
            case "/dashboard":
                // Le tableau de bord est dessiné par dashboard.js à partir de ce JSON (puis rafraîchi toutes les 8 s)
                req.setAttribute("initialJson", Json.write(dashboardService.build(me.getFullName())));
                show(req, resp, "dashboard", "Tableau de bord", "GÉNÉRAL");
                break;

            case "/specialties": {
                List<SpecialtyRow> rows = specialtyService.rows();
                req.setAttribute("rows", rows);
                req.setAttribute("kpi", statsService.specialtyKpis(rows, queue));
                req.setAttribute("editing", specialtyService.get(toLong(req.getParameter("edit"))));   // ?edit=3 : pré-remplit le formulaire
                show(req, resp, "specialties", "Spécialités et services", "ORGANISATION");
                break;
            }

            case "/slots":
                req.setAttribute("rows", slotRows());
                req.setAttribute("kpi", statsService.slotKpis());
                req.setAttribute("specialties", specialtyService.list());
                req.setAttribute("today", java.time.LocalDate.now());
                req.setAttribute("assignJson", assignJson(queue));
                show(req, resp, "slots", "Créneaux disponibles", "ORGANISATION");
                break;

            case "/queue":
                req.setAttribute("queue", queueRows(queue));
                req.setAttribute("side", statsService.queueSide(queue));
                req.setAttribute("specialties", specialtyService.list());
                req.setAttribute("assignJson", assignJson(queue));
                show(req, resp, "queue", "File d'attente", "FILE ET RENDEZ-VOUS");
                break;

            case "/appointments":
                req.setAttribute("rows", appointmentRows());
                req.setAttribute("kpi", statsService.appointmentStats());
                req.setAttribute("specialties", specialtyService.list());
                req.setAttribute("assignJson", assignJson(queue));
                show(req, resp, "appointments", "Rendez-vous", "FILE ET RENDEZ-VOUS");
                break;

            default:
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    // =================== EXÉCUTER UNE ACTION ===================
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");   // pour bien lire les accents du formulaire
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        HttpSession session = req.getSession();
        Long adminId = userId(req);
        String redirectTo = "/admin";

        try {
            switch (path) {
                case "/specialties/save":
                    redirectTo = "/admin/specialties";
                    specialtyService.save(adminId, toLong(req.getParameter("id")), req.getParameter("name"), req.getParameter("description"));
                    session.setAttribute("success", "Spécialité enregistrée.");
                    break;

                case "/specialties/delete":
                    redirectTo = "/admin/specialties";
                    specialtyService.delete(adminId, toLong(req.getParameter("id")));
                    session.setAttribute("success", "Spécialité supprimée.");
                    break;

                case "/slots/save":
                    redirectTo = "/admin/slots";
                    adminService.addSlot(adminId, toLong(req.getParameter("specialtyId")), req.getParameter("date"), req.getParameter("time"));
                    session.setAttribute("success", "Créneau ajouté : il est proposé dans la file d'attente.");
                    break;

                case "/slots/delete":
                    redirectTo = "/admin/slots";
                    adminService.deleteSlot(adminId, toLong(req.getParameter("id")));
                    session.setAttribute("success", "Créneau supprimé.");
                    break;

                case "/slots/delete-many": {
                    redirectTo = "/admin/slots";
                    List<Long> ids = new ArrayList<>();
                    String[] values = req.getParameterValues("ids");
                    if (values != null) for (String v : values) ids.add(toLong(v));
                    int[] result = adminService.deleteSlots(adminId, ids);
                    session.setAttribute("success", result[0] + " créneau(x) supprimé(s)"
                            + (result[1] > 0 ? " · " + result[1] + " ignoré(s) (déjà attribués)." : "."));
                    break;
                }

                case "/slots/generate": {
                    redirectTo = "/admin/slots";
                    int days;
                    try { days = Integer.parseInt(req.getParameter("days")); } catch (NumberFormatException e) { days = 0; }
                    int created = adminService.generateSlots(adminId, toLong(req.getParameter("specialtyId")),
                            req.getParameter("date"), days, req.getParameter("from"), req.getParameter("to"));
                    session.setAttribute("success", created + " créneau(x) généré(s).");
                    break;
                }

                case "/queue/assign":
                    redirectTo = backTo(req.getParameter("from"), "/admin/queue");
                    appointmentService.assign(adminId, toLong(req.getParameter("requestId")), toLong(req.getParameter("slotId")));
                    session.setAttribute("success", "Rendez-vous attribué.");
                    break;

                case "/appointments/status":
                    redirectTo = "/admin/appointments";
                    appointmentService.changeStatus(adminId, toLong(req.getParameter("id")), toStatus(req.getParameter("status")));
                    session.setAttribute("success", "Statut du rendez-vous mis à jour.");
                    break;

                default:
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
            }
        } catch (BusinessRuleException e) {
            // Erreur métier (message en français) : on l'affiche à l'admin
            session.setAttribute("error", e.getMessage());
        }

        // Redirect après POST : évite de rejouer l'action si l'admin actualise la page
        resp.sendRedirect(req.getContextPath() + redirectTo);
    }

    // =================== OUTILS ===================
    /** Choisit la JSP à afficher. "active" sert à surligner le menu de gauche, "crumb" est le petit titre au-dessus. */
    private void show(HttpServletRequest req, HttpServletResponse resp, String view, String title, String crumb)
            throws ServletException, IOException {
        req.setAttribute("active", view);
        req.setAttribute("pageTitle", title);
        req.setAttribute("crumb", crumb);
        req.getRequestDispatcher("/WEB-INF/views/admin/" + view + ".jsp").forward(req, resp);
    }

    /** Après une attribution, on revient à la page d'où l'on vient (liste blanche : pas de redirection libre). */
    private String backTo(String from, String fallback) {
        if (from == null) return fallback;
        return switch (from) {
            case "dashboard" -> "/admin";
            case "slots" -> "/admin/slots";
            case "appointments" -> "/admin/appointments";
            default -> fallback;
        };
    }

    private void sendDashboardJson(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User me = guard.requireAdmin(userId(req));
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(Json.write(dashboardService.build(me.getFullName())));
    }

    /** Historique d'un rendez-vous (fenêtre « Historique » de la page Rendez-vous). */
    private void sendHistoryJson(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        guard.requireAdmin(userId(req));
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        List<Object> items = new ArrayList<>();
        try {
            for (AuditLog log : appointmentService.history(toLong(req.getParameter("id")))) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("action", Labels.action(log.getAction()));
                m.put("when", Labels.dateTime(log.getCreatedAt()));
                m.put("who", log.getActor() == null ? "" : log.getActor().getFullName());
                String d = log.getDetails();
                m.put("details", d == null ? "" : (d.startsWith("slot=") ? "Créneau " + d.substring(5) : d));
                items.add(m);
            }
        } catch (BusinessRuleException e) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
        resp.getWriter().write(Json.write(items));
    }

    /** Export CSV (séparateur ; et BOM UTF-8 pour qu'Excel affiche bien les accents). */
    private void sendCsv(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        guard.requireAdmin(userId(req));
        String type = req.getParameter("type") == null ? "queue" : req.getParameter("type");
        List<String[]> lines = new ArrayList<>();
        String name;
        switch (type) {
            case "specialties":
                name = "specialites";
                lines.add(new String[]{"ID", "Nom", "Description", "Creneaux a venir", "Dont libres", "Etat"});
                for (SpecialtyRow r : specialtyService.rows())
                    lines.add(new String[]{r.getIdText(), r.getName(), r.getDescription(), "" + r.getSlotCount(), "" + r.getFreeCount(), r.isActive() ? "Active" : "Inactive"});
                break;
            case "slots":
                name = "creneaux";
                lines.add(new String[]{"Date", "Heure", "Specialite", "Professionnel", "Etat"});
                for (SlotRow r : slotRows())
                    lines.add(new String[]{r.getDayText(), r.getTimeText(), r.getSpecialtyName(), r.getProfessional(), r.getStateLabel()});
                break;
            case "appointments":
                name = "rendez-vous";
                lines.add(new String[]{"Date", "Heure", "Patient", "Specialite", "Professionnel", "Statut"});
                for (AppointmentRow r : appointmentRows())
                    lines.add(new String[]{r.getDayText(), r.getTimeText(), r.getPatientName(), r.getSpecialtyName(), r.getProfessional(), r.getStatusLabel()});
                break;
            default:
                name = "file-attente";
                lines.add(new String[]{"Rang", "Patient", "Specialite", "Priorite", "Justification", "Date de la demande"});
                int rank = 1;
                for (QueueRow r : queueRows(queueService.getQueue()))
                    lines.add(new String[]{"" + rank++, r.getPatientName(), r.getSpecialtyName(), r.getLevelLabel(), r.getJustification(), r.getCreatedText()});
        }
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + name + ".csv\"");
        PrintWriter out = resp.getWriter();
        out.write('\uFEFF');
        for (String[] line : lines) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < line.length; i++) sb.append(i > 0 ? ";" : "").append(csv(line[i]));
            out.write(sb.append("\r\n").toString());
        }
    }

    private String csv(String value) {
        return "\"" + (value == null ? "" : value.replace("\"", "\"\"")) + "\"";
    }

    private List<QueueRow> queueRows(List<PriorityAssessment> queue) {
        List<QueueRow> rows = new ArrayList<>();
        for (PriorityAssessment a : queue) rows.add(new QueueRow(a));
        return rows;
    }

    private List<SlotRow> slotRows() {
        Map<Long, String> pros = specialtyService.professionalLabels();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = now.toLocalDate().atStartOfDay();        // on n'affiche pas les jours passés
        List<SlotRow> rows = new ArrayList<>();
        for (Slot s : adminService.listSlots()) {
            if (s.getSlotStart().isBefore(from)) continue;
            rows.add(new SlotRow(s, pros.get(s.getSpecialty().getId()), now));
        }
        return rows;
    }

    private List<AppointmentRow> appointmentRows() {
        Map<Long, String> pros = specialtyService.professionalLabels();
        List<AppointmentRow> rows = new ArrayList<>();
        for (Appointment a : appointmentService.list()) {
            Long spId = a.getRequest().getSpecialty() == null ? null : a.getRequest().getSpecialty().getId();
            rows.add(new AppointmentRow(a, spId == null ? "" : pros.get(spId)));
        }
        return rows;
    }

    /** Données de la fenêtre « Attribuer un créneau » : demandes en attente + créneaux libres par spécialité. */
    private String assignJson(List<PriorityAssessment> queue) {
        List<Object> requests = new ArrayList<>();
        for (QueueRow r : queueRows(queue)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getRequestId());
            m.put("patient", r.getPatientName());
            m.put("specialtyId", r.getSpecialtyId());
            m.put("specialty", r.getSpecialtyName());
            m.put("level", r.getLevelLabel());
            m.put("css", r.getCssClass());
            requests.add(m);
        }
        Map<String, Object> slots = new LinkedHashMap<>();
        for (Slot s : adminService.listAvailableSlots()) {
            @SuppressWarnings("unchecked")
            List<Object> list = (List<Object>) slots.computeIfAbsent(String.valueOf(s.getSpecialty().getId()), k -> new ArrayList<>());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("label", s.getLabel());
            list.add(m);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("requests", requests);
        data.put("slots", slots);
        return Json.write(data);
    }

    private Long userId(HttpServletRequest req) {
        return (Long) req.getSession().getAttribute(SessionKeys.USER_ID);
    }

    private Long toLong(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw new BusinessRuleException("Identifiant invalide.");
        }
    }

    private AppointmentStatus toStatus(String value) {
        try {
            return AppointmentStatus.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new BusinessRuleException("Statut invalide.");
        }
    }
}
