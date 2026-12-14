package com.medipriority.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "priority_assessments")
public class PriorityAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)// auto generate the id using AUTO INCREMENT
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "request_id")
    private AppointmentRequest request;

    @ManyToOne(optional = false)
    @JoinColumn(name = "professional_user_id")
    private User professional;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority_level", nullable = false)
    private PriorityLevel level;

    @Column(nullable = false, length = 2000)
    private String justification;

    @Column(nullable = false, updatable = false)
    private LocalDateTime assessedAt;

    private boolean active = true;

    @PrePersist
    void onCreate() {
        if (assessedAt == null) assessedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public AppointmentRequest getRequest() { return request; }
    public void setRequest(AppointmentRequest request) { this.request = request; }
    public User getProfessional() { return professional; }
    public void setProfessional(User professional) { this.professional = professional; }
    public PriorityLevel getLevel() { return level; }
    public void setLevel(PriorityLevel level) { this.level = level; }
    public String getJustification() { return justification; }
    public void setJustification(String justification) { this.justification = justification; }
    public LocalDateTime getAssessedAt() { return assessedAt; }
    public void setAssessedAt(LocalDateTime assessedAt) { this.assessedAt = assessedAt; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
