package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DashboardServiceTest {

    @Test
    void trendIsThePercentageChangeBetweenYesterdayAndToday() {
        assertEquals(50, DashboardService.trendPercent(3, 2));
        assertEquals(-75, DashboardService.trendPercent(1, 4));
        assertEquals(0, DashboardService.trendPercent(2, 2));
    }

    @Test
    void trendIsUnknownWhenYesterdayHadNoRequest() {
        assertNull(DashboardService.trendPercent(5, 0));
    }
}
