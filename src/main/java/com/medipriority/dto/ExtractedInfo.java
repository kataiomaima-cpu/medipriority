package com.medipriority.dto;

import java.time.LocalDate;

/** Stable structure returned by every document analysis service (mock or real). */
public record ExtractedInfo(
        boolean readable,
        String documentType,
        LocalDate documentDate,
        String mentionedSpecialty,
        String writtenRecommendation,
        String uncertainInfo) {

    public static ExtractedInfo failed(String reason) {
        return new ExtractedInfo(false, null, null, null, null, reason);
    }
}
