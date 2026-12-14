package com.medipriority.dao;

import com.medipriority.entity.AuditLog;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class AuditLogDAO {

    @PersistenceContext(unitName = "medipriorityPU")//give me the db tool
    //unitName=... : which database configuration to use
    private EntityManager em;// the one who handles(read/write) the db using java objt: JPA tool

    public void save(AuditLog log) {
        em.persist(log);// insert a new row into audit_logs
    }
}
