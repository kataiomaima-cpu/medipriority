package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.medipriority.dao.UserDAO;
import com.medipriority.entity.Role;
import com.medipriority.entity.User;
import com.medipriority.util.BusinessRuleException;
import com.medipriority.util.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Test unitaire avec Mockito : le DAO est simulé, aucune base de données n'est utilisée. */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserDAO userDao;
    @InjectMocks AuthService service;

    private User lina;

    @BeforeEach
    void setUp() {
        lina = new User();
        lina.setId(1L);
        lina.setEmail("lina@example.ma");
        lina.setPasswordHash(PasswordHasher.hash("Secret123"));
        lina.setRole(Role.PATIENT);
        lina.setActive(true);
    }

    @Test
    void loginWithValidCredentialsReturnsTheUser() {
        when(userDao.findByEmail("lina@example.ma")).thenReturn(lina);

        User result = service.login("lina@example.ma", "Secret123");

        assertSame(lina, result);
    }

    @Test
    void loginRefusesWrongPassword() {
        when(userDao.findByEmail("lina@example.ma")).thenReturn(lina);

        assertThrows(BusinessRuleException.class, () -> service.login("lina@example.ma", "MauvaisMotDePasse1"));
    }

    @Test
    void loginRefusesUnknownEmailWithTheSameMessage() {
        when(userDao.findByEmail("inconnu@example.ma")).thenReturn(null);
        when(userDao.findByEmail("lina@example.ma")).thenReturn(lina);

        BusinessRuleException unknown = assertThrows(BusinessRuleException.class,
                () -> service.login("inconnu@example.ma", "Secret123"));
        BusinessRuleException wrong = assertThrows(BusinessRuleException.class,
                () -> service.login("lina@example.ma", "Faux12345"));

        assertEquals(wrong.getMessage(), unknown.getMessage());   // on ne révèle pas si l'e-mail existe
    }

    @Test
    void loginRefusesEmptyFields() {
        assertThrows(BusinessRuleException.class, () -> service.login("", "Secret123"));
        assertThrows(BusinessRuleException.class, () -> service.login("lina@example.ma", ""));
        verifyNoInteractions(userDao);
    }

    @Test
    void loginRefusesInactiveAccount() {
        lina.setActive(false);
        when(userDao.findByEmail("lina@example.ma")).thenReturn(lina);

        assertThrows(BusinessRuleException.class, () -> service.login("lina@example.ma", "Secret123"));
    }

    @Test
    void loginRefusesAccountCreatedWithTheDemoPlaceholderHash() {
        lina.setPasswordHash("DEMO-PAS-DE-CONNEXION");
        when(userDao.findByEmail("lina@example.ma")).thenReturn(lina);

        assertThrows(BusinessRuleException.class, () -> service.login("lina@example.ma", "DEMO-PAS-DE-CONNEXION"));
    }
}
