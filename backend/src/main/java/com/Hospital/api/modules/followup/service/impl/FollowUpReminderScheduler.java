package com.Hospital.api.modules.followup.service.impl;

import com.Hospital.api.modules.followup.service.IFollowUpReminderServices;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Once a day at 08:00 hospital time, reminds patients whose follow-up visit is today or tomorrow. */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true")
@RequiredArgsConstructor
public class FollowUpReminderScheduler {

    private final IFollowUpReminderServices followUpReminderServices;

    @Scheduled(cron = "0 0 8 * * *", zone = "Asia/Ho_Chi_Minh")
    public void sendFollowUpReminders() {
        int reminded = followUpReminderServices.sendDueReminders();
        log.info("Follow-up reminders sent: {}", reminded);
    }
}
