package com.Hospital.api.modules.booking.service;

import com.Hospital.api.modules.booking.dto.request.BookingRequest;
import com.Hospital.api.modules.booking.dto.request.NurseCreateBookingRequest;
import com.Hospital.api.modules.booking.dto.response.AccountBookingResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalRecordItemResponse;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.booking.dto.response.NurseBookingItemResponse;
import com.Hospital.api.modules.booking.entity.Booking;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IBookingServices {

    PaymentResponse createBookingAndPayment(String token,
                                            BookingRequest request,
                                            String origin);

    List<AccountBookingResponse> getBookings(String token);

    PaginationResponse<AccountBookingResponse> getBookingsByProfile(
            String token,
            UUID patientProfileId,
            int page,
            int limit
    );

    MedicalRecordItemResponse getBooking(String token,
                                         UUID bookingId);

    NurseBookingItemResponse checkBooking(String bookingCode,
                                          int roomId);

    Booking bookingIsValid(String bookingCode,
                           int roomId);

    Map<String, String> checkPatientCode(String identityNumber);

    Booking counterNurseCreateBooking(NurseCreateBookingRequest request);
}