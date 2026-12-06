package com.medipriority.service;

import com.medipriority.entity.*;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * DONNÉES FICTIVES pour travailler seul sur le Module C (section 6.4 du cahier de cadrage).
 * Elles simulent ce que A et B produiraient. À SUPPRIMER (avec DevSetupServlet) à l'intégration.
 * Si la base contient déjà des utilisateurs (créés par A ou B), on n'ajoute rien, sauf un admin s'il n'y en a pas.
 */
@Stateless
public class DemoDataService {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    /** Prépare les données de démonstration si besoin et retourne l'id d'un administrateur. */
    public Long ensureAdmin() {
        long users = em.createQuery("SELECT COUNT(u) FROM User u", Long.class).getSingleResult();
        if (users == 0) seedAll();

        List<User> admins = em.createQuery("SELECT u FROM User u WHERE u.role = :r", User.class)
                .setParameter("r", Role.ADMIN).setMaxResults(1).getResultList();
        if (!admins.isEmpty()) return admins.get(0).getId();

        User admin = newUser("Admin Démo", "admin@medipriority.ma", Role.ADMIN);
        em.persist(admin);
        return admin.getId();
    }

    // =================== Pour une démonstration vivante du tableau de bord ===================

    private static final String[] REASONS = {
        "Douleurs persistantes (donnée fictive)", "Contrôle de routine (donnée fictive)", "Suivi de traitement (donnée fictive)",
        "Résultats d'analyses à discuter (donnée fictive)", "Fatigue inhabituelle (donnée fictive)", "Vertiges (donnée fictive)"
    };
    private final Random random = new Random();

