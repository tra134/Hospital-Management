package com.Hospital.api.modules.booking.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.booking.dto.request.BookingRequest;
import com.Hospital.api.modules.booking.service.IBookingServices;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/booking")
public class BookingController {
    private final IBookingServices bookingServices;
    private final IPaymentServices paymentServices;

    public BookingController(IBookingServices bookingServices, IPaymentServices paymentServices) {
        this.bookingServices = bookingServices;
        this.paymentServices = paymentServices;
    }

    @PostMapping
    public ResponseEntity<?> createBookingAndPayment(
            @RequestBody @Valid BookingRequest bookingRequest,
            @RequestHeader(name = "Authorization") String token,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create booking and payment successfully",
                bookingServices.createBookingAndPayment(token, bookingRequest, request.getHeader("origin"))));
    }

    /** VNPay sends the browser back here after paying; this is a public endpoint. */
    @GetMapping("/callback/vnPay")
    public void callBackVNPay(
            @RequestParam(required = false) Map<String, String> params,
            HttpServletResponse response
    ) throws IOException {
        String url = paymentServices.checkVNPayBookingCallback(params);
        response.sendRedirect(url);
    }

    /** MoMo notifies the server here after paying; this is a public endpoint. */
    @PostMapping("/callback/momo")
    public ResponseEntity<?> callBackMomo(@RequestBody Map<String, String> params) throws IOException {
        if (paymentServices.checkMomoBookingCallback(params)) {
            return ResponseEntity.status(204).body(null);
        }
        return ResponseEntity.status(400).body(null);
    }

    @GetMapping
    public ResponseEntity<?> getBookings(@RequestHeader(name = "Authorization") String token) {
        return ResponseEntity.ok(GeneralResponse.ok("Get booking successfully", bookingServices.getBookings(token)));
    }

    @GetMapping("/by-profile")
    public ResponseEntity<?> getBookingsByProfile(
            @RequestHeader(name = "Authorization") String token,
            @RequestParam(name = "patientProfileId") UUID patientProfileId,
            @RequestParam(name = "page", required = false, defaultValue = "0") int page,
            @RequestParam(name = "limit", required = false, defaultValue = "5") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get booking successfully",
                bookingServices.getBookingsByProfile(token, patientProfileId, page, limit)));
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<?> getBooking(
            @RequestHeader(name = "Authorization") String token,
            @PathVariable("bookingId") UUID bookingId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok("Get booking successfully", bookingServices.getBooking(token, bookingId)));
    }
}
