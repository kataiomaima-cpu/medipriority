package com.medipriority.service;

import com.medipriority.dao.QueueDAO;
import com.medipriority.entity.PriorityAssessment;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Module C : la FILE D'ATTENTE.
 *
 * Règle de tri (définie une seule fois, ici) :
 *   1) priorité validée : URGENT, puis HIGH, puis MEDIUM, puis LOW
 *   2) à priorité égale : la demande la plus ancienne d'abord
 *
 * Sécurité : on ne lit que les priorités VALIDÉES par un professionnel (PriorityAssessment actif),
 * jamais une donnée de l'IA (AIAnalysis).
 */
@Stateless
public class QueueService {

    @EJB private QueueDAO dao;
    //lire les priorités actives 
    public List<PriorityAssessment> getQueue() {
        return sort(dao.findWaiting());
    }

    /** Méthode "pure" (sans base de données) : facile à tester. */
    public static List<PriorityAssessment> sort(List<PriorityAssessment> list) {
        List<PriorityAssessment> sorted = new ArrayList<>(list);
        
        sorted.sort(Comparator
                .comparing((PriorityAssessment a) -> a.getLevel(), Comparator.reverseOrder())   // URGENT en premier
                .thenComparing(a -> a.getRequest().getCreatedAt()));                             // puis le plus ancien
        return sorted;
    }
}
