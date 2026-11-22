package com.medipriority.entity;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "ai_analyses")
public class AIAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "document_id")
    private MedicalDocument document;

    private String documentType;

    private LocalDate documentDate;

    private String mentionedSpecialty;

    @Column(length = 1000)
    private String writtenRecommendation;

    @Column(length = 1000)
    private String uncertainInfo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnalysisStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReviewState reviewState = ReviewState.PENDING;

    private boolean correctedByProfessional = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    /** True when a human must check the document (analysis failed or something is uncertain). */
    public boolean isManualReviewRequired() {
        return status == AnalysisStatus.FAILED
            || (uncertainInfo != null && !uncertainInfo.isBlank());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public MedicalDocument getDocument() { return document; }
    public void setDocument(MedicalDocument document) { this.document = document; }
    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }
    public LocalDate getDocumentDate() { return documentDate; }
    public void setDocumentDate(LocalDate documentDate) { this.documentDate = documentDate; }
    public String getMentionedSpecialty() { return mentionedSpecialty; }
    public void setMentionedSpecialty(String mentionedSpecialty) { this.mentionedSpecialty = mentionedSpecialty; }
    public String getWrittenRecommendation() { return writtenRecommendation; }
    public void setWrittenRecommendation(String writtenRecommendation) { this.writtenRecommendation = writtenRecommendation; }
    public String getUncertainInfo() { return uncertainInfo; }
    public void setUncertainInfo(String uncertainInfo) { this.uncertainInfo = uncertainInfo; }
    public AnalysisStatus getStatus() { return status; }
    public void setStatus(AnalysisStatus status) { this.status = status; }
    public ReviewState getReviewState() { return reviewState; }
    public void setReviewState(ReviewState reviewState) { this.reviewState = reviewState; }
    public boolean isCorrectedByProfessional() { return correctedByProfessional; }
    public void setCorrectedByProfessional(boolean correctedByProfessional) { this.correctedByProfessional = correctedByProfessional; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
