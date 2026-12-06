package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import com.medipriority.dao.QueueDAO;
import com.medipriority.entity.*;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QueueServiceTest {

    @Mock QueueDAO dao;
    @InjectMocks QueueService service;

    private PriorityAssessment assessment(PriorityLevel level, int daysAgo) {
        AppointmentRequest request = new AppointmentRequest();
        request.setCreatedAt(LocalDateTime.now().minusDays(daysAgo));
        PriorityAssessment a = new PriorityAssessment();
        a.setRequest(request);
        a.setLevel(level);
        return a;
    }

    @Test
    void urgentComesFirstThenOldestFirst() {
        PriorityAssessment lowOld = assessment(PriorityLevel.LOW, 10);
        PriorityAssessment highRecent = assessment(PriorityLevel.HIGH, 1);
        PriorityAssessment highOld = assessment(PriorityLevel.HIGH, 5);
        PriorityAssessment urgent = assessment(PriorityLevel.URGENT, 0);
        PriorityAssessment medium = assessment(PriorityLevel.MEDIUM, 3);

        List<PriorityAssessment> sorted = QueueService.sort(List.of(lowOld, highRecent, medium, highOld, urgent));

        assertEquals(List.of(urgent, highOld, highRecent, medium, lowOld), sorted);
    }

    @Test
    void getQueueReturnsTheSortedValidatedAssessments() {
        PriorityAssessment low = assessment(PriorityLevel.LOW, 2);
        PriorityAssessment urgent = assessment(PriorityLevel.URGENT, 1);
        when(dao.findWaiting()).thenReturn(List.of(low, urgent));

        assertEquals(List.of(urgent, low), service.getQueue());
    }
}
