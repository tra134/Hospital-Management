package com.Hospital.api.modules.examination.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class MedicalExaminationRepositoryTest {

    private static String query(String methodName) {
        Method method = Arrays.stream(MedicalExaminationRepository.class.getMethods())
                .filter(m -> m.getName().equals(methodName))
                .findFirst()
                .orElseThrow();
        return method.getAnnotation(Query.class).value();
    }

    @Test
    @DisplayName("The doctor's waiting list comes out by schedule date, then queue number")
    void waitingQueue_orderedByQueueNumber() {
        assertThat(query("findWaitingAndAnotherScheduleExamRecord"))
                .endsWith("ORDER BY m.doctorSchedule.date, b.queueNumber");
    }

    @Test
    @DisplayName("The doctor's processing list comes out by queue number")
    void processingQueue_orderedByQueueNumber() {
        assertThat(query("findProcessingExamRecord")).endsWith("ORDER BY b.queueNumber");
    }
}
