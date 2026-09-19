package com.Hospital.api.services;

import com.Hospital.api.dto.request.BookingRequest;
import com.Hospital.api.dto.request.nurse.NurseCreateBookingRequest;
import com.Hospital.api.dto.response.AccountBookingResponse;
import com.Hospital.api.dto.response.MedicalRecordItemResponse;
import com.Hospital.api.dto.response.PaginationResponse;
import com.Hospital.api.dto.response.PaymentResponse;
import com.Hospital.api.dto.response.nurse.NurseBookingItemResponse;
import com.Hospital.api.entity.Booking;

import java.text.ParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IBookingServices {

    PaymentResponse createBookingAndPayment(String token,
                                            BookingRequest request,
                                            String origin);

    List<AccountBookingResponse> getBookings(String token);

    PaginationResponse<MedicalRecordItemResponse> getBookingsByProfile(
            String token,
            UUID patientProfileId,
            int page,
            int limit
    );

    MedicalRecordItemResponse getBooking(String token,
                                         UUID bookingId);

    // TODO: confirm where ParseException actually originates internally —
    // no date-string parameter is visible here, so this checked exception
    // is leaking an implementation detail. Likely candidate: manual
    // SimpleDateFormat parsing somewhere in the implementation.
    NurseBookingItemResponse checkBooking(String bookingCode,
                                          int roomId) throws ParseException;

    Booking bookingIsValid(String bookingCode,
                           int roomId) throws ParseException;

    Map<String, String> checkPatientCode(String identityNumber);

    Booking counterNurseCreateBooking(NurseCreateBookingRequest request) throws ParseException;
}