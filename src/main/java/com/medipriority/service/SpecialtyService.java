package com.medipriority.service;

import com.medipriority.dao.SlotDAO;
import com.medipriority.dao.SpecialtyDAO;
import com.medipriority.dto.SpecialtyRow;
import com.medipriority.entity.Slot;
import com.medipriority.entity.Specialty;
import com.medipriority.util.BusinessRuleException;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Module C : règles des spécialités / services médicaux.
 * Le Service vérifie les règles puis appelle le DAO. Les erreurs sont des BusinessRuleException
 * (message en français affiché tel quel à l'administrateur).
 */
@Stateless
public class SpecialtyService {

    @EJB private AdminGuard guard;
    @EJB private SpecialtyDAO dao;
    @EJB private SlotDAO slotDao;

    public List<Specialty> list() { return dao.findAll(); }

    /** Lignes de la page : chaque spécialité avec son nombre de créneaux à venir (0 créneau = « Inactive »). */
    public List<SpecialtyRow> rows() {
        LocalDateTime now = LocalDateTime.now();
        Map<Long, long[]> counts = new HashMap<>();          // id -> {créneaux à venir, dont libres}
        for (Slot s : slotDao.findAll()) {
            if (s.getSlotStart().isBefore(now)) continue;
            long[] c = counts.computeIfAbsent(s.getSpecialty().getId(), k -> new long[2]);
            c[0]++;
            if (s.isAvailable()) c[1]++;
        }
        List<SpecialtyRow> rows = new ArrayList<>();
        for (Specialty s : dao.findAll()) {
            long[] c = counts.getOrDefault(s.getId(), new long[2]);
            rows.add(new SpecialtyRow(s, c[0], c[1]));
        }
        return rows;
    }

    /** Professionnels de chaque spécialité, en un texte : « Dr. A » ou « Dr. A +2 ». */
    public Map<Long, String> professionalLabels() {
        Map<Long, String> labels = new HashMap<>();
        for (Map.Entry<Long, List<String>> e : dao.professionalNames().entrySet()) {
            List<String> names = e.getValue();
            labels.put(e.getKey(), names.get(0) + (names.size() > 1 ? " +" + (names.size() - 1) : ""));
        }
        return labels;
    }

    public Specialty get(Long id) { return id == null ? null : dao.find(id); }

    /** id == null : ajout. id != null : modification. */
    public void save(Long adminUserId, Long id, String name, String description) {
        guard.requireAdmin(adminUserId);
        //Nom non vide
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Le nom de la spécialité est obligatoire.");
        }
        name = name.trim();
        //On verifie si le nom de specialité existe deja
        Specialty sameName = dao.findByName(name);
        if (sameName != null && !sameName.getId().equals(id)) {
            throw new BusinessRuleException("Une spécialité nommée « " + name + " » existe déjà.");
        }
        
        Specialty specialty;
        //Si spécialité n existe pas on l a crée
        if (id == null) {
            specialty = new Specialty();
        } else {
            // On modifie specialité existante
            specialty = dao.find(id);
            // si specialité n existe pas 
            if (specialty == null) throw new BusinessRuleException("Spécialité introuvable.");
        }
        specialty.setName(name);
        specialty.setDescription(description == null ? "" : description.trim());
        dao.save(specialty);
    }

    public void delete(Long adminUserId, Long id) {
        guard.requireAdmin(adminUserId);
        Specialty specialty = id == null ? null : dao.find(id);
        if (specialty == null) throw new BusinessRuleException("Spécialité introuvable.");
        if (dao.countSlots(id) > 0 || dao.countRequests(id) > 0) {
            throw new BusinessRuleException("Impossible de supprimer : des créneaux ou des demandes utilisent cette spécialité.");
        }
        dao.delete(specialty);
    }
}
