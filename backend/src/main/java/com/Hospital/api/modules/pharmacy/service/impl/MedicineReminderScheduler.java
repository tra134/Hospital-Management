package com.Hospital.api.modules.pharmacy.service.impl;

import com.Hospital.api.modules.pharmacy.service.IMedicineReminderServices;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true")
@RequiredArgsConstructor
public class MedicineReminderScheduler {

    private final IMedicineReminderServices medicineReminderServices;

    @Scheduled(initialDelay = 300000, fixedDelay = 300000)
    public void sendMedicineReminders() {
        medicineReminderServices.checkAndSendMedicineReminder();
    }
}
