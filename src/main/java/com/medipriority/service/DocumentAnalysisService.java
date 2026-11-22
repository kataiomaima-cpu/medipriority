package com.medipriority.service;

import com.medipriority.dto.ExtractedInfo;
import com.medipriority.entity.MedicalDocument;

/**
 * Contract of the document analysis. Today: MockDocumentAnalysisService.
 * Later a real AI implementation can replace it without touching the rest of the code.
 * The analysis only EXTRACTS information. It never decides a priority.
 */
public interface DocumentAnalysisService {
    ExtractedInfo analyze(MedicalDocument document);
}
