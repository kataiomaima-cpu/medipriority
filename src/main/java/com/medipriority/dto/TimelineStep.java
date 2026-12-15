package com.medipriority.dto;

/**
 * Une étape de la ligne de suivi d'une demande.
 * state : "done" (étape atteinte), "current" (en cours) ou "todo" (pas encore atteinte).
 */
public class TimelineStep {

    private final String label;
    private final String state;

    public TimelineStep(String label, String state) {
        this.label = label;//non de etzpe
        this.state = state;//etat de l'etape
    }

    public String getLabel() { return label; }
    public String getState() { return state; }
}
