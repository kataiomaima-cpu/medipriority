package com.medipriority.dao;

import com.medipriority.entity.MedicalDocument;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

/** Module A : accès aux documents médicaux (les fichiers eux-mêmes sont sur le disque, ici on ne gère que la base). */
@Stateless
public class MedicalDocumentDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public void save(MedicalDocument document) {
        em.persist(document);
    }

    public MedicalDocument find(Long id) {
        return id == null ? null : em.find(MedicalDocument.class, id);
    }

    /** Le document, uniquement s'il appartient à une demande de ce patient. Sinon null. */
    public MedicalDocument findByIdAndPatient(Long documentId, Long patientId) {
        List<MedicalDocument> list = em.createQuery(
                "SELECT d FROM MedicalDocument d WHERE d.id = :id AND d.request.patient.id = :patientId",
                MedicalDocument.class)
            .setParameter("id", documentId)
            .setParameter("patientId", patientId)
            .setMaxResults(1)
            .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    public List<MedicalDocument> findByRequest(Long requestId) {
        return em.createQuery(
                "SELECT d FROM MedicalDocument d WHERE d.request.id = :id ORDER BY d.uploadedAt, d.id",
                MedicalDocument.class)
            .setParameter("id", requestId)
            .getResultList();
    }
}
