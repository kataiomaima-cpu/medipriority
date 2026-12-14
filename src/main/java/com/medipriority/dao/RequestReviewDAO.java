package com.medipriority.dao;

import java.util.List;

import com.medipriority.entity.AppointmentRequest;
import com.medipriority.entity.MedicalDocument;
import com.medipriority.entity.RequestStatus;
import com.medipriority.entity.User;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Read access used by the professional space (Module B). */
/*!!!!!! the current version doesn't fully use all of them since I made so many changes
I only use findUserById which is used by (ProfessionalGuard) */
@Stateless
public class RequestReviewDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public AppointmentRequest findRequest(Long id) {
        return em.find(AppointmentRequest.class, id);
    }

    //the only one used for now
    public User findUserById(Long id) {
        return em.find(User.class, id);
    }

    public List<AppointmentRequest> findPendingReview() {
        return em.createQuery(
                "SELECT r FROM AppointmentRequest r WHERE r.status IN (:s1, :s2) ORDER BY r.createdAt",
                AppointmentRequest.class)
            .setParameter("s1", RequestStatus.SUBMITTED)
            .setParameter("s2", RequestStatus.UNDER_REVIEW)
            .getResultList();
    }

    public List<MedicalDocument> findDocuments(Long requestId) {
        return em.createQuery(
                "SELECT d FROM MedicalDocument d WHERE d.request.id = :id ORDER BY d.uploadedAt",
                MedicalDocument.class)
            .setParameter("id", requestId)
            .getResultList();
    }
}
