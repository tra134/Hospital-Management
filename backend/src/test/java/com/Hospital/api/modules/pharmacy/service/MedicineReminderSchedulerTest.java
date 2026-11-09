package com.Hospital.api.modules.pharmacy.service;

import com.Hospital.api.modules.pharmacy.service.impl.MedicineReminderScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MedicineReminderSchedulerTest {

    @Mock
    private IMedicineReminderServices medicineReminderServices;

    @Test
    void delegatesOnce() {
        new MedicineReminderScheduler(medicineReminderServices).sendMedicineReminders();

        verify(medicineReminderServices).checkAndSendMedicineReminder();
    }

    @Test
    void conditionalOnSchedulingProperty() {
        ConditionalOnProperty c = MedicineReminderScheduler.class.getAnnotation(ConditionalOnProperty.class);
        assertNotNull(c);
        assertEquals("app.scheduling.enabled", c.name()[0]);
        assertEquals("true", c.havingValue());
    }
}
