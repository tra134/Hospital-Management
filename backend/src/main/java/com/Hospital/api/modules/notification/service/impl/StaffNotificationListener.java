package com.Hospital.api.modules.notification.service.impl;

import com.Hospital.api.modules.notification.event.StaffNotificationEvent;
import com.Hospital.api.modules.notification.service.IStaffNotificationServices;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Stores staff notifications after the publishing transaction commits, in the background, so a
 * failed notification never rolls back or slows the clinical action. Without a transaction the
 * event is handled straight away.
 */
@Slf4j
@Component
public class StaffNotificationListener {
    private final IStaffNotificationServices staffNotificationServices;

    public StaffNotificationListener(IStaffNotificationServices staffNotificationServices) {
        this.staffNotificationServices = staffNotificationServices;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onStaffNotification(StaffNotificationEvent event) {
        try {
            staffNotificationServices.deliver(event);
        } catch (Exception e) {
            log.error("Failed to deliver staff notification {}", event.type(), e);
        }
    }
}
