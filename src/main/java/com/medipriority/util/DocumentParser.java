package com.medipriority.util;

import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Étape 2 de l'analyse : chercher dans le TEXTE les 4 informations utiles, avec des règles simples (mots-clés).
 * Classe 100 % Java, sans base de données ni fichier : facile à tester et à expliquer.
 *   - type de document      : "ordonnance", "compte rendu", "certificat"...
 *   - date du document      : 12/11/2026, 2026-11-12 ou "12 novembre 2026"
 *   - spécialité mentionnée : comparée à la liste des spécialités de l'hôpital
 *   - recommandation écrite : la ligne qui commence par "Recommandation", "Conclusion"...
 * Ce qu'on ne trouve pas est signalé dans "missing" : le professionnel devra vérifier. Aucune priorité n'est décidée ici.
 */
public class DocumentParser {

    /** Résultat de la lecture. Un champ non trouvé vaut null. */
    public static class Result {
        public String type;
        public LocalDate date;
        public String specialty;
        public String recommendation;
        public final List<String> notes = new ArrayList<>();   // ce qui est incertain, en français
    }

    private static final String[] MONTHS = {"janvier", "fevrier", "mars", "avril", "mai", "juin",
        "juillet", "aout", "septembre", "octobre", "novembre", "decembre"};

    private static final Pattern DATE_NUMERIC = Pattern.compile("\\b(\\d{1,2})[/.\\-](\\d{1,2})[/.\\-](\\d{4})\\b");
    private static final Pattern DATE_ISO = Pattern.compile("\\b(\\d{4})-(\\d{2})-(\\d{2})\\b");
    private static final Pattern DATE_WORDS = Pattern.compile(
        "\\b(\\d{1,2})(?:er)?\\s+(janvier|fevrier|mars|avril|mai|juin|juillet|aout|septembre|octobre|novembre|decembre)\\s+(\\d{4})\\b");

    private static final String[] RECOMMENDATION_STARTS = {
        "recommandation", "conclusion", "conduite a tenir", "il est recommande", "je recommande", "a revoir"};

    public static Result parse(String text, List<String> specialtyNames) {
        Result result = new Result();
        String normalized = normalize(text);

        result.type = findType(normalized);
        if (result.type == null) result.notes.add("Type de document non reconnu.");

        result.date = findDate(normalized, result.notes);
        if (result.date == null) result.notes.add("Date du document non trouvée.");

        result.specialty = findSpecialty(normalized, specialtyNames, result.notes);
        if (result.specialty == null) result.notes.add("Spécialité non trouvée.");

        result.recommendation = findRecommendation(text);   // optionnelle : une ordonnance n'en a pas forcément
        return result;
    }

    /** Minuscules + sans accents : "Cardiologie" et "cardiologie" et "CARDIOLOGIE" deviennent identiques. */
    static String normalize(String text) {
        if (text == null) return "";
        String s = text.replace("œ", "oe").replace("Œ", "oe");
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return s.toLowerCase();
    }

    // ---------------------------------------------------------------- type

    private static String findType(String t) {
        if (t.contains("ordonnance")) return "Ordonnance";
        if (t.contains("compte rendu") || t.contains("compte-rendu")) return "Compte rendu médical";
        if (t.contains("certificat")) return "Certificat médical";
        if (t.contains("radiograph") || t.contains("radiolog") || t.contains("echograph")
                || t.contains("scanner") || Pattern.compile("\\birm\\b").matcher(t).find()) return "Imagerie médicale";// \b means boundary
        if (t.contains("analyse") || t.contains("biolog") || t.contains("hemogramme")) return "Résultats d'analyses";
        return null;
    }

    // ---------------------------------------------------------------- date

    private static LocalDate findDate(String t, List<String> notes) {
        Set<LocalDate> found = new LinkedHashSet<>();
        Matcher m = DATE_NUMERIC.matcher(t);
        while (m.find()) add(found, m.group(3), m.group(2), m.group(1));
        m = DATE_WORDS.matcher(t);
        while (m.find()) add(found, m.group(3), monthNumber(m.group(2)), m.group(1));
        m = DATE_ISO.matcher(t);
        while (m.find()) add(found, m.group(1), m.group(2), m.group(3));

        if (found.isEmpty()) return null;
        if (found.size() > 1) notes.add("Plusieurs dates trouvées : vérifiez la date du document.");
        return found.iterator().next();
    }

    private static void add(Set<LocalDate> dates, String year, String month, String day) {
        try {
            int y = Integer.parseInt(year);
            if (y < 1990 || y > 2100) return;
            dates.add(LocalDate.of(y, Integer.parseInt(month), Integer.parseInt(day)));
        } catch (NumberFormatException | DateTimeException e) {
            // date impossible (ex. 31/02/2026) : on l'ignore
        }
    }

    private static String monthNumber(String name) {
        for (int i = 0; i < MONTHS.length; i++) {
            if (MONTHS[i].equals(name)) return String.valueOf(i + 1);
        }
        return "0";
    }

    // ---------------------------------------------------------------- spécialité

    private static String findSpecialty(String t, List<String> names, List<String> notes) {
        String best = null;
        int bestCount = 0;
        List<String> matched = new ArrayList<>();
        for (String name : names) {
            int count = countMatches(t, patternFor(name));
            if (count > 0) {
                matched.add(name);
                if (count > bestCount) {
                    best = name;
                    bestCount = count;
                }
            }
        }
        if (matched.size() > 1) notes.add("Plusieurs spécialités mentionnées (" + String.join(", ", matched) + ") : vérifiez.");
        return best;
    }

    /**
     * Comment reconnaître une spécialité dans le texte ?
     *   "Cardiologie" -> le début de mot "cardio" (trouve aussi "cardiologue") ;
     *   "ORL" (trop court) -> le mot entier ; "Médecine interne" (deux mots) -> l'expression entière.
     */
    static Pattern patternFor(String specialtyName) {
        String n = normalize(specialtyName).trim();
        if (n.contains(" ")) return Pattern.compile("\\b" + Pattern.quote(n) + "\\b");
        String firstPart = n.split("-")[0];
        if (firstPart.length() <= 4) return Pattern.compile("\\b" + Pattern.quote(firstPart) + "\\b");
        String stem = firstPart;
        if (stem.endsWith("logie")) stem = stem.substring(0, stem.length() - 5);
        else if (stem.endsWith("ie")) stem = stem.substring(0, stem.length() - 2);
        return Pattern.compile("\\b" + Pattern.quote(stem));
    }

    private static int countMatches(String text, Pattern pattern) {
        Matcher m = pattern.matcher(text);
        int count = 0;
        while (m.find()) count++;
        return count;
    }

    // ---------------------------------------------------------------- recommandation

    private static String findRecommendation(String text) {
        if (text == null) return null;
        String[] lines = text.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            String n = normalize(line);
            for (String start : RECOMMENDATION_STARTS) {
                if (n.startsWith(start)) {
                    String value = line;
                    int colon = line.indexOf(':');
                    if (colon >= 0) value = line.substring(colon + 1).strip();
                    if (value.isEmpty() && i + 1 < lines.length) value = lines[i + 1].strip();   // texte sur la ligne suivante
                    if (value.isEmpty()) return null;
                    return value.length() > 500 ? value.substring(0, 500) : value;
                }
            }
        }
        return null;
    }
}
