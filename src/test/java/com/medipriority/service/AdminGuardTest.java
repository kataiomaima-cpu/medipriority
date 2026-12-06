package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import com.medipriority.entity.Role;
import com.medipriority.entity.User;
import com.medipriority.util.BusinessRuleException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminGuardTest {

    @Mock EntityManager em;
    @InjectMocks AdminGuard guard;

    private User user(Role role, boolean active) {
        User u = new User();
        u.setRole(role);
        u.setActive(active);
        return u;
    }

    @Test
    void adminIsAllowed() {
        when(em.find(User.class, 1L)).thenReturn(user(Role.ADMIN, true));
        assertTrue(guard.isAdmin(1L));
        assertNotNull(guard.requireAdmin(1L));
    }

    @Test
    void patientAndProfessionalAreRefused() {
        when(em.find(User.class, 2L)).thenReturn(user(Role.PATIENT, true));
        when(em.find(User.class, 3L)).thenReturn(user(Role.PROFESSIONAL, true));
        assertFalse(guard.isAdmin(2L));
        assertThrows(BusinessRuleException.class, () -> guard.requireAdmin(2L));
        assertThrows(BusinessRuleException.class, () -> guard.requireAdmin(3L));
    }

    @Test
    void inactiveAdminUnknownUserAndNullAreRefused() {
        when(em.find(User.class, 4L)).thenReturn(user(Role.ADMIN, false));
        assertFalse(guard.isAdmin(4L));
        assertFalse(guard.isAdmin(99L));
        assertFalse(guard.isAdmin(null));
    }
}
