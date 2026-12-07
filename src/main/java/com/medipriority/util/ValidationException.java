package com.medipriority.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Erreur de validation d'un formulaire : un message par champ (clé = nom du champ, valeur = message en français).
 * Elle hérite de BusinessRuleException : la transaction est donc annulée, comme pour les autres règles métier.
 * La JSP affiche chaque message sous le champ concerné.
 */
public class ValidationException extends BusinessRuleException {

    private final Map<String, String> errors;

    public ValidationException(Map<String, String> errors) {
        super(errors.isEmpty() ? "Données invalides." : errors.values().iterator().next());
        this.errors = new LinkedHashMap<>(errors);
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
