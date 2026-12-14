package com.medipriority.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * OCR = lecture d'une IMAGE (scan, photo) pour en sortir du texte.
 * On utilise le programme gratuit Tesseract, installé sur l'ordinateur, que l'on lance comme une commande :
 *     tesseract image.png stdout -l fra+eng
 * Tesseract affiche le texte lu : on le récupère. Pas de librairie compliquée à brancher.
 *
 * Où est tesseract ? (dans cet ordre) : variable d'environnement MEDIPRIORITY_TESSERACT, propriété système
 * medipriority.tesseract, dossier d'installation Windows habituel, sinon simplement "tesseract" (dans le PATH).
 */
public class Ocr {

    private static final int TIMEOUT_SECONDS = 90;
    private static final String WINDOWS_DEFAULT = "C:\\Program Files\\Tesseract-OCR\\tesseract.exe";

    /** Lit le texte d'une image. Lève IOException si Tesseract est absent ou échoue. */
    public static String read(Path image) throws IOException {
        try {
            return run(image, "fra+eng");           // français + anglais
        } catch (IOException e) {
            return run(image, "eng");               // le français n'est peut-être pas installé : on essaie l'anglais seul
        }
    }

    private static String run(Path image, String languages) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(command(), image.toAbsolutePath().toString(), "stdout", "-l", languages);
        builder.redirectError(ProcessBuilder.Redirect.DISCARD);   // les messages d'erreur ne nous intéressent pas (et ne doivent pas bloquer)
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            throw new IOException("Tesseract est introuvable (voir README-MODULE-B.md).", e);
        }
        //this try is called try with ressources so that we don't write in the end out.close()
        try (InputStream out = process.getInputStream()) {// the pipe through which Tesseract sends the text it prints(stdout)
            byte[] bytes = out.readAllBytes();
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("Tesseract a mis trop de temps.");
            }
            if (process.exitValue() != 0) {
                throw new IOException("Tesseract a échoué (langue manquante ?).");
            }
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Lecture interrompue.", e);
        }
    }

    private static String command() {
        String fromEnv = System.getenv("MEDIPRIORITY_TESSERACT");// variable d'environment
        if (fromEnv != null && !fromEnv.isBlank()) return fromEnv;
        String fromProperty = System.getProperty("medipriority.tesseract");// system property
        if (fromProperty != null && !fromProperty.isBlank()) return fromProperty;
        if (Files.isRegularFile(Paths.get(WINDOWS_DEFAULT))) return WINDOWS_DEFAULT;// usual windows path
        return "tesseract";// if not, this works if it's in the path
    }
}
