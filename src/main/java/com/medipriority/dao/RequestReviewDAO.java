package com.medipriority.dao;

import com.medipriority.entity.*;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

/** Read access used by the professional space (Module B). */
@Stateless
public class RequestReviewDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public AppointmentRequest findRequest(Long id) {
        return em.find(AppointmentRequest.class, id);
    }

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