    /** Ajoute un historique des 7 derniers jours (demandes + rendez-vous) pour que les graphiques soient remplis. */
    public void ensureHistory() {
        long requests = em.createQuery("SELECT COUNT(r) FROM AppointmentRequest r", Long.class).getSingleResult();
        List<Patient> patients = em.createQuery("SELECT p FROM Patient p", Patient.class).getResultList();
        List<Specialty> specialties = em.createQuery("SELECT s FROM Specialty s", Specialty.class).getResultList();
        List<User> pros = em.createQuery("SELECT u FROM User u WHERE u.role = :r", User.class)
                .setParameter("r", Role.PROFESSIONAL).setMaxResults(1).getResultList();
        if (requests >= 20 || patients.isEmpty() || specialties.isEmpty() || pros.isEmpty()) return;

        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < 16; i++) {
            AppointmentRequest r = request(patients.get(random.nextInt(patients.size())),
                    specialties.get(random.nextInt(specialties.size())), REASONS[random.nextInt(REASONS.length)],
                    now.minusDays(i % 7).minusHours(random.nextInt(8)), randomLevel(), "Décision de démonstration", pros.get(0));
            r.setStatus(RequestStatus.SCHEDULED);

            Appointment appointment = new Appointment();
            appointment.setRequest(r);
            LocalDateTime start = now.plusDays((i % 7) - 2).withHour(9 + i % 5).withMinute(0).withSecond(0).withNano(0);
            appointment.setSlotStart(start);
            appointment.setSlotEnd(start.plusMinutes(AdminService.SLOT_MINUTES));
            appointment.setStatus(start.isBefore(now) ? AppointmentStatus.DONE : AppointmentStatus.PLANNED);
            em.persist(appointment);
        }
    }

    /** Simule l'arrivée d'une nouvelle demande déjà priorisée (comme si A et B venaient de la traiter). */
    public void addRandomRequest() {
        List<Patient> patients = em.createQuery("SELECT p FROM Patient p", Patient.class).getResultList();
        List<Specialty> specialties = em.createQuery("SELECT s FROM Specialty s", Specialty.class).getResultList();
        List<User> pros = em.createQuery("SELECT u FROM User u WHERE u.role = :r", User.class)
                .setParameter("r", Role.PROFESSIONAL).setMaxResults(1).getResultList();
        if (patients.isEmpty() || specialties.isEmpty() || pros.isEmpty()) return;

        request(patients.get(random.nextInt(patients.size())), specialties.get(random.nextInt(specialties.size())),
                REASONS[random.nextInt(REASONS.length)], LocalDateTime.now(), randomLevel(),
                "Demande simulée pour la démonstration", pros.get(0));
    }

    private PriorityLevel randomLevel() {
        int n = random.nextInt(10);
        if (n < 2) return PriorityLevel.URGENT;
        if (n < 5) return PriorityLevel.HIGH;
        if (n < 8) return PriorityLevel.MEDIUM;
        return PriorityLevel.LOW;
    }

    private void seedAll() {
        User admin = newUser("Admin Démo", "admin@medipriority.ma", Role.ADMIN);
        User doctor = newUser("Dr. Karim Alaoui", "pro@medipriority.ma", Role.PROFESSIONAL);
        em.persist(admin);
        em.persist(doctor);

        Patient sara = newPatient("Sara Benali", "patient1@medipriority.ma");
        Patient youssef = newPatient("Youssef El Idrissi", "patient2@medipriority.ma");
        Patient amina = newPatient("Amina Tazi", "patient3@medipriority.ma");
        Patient omar = newPatient("Omar Chraibi", "patient4@medipriority.ma");

        Specialty cardio = newSpecialty("Cardiologie", "Maladies du coeur et des vaisseaux");
        Specialty neuro = newSpecialty("Neurologie", "Maladies du système nerveux");
        Specialty dermato = newSpecialty("Dermatologie", "Maladies de la peau");
        Specialty pedia = newSpecialty("Pédiatrie", "Santé de l'enfant");

        // 3 jours x 3 horaires pour chaque spécialité
        for (Specialty s : List.of(cardio, neuro, dermato, pedia)) {
            for (int day = 1; day <= 3; day++) {
                for (int hour = 9; hour <= 11; hour++) {
                    LocalDateTime start = LocalDate.now().plusDays(day).atTime(hour, 0);
                    Slot slot = new Slot();
                    slot.setSpecialty(s);
                    slot.setSlotStart(start);
                    slot.setSlotEnd(start.plusMinutes(AdminService.SLOT_MINUTES));
                    em.persist(slot);
                }
            }
        }

        // Demandes AVEC priorité validée (elles apparaîtront dans la file)
        request(sara, cardio, "Douleurs thoraciques récurrentes (donnée fictive)", LocalDateTime.now().minusHours(5),
                PriorityLevel.URGENT, "Symptômes cardiaques : examen rapide nécessaire", doctor);
        request(youssef, neuro, "Migraines fréquentes (donnée fictive)", LocalDateTime.now().minusDays(3),
                PriorityLevel.HIGH, "Migraines répétées, bilan à prévoir", doctor);
        request(amina, dermato, "Eczéma léger (donnée fictive)", LocalDateTime.now().minusDays(4),
                PriorityLevel.LOW, "Pas de signe de gravité", doctor);
        request(omar, cardio, "Contrôle annuel (donnée fictive)", LocalDateTime.now().minusDays(2),
                PriorityLevel.MEDIUM, "Suivi de routine", doctor);
        request(sara, cardio, "Suivi de la tension (donnée fictive)", LocalDateTime.now().minusDays(1),
                PriorityLevel.HIGH, "Tension élevée sur le dernier compte rendu", doctor);

        // Demandes SANS priorité validée : elles ne doivent PAS apparaître dans la file
        request(youssef, dermato, "Tache sur la peau (donnée fictive)", LocalDateTime.now().minusHours(2), null, null, null);
        AppointmentRequest underReview = request(amina, neuro, "Vertiges (donnée fictive)",
                LocalDateTime.now().minusHours(1), null, null, null);
        underReview.setStatus(RequestStatus.UNDER_REVIEW);
    }

    private User newUser(String fullName, String email, Role role) {
        User u = new User();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPasswordHash("DEMO-PAS-DE-CONNEXION");   // ce n'est pas un vrai mot de passe : la connexion de démo ne le vérifie pas
        u.setRole(role);
        return u;
    }

    private Patient newPatient(String fullName, String email) {
        User u = newUser(fullName, email, Role.PATIENT);
        em.persist(u);
        Patient p = new Patient();
        p.setUser(u);
        p.setPhone("0600000000");
        em.persist(p);
        return p;
    }

    private Specialty newSpecialty(String name, String description) {
        Specialty s = new Specialty();
        s.setName(name);
        s.setDescription(description);
        em.persist(s);
        return s;
    }

    private AppointmentRequest request(Patient patient, Specialty specialty, String reason, LocalDateTime createdAt,
                                       PriorityLevel level, String justification, User professional) {
        AppointmentRequest r = new AppointmentRequest();
        r.setPatient(patient);
        r.setSpecialty(specialty);
        r.setReason(reason);
        r.setCreatedAt(createdAt);
        r.setStatus(level == null ? RequestStatus.SUBMITTED : RequestStatus.PRIORITIZED);
        em.persist(r);
        if (level != null) {
            PriorityAssessment a = new PriorityAssessment();
            a.setRequest(r);
            a.setProfessional(professional);
            a.setLevel(level);
            a.setJustification(justification);
            a.setAssessedAt(LocalDateTime.now());
            a.setActive(true);
            em.persist(a);
        }
        return r;
    }
}
