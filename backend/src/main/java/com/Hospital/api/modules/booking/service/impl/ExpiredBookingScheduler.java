package com.Hospital.api.modules.booking.service.impl;

import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.organization.service.IRoomServices;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true")
@RequiredArgsConstructor
public class ExpiredBookingScheduler {

    private final BookingRepository bookingRepository;
    private final IRoomServices roomServices;

    @Scheduled(cron = "0 0 0 * * ?", zone = "Asia/Ho_Chi_Minh")
    @Transactional
    public void cancelExpiredBookings() {
        List<Booking> expired = bookingRepository.findExpiredBookings(LocalDate.now(DateCommon.ZONE));
        for (Booking booking : expired) {
            booking.setCancelled(true);
        }
        bookingRepository.saveAll(expired);
        roomServices.resetLaboratoryRoom();
    }
}
