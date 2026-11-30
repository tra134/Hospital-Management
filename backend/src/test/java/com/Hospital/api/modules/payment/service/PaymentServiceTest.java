package com.Hospital.api.modules.payment.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.booking.dto.request.BookingRequest;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.examination.repository.MedicalTestRepository;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.inpatient.service.IDischargeServices;
import com.Hospital.api.modules.inpatient.service.ITreatmentMedicineServices;
import com.Hospital.api.modules.payment.config.MomoConfig;
import com.Hospital.api.modules.payment.config.VNPayConfig;
import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.dto.request.PayMedicalTestRequest;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.payment.entity.PaymentEvent;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.event.DischargePaidEvent;
import com.Hospital.api.modules.payment.repository.PaymentEventRepository;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.payment.service.impl.PaymentServicesImpl;
import com.Hospital.api.modules.schedule.entity.TimeSlot;
import com.Hospital.api.modules.schedule.repository.TimeSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private MomoConfig momoConfig;
    @Mock
    private IWalletServices walletServices;
    @Mock
    private IAccountServices accountServices;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private TimeSlotRepository timeSlotRepository;
    @Mock
    private MedicalTestRepository medicalTestRepository;
    @Mock
    private HospitalAdmissionRepository hospitalAdmissionRepository;
    @Mock
    private IDischargeServices dischargeServices;
    @Mock
    private ITreatmentMedicineServices treatmentMedicineServices;
    @Mock
    private PaymentEventRepository paymentEventRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PaymentServicesImpl service;
    private Account account;
    private Transaction transaction;

    @BeforeEach
    void setUp() {
        service = new PaymentServicesImpl(momoConfig, walletServices, accountServices, transactionRepository,
                bookingRepository, timeSlotRepository, medicalTestRepository, hospitalAdmissionRepository,
                dischargeServices, treatmentMedicineServices, paymentEventRepository, eventPublisher);
        ReflectionTestUtils.setField(service, "callbackUrl", "http://localhost:8080");
        ReflectionTestUtils.setField(service, "expireMinutes", 15L);
        ReflectionTestUtils.setField(service, "frontendUrl", "http://localhost:8081");

        account = new Account();
        account.setWalletLocked(false);
        account.setWalletPin("hash");
        account.setBalance(new BigDecimal("100000"));
        transaction = new Transaction();
        transaction.setTransactionId(UUID.randomUUID());
        transaction.setAccount(account);
        transaction.setAmount(new BigDecimal("60000"));
        transaction.setPaymentType(PaymentType.MEDICAL_TEST);
    }

    @Test
    @DisplayName("Paying by wallet without a PIN is rejected")
    void wallet_noPin() {
        assertThatThrownBy(() -> service.paymentWithWallet(transaction, ""))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Paying by wallet with a wrong PIN is rejected")
    void wallet_wrongPin() {
        when(walletServices.checkWalletCode(account, "111111")).thenReturn(false);

        assertThatThrownBy(() -> service.paymentWithWallet(transaction, "111111"))
                .isInstanceOf(BadRequestException.class);
        assertThat(account.getBalance()).isEqualByComparingTo("100000");
    }

    @Test
    @DisplayName("Paying by wallet with too little balance is rejected")
    void wallet_notEnoughBalance() {
        account.setBalance(new BigDecimal("1000"));
        when(walletServices.checkWalletCode(account, "111111")).thenReturn(true);

        assertThatThrownBy(() -> service.paymentWithWallet(transaction, "111111"))
                .isInstanceOf(BadRequestException.class);
        assertThat(account.getBalance()).isEqualByComparingTo("1000");
    }

    @Test
    @DisplayName("A successful wallet payment deducts the amount and marks the transaction paid")
    void wallet_success() {
        when(walletServices.checkWalletCode(account, "111111")).thenReturn(true);

        assertThat(service.paymentWithWallet(transaction, "111111")).isTrue();

        assertThat(account.getBalance()).isEqualByComparingTo("40000");
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(transaction.getPaymentMethod()).isEqualTo("WALLET");
    }

    private BookingRequest walletBooking() {
        return new BookingRequest(UUID.randomUUID(), List.of("1-x"), PaymentMethod.WALLET, false, "111111");
    }

    @Test
    @DisplayName("A wallet booking is charged without a second PIN check, as the booking checked it before locking")
    void bookingWallet_chargesWithoutCheckingPinAgain() {
        TimeSlot slot = slot(10, 2, 5);
        Booking booking = pendingBooking(slot, null);
        transaction.setFee(BigDecimal.ZERO);
        when(timeSlotRepository.findByIdForUpdate(slot.getTimeSlotId())).thenReturn(Optional.of(slot));

        PaymentResponse response = service.createBookingPaymentUrl(transaction, walletBooking());

        assertThat(response).isEqualTo(PaymentResponse.wallet(true));
        verify(walletServices, never()).checkWalletCode(any(Account.class), any());
        assertThat(account.getBalance()).isEqualByComparingTo("40000");
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(booking.isDeleted()).isFalse();
        assertThat(slot.getCurrentSlot()).isEqualTo(3);
    }

    @Test
    @DisplayName("A wallet booking with too little balance is rejected without charging or confirming")
    void bookingWallet_notEnoughBalance() {
        account.setBalance(new BigDecimal("1000"));
        Booking booking = pendingBooking(slot(10, 2, 5), null);

        assertThatThrownBy(() -> service.createBookingPaymentUrl(transaction, walletBooking()))
                .isInstanceOf(BadRequestException.class).hasMessage("Not enough balance");
        assertThat(account.getBalance()).isEqualByComparingTo("1000");
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(booking.isDeleted()).isTrue();
        verify(accountServices, never()).saveAccount(any());
    }

    @Test
    @DisplayName("A transaction that is already successful is not applied again")
    void alreadySuccess_notReapplied() {
        transaction.setPaymentType(PaymentType.TOP_UP);
        transaction.setStatus(TransactionStatus.SUCCESS);

        assertThat(service.paymentWithCash(transaction)).isTrue();

        assertThat(account.getBalance()).isEqualByComparingTo("100000");
        verify(accountServices, never()).saveAccount(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("The VNPay link carries the amount in the smallest unit and a valid signature")
    void vnPayUrl() throws Exception {
        PaymentResponse response = service.vnPayCreatePaymentUrl(new BigDecimal("150000"), transaction.getTransactionId());

        assertThat(response).isInstanceOf(PaymentResponse.RedirectPayment.class);
        String url = ((PaymentResponse.RedirectPayment) response).paymentUrl();
        assertThat(url).contains("vnp_Amount=15000000").contains("vnp_SecureHash=");
    }

    @Test
    @DisplayName("A VNPay callback with a wrong signature changes no transaction")
    void vnPayCallback_badSignature() {
        Map<String, String> params = Map.of(
                "vnp_OrderInfo", "booking:" + transaction.getTransactionId(),
                "vnp_ResponseCode", "24",
                "vnp_SecureHash", "forged"
        );

        assertThat(service.checkVNPayBookingCallback(params)).isEqualTo("http://localhost:8081/payment-failed");
        verify(transactionRepository, never()).findByIdForUpdate(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("A MoMo callback with a wrong signature changes no transaction")
    void momoCallback_badSignature() throws Exception {
        when(momoConfig.hashSignature(any())).thenReturn("real-signature");
        Map<String, String> params = Map.of(
                "orderId", "booking:" + transaction.getTransactionId(),
                "resultCode", "1006",
                "signature", "forged"
        );

        assertThat(service.checkMomoBookingCallback(params)).isFalse();
        verify(transactionRepository, never()).findByIdForUpdate(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("A MoMo callback with a wrong signature and a malformed order id is rejected without an error")
    void momoCallback_badSignatureMalformedOrderId() throws Exception {
        when(momoConfig.hashSignature(any())).thenReturn("real-signature");
        Map<String, String> params = Map.of(
                "orderId", "abc",
                "resultCode", "0",
                "signature", "forged"
        );

        assertThat(service.checkMomoBookingCallback(params)).isFalse();
        verify(transactionRepository, never()).findByIdForUpdate(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("A valid MoMo callback for a failed payment marks the transaction failed and is accepted")
    void momoCallback_paymentFailed() throws Exception {
        when(momoConfig.hashSignature(any())).thenReturn("real-signature");
        when(transactionRepository.findByIdForUpdate(transaction.getTransactionId())).thenReturn(Optional.of(transaction));
        Map<String, String> params = Map.of(
                "orderId", "123:" + transaction.getTransactionId(),
                "resultCode", "1006",
                "signature", "real-signature"
        );

        assertThat(service.checkMomoBookingCallback(params)).isTrue();
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        verify(transactionRepository).save(transaction);
    }

    @Test
    @DisplayName("A valid MoMo callback with a different amount does not mark the transaction successful")
    void momoCallback_amountMismatch() throws Exception {
        transaction.setFee(new BigDecimal("1000"));
        when(momoConfig.hashSignature(any())).thenReturn("real-signature");
        when(transactionRepository.findByIdForUpdate(transaction.getTransactionId())).thenReturn(Optional.of(transaction));
        Map<String, String> params = Map.of(
                "orderId", "123:" + transaction.getTransactionId(),
                "amount", "1000",
                "resultCode", "0",
                "signature", "real-signature"
        );

        assertThat(service.checkMomoBookingCallback(params)).isFalse();
        assertThat(transaction.getStatus()).isNotEqualTo(TransactionStatus.SUCCESS);
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("A valid MoMo callback with the expected amount marks the transaction successful")
    void momoCallback_success() throws Exception {
        transaction.setFee(new BigDecimal("1000"));
        when(momoConfig.hashSignature(any())).thenReturn("real-signature");
        when(transactionRepository.findByIdForUpdate(transaction.getTransactionId())).thenReturn(Optional.of(transaction));
        Map<String, String> params = Map.of(
                "orderId", "123:" + transaction.getTransactionId(),
                "amount", "61000",
                "resultCode", "0",
                "transId", "999",
                "signature", "real-signature"
        );

        assertThat(service.checkMomoBookingCallback(params)).isTrue();
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(transaction.getMomoTransactionId()).isEqualTo("999");
    }

    // --- Payment expiry and late notifications ---

    private TimeSlot slot(int startNumber, int current, int max) {
        TimeSlot slot = new TimeSlot();
        slot.setTimeSlotId("1-" + UUID.randomUUID());
        slot.setStartNumber(startNumber);
        slot.setCurrentSlot(current);
        slot.setMaxSlot(max);
        return slot;
    }

    // A MoMo booking transaction with one pending booking on the slot
    private Booking pendingBooking(TimeSlot slot, Instant expiresAt) {
        Booking booking = new Booking();
        booking.setTimeSlot(slot);
        booking.setQueueNumber(-1);
        booking.setDeleted(true);
        transaction.setPaymentType(PaymentType.BOOKING);
        transaction.setFee(new BigDecimal("1000"));
        transaction.setStatus(TransactionStatus.PENDING);
        transaction.setExpiresAt(expiresAt);
        transaction.setBookings(List.of(booking));
        return booking;
    }

    private Map<String, String> momoSuccess() throws Exception {
        when(momoConfig.hashSignature(any())).thenReturn("real-signature");
        when(transactionRepository.findByIdForUpdate(transaction.getTransactionId())).thenReturn(Optional.of(transaction));
        return Map.of(
                "orderId", "123:" + transaction.getTransactionId(),
                "requestId", "123id",
                "amount", "61000",
                "resultCode", "0",
                "transId", "999",
                "signature", "real-signature"
        );
    }

    private PaymentEvent savedEvent() {
        ArgumentCaptor<PaymentEvent> captor = ArgumentCaptor.forClass(PaymentEvent.class);
        verify(paymentEventRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("An on-time MoMo payment confirms the booking with the next queue number and records SUCCESS")
    void momoCallback_onTimeBooking() throws Exception {
        TimeSlot slot = slot(10, 2, 5);
        Booking booking = pendingBooking(slot, Instant.now().plus(10, ChronoUnit.MINUTES));
        Map<String, String> params = momoSuccess();
        when(timeSlotRepository.findByIdForUpdate(slot.getTimeSlotId())).thenReturn(Optional.of(slot));

        assertThat(service.checkMomoBookingCallback(params)).isTrue();

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(booking.isDeleted()).isFalse();
        assertThat(booking.getQueueNumber()).isEqualTo(12);
        assertThat(slot.getCurrentSlot()).isEqualTo(3);
        PaymentEvent event = savedEvent();
        assertThat(event.getOutcome()).isEqualTo("SUCCESS");
        assertThat(event.getProvider()).isEqualTo("MOMO");
        assertThat(event.getTransactionId()).isEqualTo(transaction.getTransactionId());
        assertThat(event.getOrderId()).isEqualTo("123:" + transaction.getTransactionId());
        assertThat(event.getRequestId()).isEqualTo("123id");
        assertThat(event.getProviderTransId()).isEqualTo("999");
        assertThat(event.getAmount()).isEqualTo("61000");
        assertThat(event.getResultCode()).isEqualTo("0");
        assertThat(event.getRawPayload()).contains("\"transId\":\"999\"");
    }

    @Test
    @DisplayName("A repeated MoMo notification for a paid transaction changes nothing and records DUPLICATE")
    void momoCallback_duplicate() throws Exception {
        TimeSlot slot = slot(10, 3, 5);
        Booking booking = pendingBooking(slot, Instant.now().plus(10, ChronoUnit.MINUTES));
        booking.setDeleted(false);
        booking.setQueueNumber(12);
        transaction.setStatus(TransactionStatus.SUCCESS);
        Map<String, String> params = momoSuccess();

        assertThat(service.checkMomoBookingCallback(params)).isTrue();

        assertThat(slot.getCurrentSlot()).isEqualTo(3);
        assertThat(booking.getQueueNumber()).isEqualTo(12);
        verify(timeSlotRepository, never()).findByIdForUpdate(any());
        verify(timeSlotRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
        assertThat(savedEvent().getOutcome()).isEqualTo("DUPLICATE");
    }

    @Test
    @DisplayName("A MoMo payment after the transaction expired is accepted, leaves the booking and needs a refund")
    void momoCallback_expiredPending() throws Exception {
        TimeSlot slot = slot(10, 2, 5);
        Booking booking = pendingBooking(slot, Instant.now().minus(1, ChronoUnit.MINUTES));
        Map<String, String> params = momoSuccess();

        assertThat(service.checkMomoBookingCallback(params)).isTrue();

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(transaction.getFailureReason()).isEqualTo("EXPIRED");
        assertThat(booking.isDeleted()).isTrue();
        assertThat(booking.getQueueNumber()).isEqualTo(-1);
        assertThat(slot.getCurrentSlot()).isEqualTo(2);
        verify(timeSlotRepository, never()).findByIdForUpdate(any());
        verify(bookingRepository, never()).save(any());
        verify(accountServices, never()).saveAccount(any());
        assertThat(savedEvent().getOutcome()).isEqualTo("LATE_PAYMENT_NEED_REFUND");
    }

    @Test
    @DisplayName("A MoMo payment for a transaction the expiry job already failed is accepted and needs a refund")
    void momoCallback_alreadyExpired() throws Exception {
        TimeSlot slot = slot(10, 2, 5);
        Booking booking = pendingBooking(slot, Instant.now().minus(1, ChronoUnit.MINUTES));
        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setFailureReason("EXPIRED");
        Map<String, String> params = momoSuccess();

        assertThat(service.checkMomoBookingCallback(params)).isTrue();

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(booking.isDeleted()).isTrue();
        assertThat(slot.getCurrentSlot()).isEqualTo(2);
        verify(transactionRepository, never()).save(any());
        verify(bookingRepository, never()).save(any());
        assertThat(savedEvent().getOutcome()).isEqualTo("LATE_PAYMENT_NEED_REFUND");
    }

    @Test
    @DisplayName("An on-time MoMo payment for a slot that is already full does not overbook and needs a refund")
    void momoCallback_slotFull() throws Exception {
        TimeSlot slot = slot(10, 5, 5);
        Booking booking = pendingBooking(slot, Instant.now().plus(10, ChronoUnit.MINUTES));
        Map<String, String> params = momoSuccess();
        when(timeSlotRepository.findByIdForUpdate(slot.getTimeSlotId())).thenReturn(Optional.of(slot));

        assertThat(service.checkMomoBookingCallback(params)).isTrue();

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(transaction.getFailureReason()).isEqualTo("SLOT_FULL");
        assertThat(booking.isDeleted()).isTrue();
        assertThat(slot.getCurrentSlot()).isEqualTo(5);
        verify(timeSlotRepository, never()).save(any());
        assertThat(savedEvent().getOutcome()).isEqualTo("LATE_PAYMENT_NEED_REFUND");
    }

    @Test
    @DisplayName("A forged MoMo notification is recorded as REJECTED without a transaction")
    void momoCallback_badSignatureRecorded() throws Exception {
        when(momoConfig.hashSignature(any())).thenReturn("real-signature");
        Map<String, String> params = Map.of(
                "orderId", "123:" + transaction.getTransactionId(),
                "resultCode", "0",
                "signature", "forged"
        );

        assertThat(service.checkMomoBookingCallback(params)).isFalse();

        PaymentEvent event = savedEvent();
        assertThat(event.getOutcome()).isEqualTo("REJECTED");
        assertThat(event.getTransactionId()).isNull();
        assertThat(event.getRawPayload()).contains("forged");
    }

    @Test
    @DisplayName("A MoMo notification for an unknown transaction is rejected and recorded")
    void momoCallback_unknownTransaction() throws Exception {
        when(momoConfig.hashSignature(any())).thenReturn("real-signature");
        when(transactionRepository.findByIdForUpdate(transaction.getTransactionId())).thenReturn(Optional.empty());
        Map<String, String> params = Map.of(
                "orderId", "123:" + transaction.getTransactionId(),
                "resultCode", "0",
                "signature", "real-signature"
        );

        assertThat(service.checkMomoBookingCallback(params)).isFalse();
        assertThat(savedEvent().getOutcome()).isEqualTo("REJECTED");
    }

    // VNPay callback params with a valid signature
    private Map<String, String> vnPayParams(String responseCode) {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_OrderInfo", "Thanh toan don hang:" + transaction.getTransactionId());
        params.put("vnp_ResponseCode", responseCode);
        params.put("vnp_TxnRef", "12345678");
        params.put("vnp_TransactionNo", "555");
        params.put("vnp_Amount", "6100000");
        params.put("vnp_BankCode", "NCB");
        Map<String, String> encoded = new HashMap<>();
        params.forEach((key, value) -> encoded.put(
                URLEncoder.encode(key, StandardCharsets.US_ASCII),
                URLEncoder.encode(value, StandardCharsets.US_ASCII)));
        params.put("vnp_SecureHash", VNPayConfig.hashAllFields(encoded));
        when(transactionRepository.findByIdForUpdate(transaction.getTransactionId())).thenReturn(Optional.of(transaction));
        return params;
    }

    @Test
    @DisplayName("An on-time VNPay payment confirms the booking and redirects to the success page")
    void vnPayCallback_onTimeBooking() {
        TimeSlot slot = slot(10, 2, 5);
        Booking booking = pendingBooking(slot, Instant.now().plus(10, ChronoUnit.MINUTES));
        when(timeSlotRepository.findByIdForUpdate(slot.getTimeSlotId())).thenReturn(Optional.of(slot));

        assertThat(service.checkVNPayBookingCallback(vnPayParams("00")))
                .isEqualTo("http://localhost:8081/payment-success?transactionId=" + transaction.getTransactionId());

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(transaction.getBankCode()).isEqualTo("NCB");
        assertThat(booking.getQueueNumber()).isEqualTo(12);
        assertThat(slot.getCurrentSlot()).isEqualTo(3);
        PaymentEvent event = savedEvent();
        assertThat(event.getOutcome()).isEqualTo("SUCCESS");
        assertThat(event.getProvider()).isEqualTo("VNPAY");
        assertThat(event.getOrderId()).isEqualTo("12345678");
        assertThat(event.getProviderTransId()).isEqualTo("555");
        assertThat(event.getAmount()).isEqualTo("6100000");
        assertThat(event.getResultCode()).isEqualTo("00");
    }

    @Test
    @DisplayName("A repeated VNPay callback for a paid transaction changes nothing and redirects to success")
    void vnPayCallback_duplicate() {
        TimeSlot slot = slot(10, 3, 5);
        pendingBooking(slot, Instant.now().plus(10, ChronoUnit.MINUTES));
        transaction.setStatus(TransactionStatus.SUCCESS);

        assertThat(service.checkVNPayBookingCallback(vnPayParams("00")))
                .isEqualTo("http://localhost:8081/payment-success?transactionId=" + transaction.getTransactionId());

        assertThat(slot.getCurrentSlot()).isEqualTo(3);
        verify(transactionRepository, never()).save(any());
        assertThat(savedEvent().getOutcome()).isEqualTo("DUPLICATE");
    }

    @Test
    @DisplayName("A VNPay payment after the transaction expired leaves the booking and redirects to the failed page")
    void vnPayCallback_expiredPending() {
        TimeSlot slot = slot(10, 2, 5);
        Booking booking = pendingBooking(slot, Instant.now().minus(1, ChronoUnit.MINUTES));

        assertThat(service.checkVNPayBookingCallback(vnPayParams("00"))).isEqualTo("http://localhost:8081/payment-failed");

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(transaction.getFailureReason()).isEqualTo("EXPIRED");
        assertThat(booking.isDeleted()).isTrue();
        assertThat(slot.getCurrentSlot()).isEqualTo(2);
        assertThat(savedEvent().getOutcome()).isEqualTo("LATE_PAYMENT_NEED_REFUND");
    }

    @Test
    @DisplayName("A failed VNPay payment marks the pending transaction failed and records FAILED")
    void vnPayCallback_paymentFailed() {
        pendingBooking(slot(10, 2, 5), Instant.now().plus(10, ChronoUnit.MINUTES));

        assertThat(service.checkVNPayBookingCallback(vnPayParams("24"))).isEqualTo("http://localhost:8081/payment-failed");

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(savedEvent().getOutcome()).isEqualTo("FAILED");
    }

    @Test
    @DisplayName("A VNPay payment link sets the transaction to expire after the configured minutes")
    void vnPayLink_setsExpiry() {
        transaction.setFee(BigDecimal.ZERO);
        Instant before = Instant.now();

        service.createTopUpWalletPaymentUrl(transaction, PaymentMethod.VNPAY);

        assertThat(transaction.getExpiresAt())
                .isBetween(before.plus(15, ChronoUnit.MINUTES), Instant.now().plus(15, ChronoUnit.MINUTES));
        verify(transactionRepository).save(transaction);
    }

    @Test
    @DisplayName("A wallet payment does not set an expiry time")
    void wallet_noExpiry() {
        when(walletServices.checkWalletCode(account, "111111")).thenReturn(true);

        service.createMedicalTestPaymentUrl(transaction,
                new PayMedicalTestRequest("MT1", PaymentMethod.WALLET, "111111", false));

        assertThat(transaction.getExpiresAt()).isNull();
    }

    @Test
    @DisplayName("HMAC-SHA512 matches the known test vector")
    void hmacSha512() {
        // RFC 4231 test case 2
        assertThat(VNPayConfig.hmacSHA512("Jefe", "what do ya want for nothing?"))
                .isEqualTo("164b7a7bfcf819e2e395fbe73b56e0a387bd64222e831fd610270cd7ea250554"
                        + "9758bf75c05a994a6d034f65f8f0e6fdcaeab1a34d4a6b4b636e070a38bce737");
    }

    @Test
    @DisplayName("A zero-amount discharge is closed without any payment")
    void discharge_noAmount() {
        transaction.setAmount(BigDecimal.ZERO);
        transaction.setPaymentType(PaymentType.DISCHARGE);
        HospitalAdmission hospitalAdmission = new HospitalAdmission();
        Discharge discharge = new Discharge();
        discharge.setHospitalAdmission(hospitalAdmission);
        transaction.setDischarge(discharge);

        PaymentResponse response = service.createDischargePaymentUrl(transaction, null);

        assertThat(response).isInstanceOf(PaymentResponse.DirectPayment.class);
        assertThat(((PaymentResponse.DirectPayment) response).success()).isTrue();
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(hospitalAdmission.getPaidDischargeFee()).isTrue();
        verify(eventPublisher).publishEvent(new DischargePaidEvent(transaction.getTransactionId()));
    }

    @Test
    @DisplayName("A successful payment that is not a discharge publishes no discharge event")
    void nonDischargePayment_noEvent() {
        transaction.setPaymentType(PaymentType.TOP_UP);

        assertThat(service.paymentWithCash(transaction)).isTrue();

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("Creating a transaction for an already paid medical test keeps its specific status code")
    void medicalTestTransaction_alreadyPaid() {
        Transaction paid = new Transaction();
        paid.setStatus(TransactionStatus.SUCCESS);
        MedicalTest medicalTest = new MedicalTest();
        medicalTest.setTransaction(paid);
        when(medicalTestRepository.findByMedicalTestCodeAndDeletedIsFalse("MT1")).thenReturn(Optional.of(medicalTest));
        PayMedicalTestRequest request = new PayMedicalTestRequest("MT1", PaymentMethod.WALLET, "111111", false);

        assertThatThrownBy(() -> service.createMedicalTestTransaction(request, "origin", null))
                .isInstanceOf(BadRequestException.class)
                .satisfies(e -> assertThat(((BadRequestException) e).getStatusCode()).isEqualTo(10011));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Invoicing a hospital admission without a room is rejected")
    void invoices_noRoom() {
        HospitalAdmission hospitalAdmission = new HospitalAdmission();

        assertThatThrownBy(() -> service.getInvoicesOfHospitalAdmission(hospitalAdmission))
                .isInstanceOf(BadRequestException.class);
    }
}
