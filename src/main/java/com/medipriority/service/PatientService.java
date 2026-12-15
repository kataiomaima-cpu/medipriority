package com.medipriority.service;

import com.medipriority.dao.PatientDAO;
import com.medipriority.dao.UserDAO;
import com.medipriority.entity.Patient;
import com.medipriority.entity.Role;
import com.medipriority.entity.User;
import com.medipriority.util.PasswordHasher;
import com.medipriority.util.ValidationException;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Module A : inscription d'un patient et gestion de son profil.
 * Les règles de validation sont ici (côté serveur) : on ne fait jamais confiance au navigateur.
 * Chaque méthode publique est exécutée dans UNE transaction : si une erreur survient, rien n'est enregistré.
 */
@Stateless
public class PatientService {

    private static final int NAME_MIN = 2;
    private static final int NAME_MAX = 100;
    private static final int EMAIL_MAX = 150;
    private static final int PASSWORD_MIN = 8;
    private static final int PASSWORD_MAX = 100;
    private static final int MAX_AGE_YEARS = 120;

    private static final String EMAIL_PATTERN = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private static final String PHONE_PATTERN = "^\\+?[0-9]{8,15}$";

    @EJB private PatientGuard guard;
    @EJB private UserDAO userDao;
    @EJB private PatientDAO patientDao;

    // =================== INSCRIPTION ===================

    /**
     * Crée le compte (User, rôle PATIENT) puis le Patient associé, dans la même transaction.
     * Le rôle est fixé ICI : il n'existe aucun paramètre "rôle", donc l'utilisateur ne peut pas le choisir.
     */
    public Patient register(String fullName, String email, String phone, String birthDateText,
                            String password, String confirmPassword) {
        Map<String, String> errors = new LinkedHashMap<>();
        checkName(errors, fullName);
        checkEmail(errors, email);
        checkPhone(errors, phone);
        LocalDate birthDate = parseBirthDate(errors, birthDateText);
        checkPassword(errors, password, confirmPassword);

        if (!errors.containsKey("email") && userDao.findByEmail(email.trim()) != null) {
            errors.put("email", "Cette adresse e-mail est déjà utilisée.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(email.trim().toLowerCase());
        user.setPasswordHash(PasswordHasher.hash(password));   // jamais le mot de passe en clair
        user.setRole(Role.PATIENT);
        user.setActive(true);
        userDao.save(user);

        Patient patient = new Patient();
        patient.setUser(user);
        patient.setPhone(phone.trim());
        patient.setBirthDate(birthDate);
        patientDao.save(patient);
        return patient;
    }

    // =================== PROFIL ===================

    /** Le patient connecté (avec son User). */
    public Patient getPatient(Long userId) {
        return guard.requirePatient(userId);
    }

    /**
     * Modifie uniquement les informations autorisées : nom, e-mail, téléphone, date de naissance.
     * Le rôle, l'identifiant et l'état actif ne sont jamais lus depuis le formulaire.
     */
    public Patient updateProfile(Long userId, String fullName, String email, String phone, String birthDateText) {
        Patient patient = guard.requirePatient(userId);
        User user = patient.getUser();

        Map<String, String> errors = new LinkedHashMap<>();
        checkName(errors, fullName);
        checkEmail(errors, email);
        checkPhone(errors, phone);
        LocalDate birthDate = parseBirthDate(errors, birthDateText);

        if (!errors.containsKey("email")) {
            User sameEmail = userDao.findByEmail(email.trim());
            if (sameEmail != null && !sameEmail.getId().equals(user.getId())) {
                errors.put("email", "Cette adresse e-mail est déjà utilisée.");
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        user.setFullName(fullName.trim());
        user.setEmail(email.trim().toLowerCase());
        patient.setPhone(phone.trim());
        patient.setBirthDate(birthDate);
        userDao.update(user);
        patientDao.update(patient);
        return patient;
    }

    // =================== VÉRIFICATIONS (une méthode par champ) ===================

    private void checkName(Map<String, String> errors, String fullName) {
        if (fullName == null || fullName.isBlank()) {
            errors.put("fullName", "Le nom complet est obligatoire.");
        } else if (fullName.trim().length() < NAME_MIN || fullName.trim().length() > NAME_MAX) {
            errors.put("fullName", "Le nom doit contenir entre " + NAME_MIN + " et " + NAME_MAX + " caractères.");
        }
    }

    private void checkEmail(Map<String, String> errors, String email) {
        if (email == null || email.isBlank()) {
            errors.put("email", "L'adresse e-mail est obligatoire.");
        } else if (email.trim().length() > EMAIL_MAX || !email.trim().matches(EMAIL_PATTERN)) {
            errors.put("email", "L'adresse e-mail n'est pas valide.");
        }
    }

    private void checkPhone(Map<String, String> errors, String phone) {
        if (phone == null || phone.isBlank()) {
            errors.put("phone", "Le numéro de téléphone est obligatoire.");
            return;
        }
        String digitsOnly = phone.replaceAll("[ .-]", "");   // on accepte « 06 12 34 56 78 » ou « 06-12-34-56-78 »
        if (!digitsOnly.matches(PHONE_PATTERN)) {
            errors.put("phone", "Le numéro de téléphone n'est pas valide (8 à 15 chiffres).");
        }
    }

    /** Retourne la date, ou null (et un message d'erreur) si elle est absente ou incohérente. */
    private LocalDate parseBirthDate(Map<String, String> errors, String text) {
        if (text == null || text.isBlank()) {
            errors.put("birthDate", "La date de naissance est obligatoire.");
            return null;
        }
        LocalDate date;
        try {
            date = LocalDate.parse(text.trim());   // format du champ <input type="date"> : 2000-05-12
        } catch (DateTimeParseException e) {
            errors.put("birthDate", "La date de naissance n'est pas valide.");
            return null;
        }
        if (date.isAfter(LocalDate.now())) {
            errors.put("birthDate", "La date de naissance ne peut pas être dans le futur.");
            return null;
        }
        if (date.isBefore(LocalDate.now().minusYears(MAX_AGE_YEARS))) {
            errors.put("birthDate", "La date de naissance n'est pas plausible.");
            return null;
        }
        return date;
    }

    private void checkPassword(Map<String, String> errors, String password, String confirmPassword) {
        if (password == null || password.isEmpty()) {
            errors.put("password", "Le mot de passe est obligatoire.");
        } else if (password.length() < PASSWORD_MIN || password.length() > PASSWORD_MAX
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*[0-9].*")) {
            errors.put("password", "Le mot de passe doit contenir au moins " + PASSWORD_MIN
                    + " caractères, dont une lettre et un chiffre.");
        } else if (!password.equals(confirmPassword)) {
            errors.put("confirmPassword", "Les deux mots de passe ne sont pas identiques.");
        }
    }
}//h
