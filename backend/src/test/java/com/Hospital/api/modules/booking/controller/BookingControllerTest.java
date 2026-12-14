package com.Hospital.api.modules.booking.controller;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.booking.dto.request.BookingRequest;
import com.Hospital.api.modules.booking.service.IBookingServices;
import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import com.Hospital.api.modules.payment.service.IWalletServices;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingControllerTest {

    @Mock
    private IBookingServices bookingServices;
    @Mock
    private IPaymentServices paymentServices;
    @Mock
    private IWalletServices walletServices;

    @InjectMocks
    private BookingController bookingController;

    private BookingRequest request(PaymentMethod method, String pinCode) {
        return new BookingRequest(UUID.randomUUID(), List.of("a-1"), method, false, pinCode);
    }

    @Test
    @DisplayName("A wallet booking checks the PIN before the booking transaction is started")
    void walletBooking_checksPinBeforeBooking() {
        BookingRequest request = request(PaymentMethod.WALLET, "111111");
        when(walletServices.checkWalletCode("Bearer t", "111111")).thenReturn(true);

        bookingController.createBookingAndPayment(request, "Bearer t", new MockHttpServletRequest());

        InOrder order = inOrder(walletServices, bookingServices);
        order.verify(walletServices).checkWalletCode("Bearer t", "111111");
        order.verify(bookingServices).createBookingAndPayment("Bearer t", request, null);
    }

    @Test
    @DisplayName("A wallet booking with a wrong PIN is rejected without starting the booking")
    void walletBooking_wrongPin() {
        when(walletServices.checkWalletCode("Bearer t", "000000")).thenReturn(false);

        assertThatThrownBy(() -> bookingController.createBookingAndPayment(
                request(PaymentMethod.WALLET, "000000"), "Bearer t", new MockHttpServletRequest()))
                .isInstanceOf(BadRequestException.class).hasMessage("Invalid pin code");
        verify(bookingServices, never()).createBookingAndPayment(any(), any(), any());
    }

    @Test
    @DisplayName("A wallet booking without a PIN is rejected without checking the wallet or booking")
    void walletBooking_noPin() {
        assertThatThrownBy(() -> bookingController.createBookingAndPayment(
                request(PaymentMethod.WALLET, ""), "Bearer t", new MockHttpServletRequest()))
                .isInstanceOf(BadRequestException.class).hasMessage("Pin code is required");
        verify(walletServices, never()).checkWalletCode(anyString(), any());
        verify(bookingServices, never()).createBookingAndPayment(any(), any(), any());
    }

    @Test
    @DisplayName("A VNPay booking does not check a wallet PIN")
    void vnpayBooking_skipsPinCheck() {
        BookingRequest request = request(PaymentMethod.VNPAY, null);

        bookingController.createBookingAndPayment(request, "Bearer t", new MockHttpServletRequest());

        verify(walletServices, never()).checkWalletCode(anyString(), any());
        verify(bookingServices).createBookingAndPayment("Bearer t", request, null);
    }

    @Test
    @DisplayName("The VNPay IPN returns the RspCode body from the service")
    void vnPayIpn_returnsServiceBody() {
        java.util.Map<String, String> params = java.util.Map.of("vnp_ResponseCode", "00");
        when(paymentServices.handleVNPayIpn(params))
                .thenReturn(java.util.Map.of("RspCode", "00", "Message", "Confirm Success"));

        assertThat(bookingController.callBackVNPayIpn(params)).containsEntry("RspCode", "00");
    }

    @Test
    @DisplayName("An unexpected error in the VNPay IPN answers 99 so that VNPay retries")
    void vnPayIpn_unknownError() {
        when(paymentServices.handleVNPayIpn(any())).thenThrow(new IllegalStateException("db down"));

        assertThat(bookingController.callBackVNPayIpn(java.util.Map.of()))
                .containsEntry("RspCode", "99");
    }
}
