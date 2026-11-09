package com.Hospital.api.modules.booking.service;

import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.booking.service.impl.ExpiredBookingScheduler;
import com.Hospital.api.modules.organization.service.IRoomServices;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpiredBookingSchedulerTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private IRoomServices roomServices;

    @Test
    void cancelsSavesAndResetsRoom() {
        ExpiredBookingScheduler scheduler = new ExpiredBookingScheduler(bookingRepository, roomServices);
        Booking a = new Booking();
        Booking b = new Booking();
        List<Booking> expired = List.of(a, b);
        when(bookingRepository.findExpiredBookings(any(LocalDate.class))).thenReturn(expired);

        scheduler.cancelExpiredBookings();

        assertTrue(a.isCancelled());
        assertTrue(b.isCancelled());
        InOrder order = inOrder(bookingRepository, roomServices);
        order.verify(bookingRepository).saveAll(expired);
        order.verify(roomServices).resetLaboratoryRoom();
    }

    @Test
    void queryUsesVietnamToday() {
        ExpiredBookingScheduler scheduler = new ExpiredBookingScheduler(bookingRepository, roomServices);
        when(bookingRepository.findExpiredBookings(any(LocalDate.class))).thenReturn(List.of());

        LocalDate before = LocalDate.now(DateCommon.ZONE);
        scheduler.cancelExpiredBookings();
        LocalDate after = LocalDate.now(DateCommon.ZONE);

        org.mockito.ArgumentCaptor<LocalDate> captor = org.mockito.ArgumentCaptor.forClass(LocalDate.class);
        verify(bookingRepository).findExpiredBookings(captor.capture());
        assertTrue(!captor.getValue().isBefore(before) && !captor.getValue().isAfter(after));
    }

    @Test
    void conditionalOnSchedulingProperty() {
        ConditionalOnProperty c = ExpiredBookingScheduler.class.getAnnotation(ConditionalOnProperty.class);
        assertNotNull(c);
        assertEquals("app.scheduling.enabled", c.name()[0]);
        assertEquals("true", c.havingValue());
    }
}
