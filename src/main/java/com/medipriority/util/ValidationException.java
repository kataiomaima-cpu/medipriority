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
        super(errors.isEmpty() ? "Données invalides." : errors.values().iterator().next());//Récupère le premier message selon l'ordre d'itération
        this.errors = new LinkedHashMap<>(errors); //hashmap stocker les map
    }//linkedhashmap conserve l'ordre d'iteration 

    public Map<String, String> getErrors() {
        return errors;
    }
} //Permet au contrôleur de récupérer toutes les erreurs afin de les transmettre à la JSP
