package com.medipriority.util;

import java.text.Normalizer;

/**
 * Couleur et icône d'une spécialité, choisies d'après son nom (rien n'est stocké en base).
 * Une spécialité inconnue reçoit une couleur de la palette (toujours la même pour le même nom).
 */
public class SpecialtyStyle {

    private static final String[] PALETTE = {"#ef4444", "#f59e0b", "#8b5cf6", "#10b981", "#2563eb", "#0d9488", "#ec4899"};

    /** Couleur du petit point (ex : #ef4444). */
    public static String color(String name) {
        String n = normalize(name);
        if (n.contains("cardio")) return "#ef4444";
        if (n.contains("dermat")) return "#f59e0b";
        if (n.contains("neuro")) return "#8b5cf6";
        if (n.contains("ortho")) return "#ef4444";
        if (n.contains("pediat")) return "#10b981";
        if (n.contains("radio")) return "#0ea5e9";
        return PALETTE[Math.floorMod(n.hashCode(), PALETTE.length)];
    }

    /** Identifiant de l'icône dans le sprite SVG de _header.jsp (symbol id="i-heart", ...). */
    public static String icon(String name) {
        String n = normalize(name);
        if (n.contains("cardio")) return "heart";
        if (n.contains("dermat")) return "pulse";
        if (n.contains("neuro")) return "stethoscope";
        if (n.contains("ortho")) return "pin";
        if (n.contains("pediat")) return "shield";
        if (n.contains("radio")) return "zap";
        return "plus-square";
    }

    private static String normalize(String name) {
        if (name == null) return "";
        return Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }
}
