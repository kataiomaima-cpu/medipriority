package com.medipriority.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Test unitaire : aucun serveur, aucune base. */
class PasswordHasherTest {

    @Test
    void hashNeverContainsThePlainPassword() {
        String hash = PasswordHasher.hash("Secret123");
        assertFalse(hash.contains("Secret123"));
        assertTrue(hash.startsWith("pbkdf2_sha256$"));
    }

    @Test
    void correctPasswordMatchesAndWrongPasswordDoesNot() {
        String hash = PasswordHasher.hash("Secret123");
        assertTrue(PasswordHasher.matches("Secret123", hash));
        assertFalse(PasswordHasher.matches("secret123", hash));
    }

    @Test
    void samePasswordGivesTwoDifferentHashesBecauseOfTheSalt() {
        assertNotEquals(PasswordHasher.hash("Secret123"), PasswordHasher.hash("Secret123"));
    }

    @Test
    void unknownFormatIsRefusedWithoutError() {
        // « DEMO-PAS-DE-CONNEXION » est la valeur utilisée par les données de démonstration du module C
        assertFalse(PasswordHasher.matches("x", "DEMO-PAS-DE-CONNEXION"));
        assertFalse(PasswordHasher.matches("x", null));
        assertFalse(PasswordHasher.matches(null, PasswordHasher.hash("x")));
    }
}
