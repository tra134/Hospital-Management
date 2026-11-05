package com.Hospital.api.modules.booking.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.booking.dto.request.NurseCreateBookingRequest;
import com.Hospital.api.modules.booking.service.IBookingServices;
import com.Hospital.api.modules.examination.service.IMedicalExamServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/nurse/bookings")
@PreAuthorize("hasRole('NURSE') or hasRole('HEAD_NURSE')")
public class NurseBookingController {
    private final IBookingServices bookingServices;
    private final IMedicalExamServices medicalExamServices;

    public NurseBookingController(IBookingServices bookingServices, IMedicalExamServices medicalExamServices) {
        this.bookingServices = bookingServices;
        this.medicalExamServices = medicalExamServices;
    }

    @GetMapping("/check-booking")
    public ResponseEntity<?> checkBooking(
            @RequestParam(name = "bookingCode") String bookingCode,
            @RequestParam(name = "roomId") int roomId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Check booking successfully",
                bookingServices.checkBooking(bookingCode, roomId)));
    }

    @GetMapping("/check-patient-code")
    public ResponseEntity<?> checkPatientCode(
            @RequestParam(name = "identityNumber") String identityNumber
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Check patient code successfully",
                bookingServices.checkPatientCode(identityNumber)));
    }

    @PostMapping
    public ResponseEntity<?> createBookingAndMedicalExamRecord(
            @RequestBody @Valid NurseCreateBookingRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create booking and payment successfully",
                medicalExamServices.counterNurseCreateBookingAndMedicalRecord(request)));
    }
}
