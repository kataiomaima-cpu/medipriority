package com.medipriority.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hachage des mots de passe avec PBKDF2 (algorithme standard fourni par Java, aucune bibliothèque à ajouter).
 *
 * Principe :
 *  1. On génère un "sel" aléatoire (différent pour chaque mot de passe).
 *  2. On mélange mot de passe + sel avec PBKDF2, répété 600 000 fois (ce qui rend les attaques très lentes).
 *  3. On enregistre en base : algorithme $ nombre de répétitions $ sel $ résultat.
 *
 * Le hachage ne peut pas être "défait" : pour vérifier un mot de passe, on refait le même calcul
 * avec le sel enregistré et on compare les deux résultats.
 *
 * Cette classe est commune : le futur espace professionnel et l'espace administrateur peuvent l'utiliser aussi.
 */
public class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2_sha256";
    private static final int ITERATIONS = 600_000; //lisibilité
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;

    private static final SecureRandom RANDOM = new SecureRandom();

    /** Retourne le texte à enregistrer dans User.passwordHash. */
    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] key = derive(password, salt, ITERATIONS);//effectue le calcule criptographie 
        return PREFIX + "$" + ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(key);
    }

    /** Vrai si le mot de passe saisi correspond au hachage enregistré. Un format inconnu donne toujours "faux". */
    public static boolean matches(String password, String storedHash) {
        if (password == null || storedHash == null) return false;

        String[] parts = storedHash.split("\\$"); //separer
        if (parts.length != 4 || !parts[0].equals(PREFIX)) return false;

        try {
            int iterations = Integer.parseInt(parts[1]); //Convertit la chaîne "600000" en un entier 600000.
            byte[] salt = Base64.getDecoder().decode(parts[2]);//byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);//byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = derive(password, salt, iterations);
            return MessageDigest.isEqual(expected, actual);   // comparaison à durée constante
        } catch (IllegalArgumentException e) {
            return false;   // nombre ou base64 invalide
        }
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        try {                              //convertir le mot de passe en tableau de caractère
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();//SecretKeyFactory est donc une classe Java permettant de générer des clés cryptographiques selon un algorithme donné
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Hachage du mot de passe impossible", e);
        }
    }
}
