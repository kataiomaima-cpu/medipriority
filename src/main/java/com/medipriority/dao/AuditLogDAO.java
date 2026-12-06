package com.medipriority.dao;

import com.medipriority.entity.AuditLog;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class AuditLogDAO {

    @PersistenceContext(unitName = "medipriorityPU")
    private EntityManager em;

    public void save(AuditLog log) {
        em.persist(log);
    }
}
