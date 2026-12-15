package com.medipriority.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Protection CSRF simple.
 *
 * Le risque : un autre site pourrait envoyer un formulaire à notre place pendant que le patient est connecté.
 * La parade : chaque formulaire contient un jeton secret (champ caché "csrf") que seul notre site connaît.
 *  - get()     : crée le jeton (une fois par session) pour l'afficher dans les formulaires.
 *  - isValid() : vérifie, à chaque POST, que le jeton reçu est bien celui de la session.
 */

public class CsrfToken {

    public static final String SESSION_KEY = "csrfToken";
    public static final String PARAM_NAME = "csrf";

    private static final SecureRandom RANDOM = new SecureRandom();

    /** Retourne le jeton de la session (et le crée s'il n'existe pas encore). */
    public static String get(HttpSession session) {
        String token = (String) session.getAttribute(SESSION_KEY);
        if (token == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute(SESSION_KEY, token);
        }
        return token;
    }

    /** Vrai si le jeton envoyé par le formulaire est celui de la session. */
    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return false;

        String expected = (String) session.getAttribute(SESSION_KEY);
        String received = request.getParameter(PARAM_NAME);
        if (expected == null || received == null) return false;

        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                received.getBytes(StandardCharsets.UTF_8));
    }
}
