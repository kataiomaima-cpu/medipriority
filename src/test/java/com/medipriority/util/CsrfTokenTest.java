package com.medipriority.util;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

/** Test unitaire de la protection CSRF (requête et session simulées avec Mockito). */
class CsrfTokenTest {

    @Test
    void tokenIsCreatedOnceAndKeptInTheSession() {
        HttpSession session = mock(HttpSession.class);
        String[] stored = new String[1];
        when(session.getAttribute(CsrfToken.SESSION_KEY)).thenAnswer(call -> stored[0]);
        doAnswer(call -> stored[0] = (String) call.getArgument(1)).when(session).setAttribute(eq(CsrfToken.SESSION_KEY), any());

        String first = CsrfToken.get(session);
        String second = CsrfToken.get(session);

        assertFalse(first.isEmpty());
        assertEquals(first, second);
    }

    @Test
    void formWithTheRightTokenIsAccepted() {
        HttpServletRequest request = requestWith("secret-token", "secret-token");
        assertTrue(CsrfToken.isValid(request));
    }

    @Test
    void formWithAWrongOrMissingTokenIsRefused() {
        assertFalse(CsrfToken.isValid(requestWith("secret-token", "autre-valeur")));
        assertFalse(CsrfToken.isValid(requestWith("secret-token", null)));
    }

    @Test
    void requestWithoutSessionIsRefused() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(null);
        assertFalse(CsrfToken.isValid(request));
    }

    private HttpServletRequest requestWith(String sessionToken, String formToken) {
        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute(CsrfToken.SESSION_KEY)).thenReturn(sessionToken);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(session);
        when(request.getParameter(CsrfToken.PARAM_NAME)).thenReturn(formToken);
        return request;
    }
}
