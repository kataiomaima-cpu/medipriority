package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.medipriority.dao.PatientDAO;
import com.medipriority.dao.UserDAO;
import com.medipriority.entity.Patient;
import com.medipriority.entity.Role;
import com.medipriority.entity.User;
import com.medipriority.util.PasswordHasher;
import com.medipriority.util.ValidationException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Test unitaire avec Mockito : inscription et profil. */
@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock PatientGuard guard;
    @Mock UserDAO userDao;
    @Mock PatientDAO patientDao;
    @InjectMocks PatientService service;

    private Patient register(String email, String password, String confirm, String birthDate) {
        return service.register("Lina Bennani", email, "06 12 34 56 78", birthDate, password, confirm);
    }

    // =================== Inscription ===================

    @Test
    void validRegistrationCreatesAPatientUserAndAPatient() {
        register("Lina@Example.ma", "Secret123", "Secret123", "2000-05-12");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        ArgumentCaptor<Patient> patientCaptor = ArgumentCaptor.forClass(Patient.class);
        verify(userDao).save(userCaptor.capture());
        verify(patientDao).save(patientCaptor.capture());

        User user = userCaptor.getValue();
        assertEquals(Role.PATIENT, user.getRole());              // le rôle est imposé par le service
        assertTrue(user.isActive());
        assertEquals("lina@example.ma", user.getEmail());        // e-mail normalisé en minuscules
        assertNotEquals("Secret123", user.getPasswordHash());    // jamais en clair
        assertTrue(PasswordHasher.matches("Secret123", user.getPasswordHash()));

        Patient patient = patientCaptor.getValue();
        assertSame(user, patient.getUser());
        assertEquals(LocalDate.of(2000, 5, 12), patient.getBirthDate());
    }

    @Test
    void registrationRefusesEmailAlreadyUsed() {
        when(userDao.findByEmail("lina@example.ma")).thenReturn(new User());

        ValidationException e = assertThrows(ValidationException.class,
                () -> register("lina@example.ma", "Secret123", "Secret123", "2000-05-12"));

        assertTrue(e.getErrors().containsKey("email"));
        verify(userDao, never()).save(any());
        verify(patientDao, never()).save(any());
    }

    @Test
    void registrationRefusesDifferentPasswords() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> register("lina@example.ma", "Secret123", "Autre12345", "2000-05-12"));

        assertTrue(e.getErrors().containsKey("confirmPassword"));
    }

    @Test
    void registrationRefusesWeakPassword() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> register("lina@example.ma", "abc", "abc", "2000-05-12"));

        assertTrue(e.getErrors().containsKey("password"));
    }

    @Test
    void registrationRefusesBirthDateInTheFuture() {
        String tomorrow = LocalDate.now().plusDays(1).toString();

        ValidationException e = assertThrows(ValidationException.class,
                () -> register("lina@example.ma", "Secret123", "Secret123", tomorrow));

        assertTrue(e.getErrors().containsKey("birthDate"));
    }

    @Test
    void registrationReportsAllEmptyFieldsAtOnce() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.register("", "", "", "", "", ""));

        assertEquals(5, e.getErrors().size());   // nom, e-mail, téléphone, date de naissance, mot de passe
        verifyNoInteractions(userDao);
    }

    // =================== Profil ===================

    private Patient existingPatient() {
        User user = new User();
        user.setId(1L);
        user.setFullName("Lina Bennani");
        user.setEmail("lina@example.ma");
        user.setRole(Role.PATIENT);
        user.setActive(true);
        Patient patient = new Patient();
        patient.setId(10L);
        patient.setUser(user);
        return patient;
    }

    @Test
    void profileUpdateChangesOnlyTheAllowedFields() {
        Patient patient = existingPatient();
        when(guard.requirePatient(1L)).thenReturn(patient);

        service.updateProfile(1L, "Lina B. Alaoui", "nouveau@example.ma", "0612345678", "1999-01-02");

        User user = patient.getUser();
        assertEquals("Lina B. Alaoui", user.getFullName());
        assertEquals("nouveau@example.ma", user.getEmail());
        assertEquals("0612345678", patient.getPhone());
        assertEquals(LocalDate.of(1999, 1, 2), patient.getBirthDate());
        assertEquals(Role.PATIENT, user.getRole());   // inchangés
        assertTrue(user.isActive());
        assertEquals(1L, user.getId());
        verify(userDao).update(user);
        verify(patientDao).update(patient);
    }

    @Test
    void profileUpdateRefusesTheEmailOfAnotherAccount() {
        Patient patient = existingPatient();
        when(guard.requirePatient(1L)).thenReturn(patient);
        User other = new User();
        other.setId(2L);
        when(userDao.findByEmail("autre@example.ma")).thenReturn(other);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.updateProfile(1L, "Lina Bennani", "autre@example.ma", "0612345678", "1999-01-02"));

        assertTrue(e.getErrors().containsKey("email"));
        verify(userDao, never()).update(any());
    }

    @Test
    void profileUpdateAcceptsKeepingTheSameEmail() {
        Patient patient = existingPatient();
        when(guard.requirePatient(1L)).thenReturn(patient);
        when(userDao.findByEmail("lina@example.ma")).thenReturn(patient.getUser());

        assertDoesNotThrow(() -> service.updateProfile(1L, "Lina Bennani", "lina@example.ma", "0612345678", "1999-01-02"));
    }
}
