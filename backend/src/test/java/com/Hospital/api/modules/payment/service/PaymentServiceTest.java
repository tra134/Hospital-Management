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
import com.Hospital.api.modules.payment.client.MomoClient;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionRepository;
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
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import java.time.LocalDate;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private MomoConfig momoConfig;
    @Mock
    private MomoClient momoClient;
    @Mock
    private PrescriptionRepository prescriptionRepository;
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
        service = new PaymentServicesImpl(momoConfig, momoClient, prescriptionRepository, walletServices, accountServices, transactionRepository,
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
        return vnPayParams(responseCode, "6100000");
    }

    private Map<String, String> vnPayParams(String responseCode, String vnpAmount) {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_OrderInfo", "Thanh toan don hang:" + transaction.getTransactionId());
        params.put("vnp_ResponseCode", responseCode);
        params.put("vnp_TxnRef", "12345678");
        params.put("vnp_TransactionNo", "555");
        params.put("vnp_Amount", vnpAmount);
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

    // --- VNPay IPN ---

    private TimeSlot givenPendingVnPayBooking() {
        TimeSlot slot = slot(10, 2, 5);
        pendingBooking(slot, Instant.now().plus(10, ChronoUnit.MINUTES));
        when(timeSlotRepository.findByIdForUpdate(slot.getTimeSlotId())).thenReturn(Optional.of(slot));
        return slot;
    }

    @Test
    @DisplayName("A valid VNPay IPN confirms the payment, answers 00 and records the gateway fields and the fee")
    void vnPayIpn_success() {
        TimeSlot slot = givenPendingVnPayBooking();

        Map<String, String> body = service.handleVNPayIpn(vnPayParams("00"));

        assertThat(body).containsEntry("RspCode", "00").containsEntry("Message", "Confirm Success");
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(slot.getCurrentSlot()).isEqualTo(3);
        PaymentEvent event = savedEvent();
        assertThat(event.getSource()).isEqualTo("IPN");
        assertThat(event.getOutcome()).isEqualTo("SUCCESS");
        assertThat(event.getOrderId()).isEqualTo("12345678");
        assertThat(event.getProviderTransId()).isEqualTo("555");
        assertThat(event.getResultCode()).isEqualTo("00");
        // vnp_Amount (6100000) is (60000 + fee 1000) x 100, so the event keeps the fee for reconciliation
        assertThat(event.getFee()).isEqualTo("1000");
    }

    @Test
    @DisplayName("A repeated VNPay IPN answers 02 and changes nothing")
    void vnPayIpn_duplicate() {
        pendingBooking(slot(10, 3, 5), null);
        transaction.setStatus(TransactionStatus.SUCCESS);

        Map<String, String> body = service.handleVNPayIpn(vnPayParams("00"));

        assertThat(body).containsEntry("RspCode", "02");
        verify(transactionRepository, never()).save(any());
        assertThat(savedEvent().getOutcome()).isEqualTo("DUPLICATE");
    }

    @Test
    @DisplayName("A VNPay IPN with a wrong signature answers 97 and touches no transaction")
    void vnPayIpn_badSignature() {
        Map<String, String> params = new HashMap<>(Map.of(
                "vnp_OrderInfo", "x:" + transaction.getTransactionId(),
                "vnp_ResponseCode", "00",
                "vnp_SecureHash", "forged"));

        assertThat(service.handleVNPayIpn(params)).containsEntry("RspCode", "97");
        verify(transactionRepository, never()).findByIdForUpdate(any());
        assertThat(savedEvent().getOutcome()).isEqualTo("REJECTED");
    }

    @Test
    @DisplayName("A VNPay IPN for an unknown order answers 01")
    void vnPayIpn_unknownOrder() {
        Map<String, String> params = vnPayParams("00");
        when(transactionRepository.findByIdForUpdate(transaction.getTransactionId())).thenReturn(Optional.empty());

        assertThat(service.handleVNPayIpn(params)).containsEntry("RspCode", "01");
        assertThat(savedEvent().getOutcome()).isEqualTo("REJECTED");
    }

    @Test
    @DisplayName("A VNPay IPN whose amount differs from amount plus fee answers 04 and does not confirm")
    void vnPayIpn_invalidAmount() {
        pendingBooking(slot(10, 2, 5), Instant.now().plus(10, ChronoUnit.MINUTES));

        // 6000000 is the amount without the fee
        assertThat(service.handleVNPayIpn(vnPayParams("00", "6000000"))).containsEntry("RspCode", "04");

        assertThat(transaction.getStatus()).isNotEqualTo(TransactionStatus.SUCCESS);
        assertThat(savedEvent().getOutcome()).isEqualTo("REJECTED");
    }

    @Test
    @DisplayName("A VNPay IPN for a failed payment marks the transaction failed and is acknowledged with 00")
    void vnPayIpn_paymentFailed() {
        pendingBooking(slot(10, 2, 5), Instant.now().plus(10, ChronoUnit.MINUTES));

        assertThat(service.handleVNPayIpn(vnPayParams("24"))).containsEntry("RspCode", "00");

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(transaction.getFailureReason()).isEqualTo("PAYMENT_FAILED");
        assertThat(savedEvent().getOutcome()).isEqualTo("FAILED");
    }

    @Test
    @DisplayName("A VNPay IPN of a payment that comes after the transaction failed needs a refund and changes nothing")
    void vnPayIpn_lateAfterFailed() {
        TimeSlot slot = slot(10, 2, 5);
        Booking booking = pendingBooking(slot, null);
        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setFailureReason("SUPERSEDED");

        assertThat(service.handleVNPayIpn(vnPayParams("00"))).containsEntry("RspCode", "00");

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(booking.isDeleted()).isTrue();
        assertThat(slot.getCurrentSlot()).isEqualTo(2);
        verify(transactionRepository, never()).save(any());
        assertThat(savedEvent().getOutcome()).isEqualTo("LATE_PAYMENT_NEED_REFUND");
    }

    @Test
    @DisplayName("The ReturnUrl and the IPN share the logic: whichever comes second changes nothing")
    void vnPayReturnThenIpn_appliedOnce() {
        TimeSlot slot = givenPendingVnPayBooking();
        Map<String, String> params = vnPayParams("00");

        service.checkVNPayBookingCallback(params);
        Map<String, String> body = service.handleVNPayIpn(params);

        assertThat(body).containsEntry("RspCode", "02");
        assertThat(slot.getCurrentSlot()).isEqualTo(3);
    }

    @Test
    @DisplayName("A ReturnUrl for an unknown transaction redirects to the failed page, never to null")
    void vnPayReturn_unknownTransaction() {
        Map<String, String> params = vnPayParams("00");
        when(transactionRepository.findByIdForUpdate(transaction.getTransactionId())).thenReturn(Optional.empty());

        assertThat(service.checkVNPayBookingCallback(params)).isEqualTo("http://localhost:8081/payment-failed");
    }

    @Test
    @DisplayName("A malformed ReturnUrl without any parameter redirects to the failed page")
    void vnPayReturn_noParams() {
        assertThat(service.checkVNPayBookingCallback(new HashMap<>())).isEqualTo("http://localhost:8081/payment-failed");
    }

    // --- Final FAILED state ---

    @Test
    @DisplayName("A failure notification after the transaction already failed changes nothing")
    void momoFailureAfterFailed_noChange() throws Exception {
        pendingBooking(slot(10, 2, 5), null);
        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setFailureReason("EXPIRED");
        when(momoConfig.hashSignature(any())).thenReturn("sig");
        when(transactionRepository.findByIdForUpdate(transaction.getTransactionId())).thenReturn(Optional.of(transaction));

        assertThat(service.checkMomoBookingCallback(Map.of(
                "orderId", "1:" + transaction.getTransactionId(), "resultCode", "1006", "signature", "sig"))).isTrue();

        assertThat(transaction.getFailureReason()).isEqualTo("EXPIRED");
        verify(transactionRepository, never()).save(any());
        assertThat(savedEvent().getOutcome()).isEqualTo("DUPLICATE");
    }

    @Test
    @DisplayName("A failed transaction cannot be paid by cash or wallet, and the wallet is not charged")
    void failedTransaction_notPayable() {
        transaction.setStatus(TransactionStatus.FAILED);
        when(walletServices.checkWalletCode(account, "111111")).thenReturn(true);

        assertThatThrownBy(() -> service.paymentWithCash(transaction)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.paymentWithWallet(transaction, "111111"))
                .isInstanceOf(BadRequestException.class);

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(account.getBalance()).isEqualByComparingTo("100000");
        verify(accountServices, never()).saveAccount(any());
    }

    @Test
    @DisplayName("Concurrent notifications are guarded by an optimistic version on the transaction")
    void transaction_hasVersion() throws Exception {
        assertThat(Transaction.class.getDeclaredField("version")
                .isAnnotationPresent(jakarta.persistence.Version.class)).isTrue();
    }

    @Test
    @DisplayName("A second SUCCESS notification for a top-up does not credit the wallet twice")
    void topUp_notCreditedTwice() throws Exception {
        transaction.setPaymentType(PaymentType.TOP_UP);
        transaction.setFee(new BigDecimal("1000"));
        transaction.setStatus(TransactionStatus.PENDING);
        Map<String, String> params = momoSuccess();

        assertThat(service.checkMomoBookingCallback(params)).isTrue();
        assertThat(service.checkMomoBookingCallback(params)).isTrue();

        assertThat(account.getBalance()).isEqualByComparingTo("160000");
    }

    // --- Pay again keeps the old PENDING transaction ---

    private MedicalTest medicalTestWithTransaction(Transaction old) {
        MedicalService medicalService = new MedicalService();
        medicalService.setPrice(80000);
        MedicalTest medicalTest = new MedicalTest();
        medicalTest.setMedicalService(medicalService);
        medicalTest.setTransaction(old);
        when(medicalTestRepository.findByMedicalTestCodeAndDeletedIsFalse("MT1")).thenReturn(Optional.of(medicalTest));
        return medicalTest;
    }

    @Test
    @DisplayName("Paying a medical test again marks the old pending transaction FAILED (SUPERSEDED) instead of deleting it")
    void medicalTest_payAgain_supersedesOld() {
        Transaction old = new Transaction();
        old.setTransactionId(UUID.randomUUID());
        old.setStatus(TransactionStatus.PENDING);
        medicalTestWithTransaction(old);

        Transaction created = service.createMedicalTestTransaction(
                new PayMedicalTestRequest("MT1", PaymentMethod.MOMO, null, false), "origin", null);

        assertThat(old.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(old.getFailureReason()).isEqualTo("SUPERSEDED");
        verify(transactionRepository, never()).deleteById(any());
        verify(transactionRepository).save(old);
        assertThat(created.getAmount()).isEqualByComparingTo("80000");
    }

    @Test
    @DisplayName("A late payment for a superseded medical test transaction is found and recorded for a refund")
    void lateIpn_forSupersededTransaction() throws Exception {
        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setFailureReason("SUPERSEDED");
        transaction.setFee(new BigDecimal("1000"));

        assertThat(service.checkMomoBookingCallback(momoSuccess())).isTrue();

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(savedEvent().getOutcome()).isEqualTo("LATE_PAYMENT_NEED_REFUND");
    }

    @Test
    @DisplayName("Paying the advance fee again supersedes the pending one and an already paid one is rejected")
    void advanceFee_payAgain() {
        HospitalAdmission admission = new HospitalAdmission();
        Transaction old = new Transaction();
        old.setPaymentType(PaymentType.ADVANCE_FEE);
        old.setStatus(TransactionStatus.PENDING);
        admission.setTransactions(new java.util.ArrayList<>(List.of(old)));
        when(hospitalAdmissionRepository.findByHospitalAdmissionCodeAndDeletedIsFalse("HA1"))
                .thenReturn(Optional.of(admission));
        PayMedicalTestRequest request = new PayMedicalTestRequest("HA1", PaymentMethod.VNPAY, null, false);

        service.createHospitalAdmissionTransaction(request, "origin", null);

        assertThat(old.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(old.getFailureReason()).isEqualTo("SUPERSEDED");
        verify(transactionRepository, never()).deleteById(any());

        old.setStatus(TransactionStatus.SUCCESS);
        assertThatThrownBy(() -> service.createHospitalAdmissionTransaction(request, "origin", null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Paying the discharge bill again supersedes the pending transaction")
    void discharge_payAgain_supersedesOld() {
        HospitalAdmission admission = admissionWithRoom();
        Discharge discharge = new Discharge();
        discharge.setHospitalAdmission(admission);
        Transaction old = new Transaction();
        old.setTransactionId(UUID.randomUUID());
        old.setStatus(TransactionStatus.PENDING);
        discharge.setTransaction(old);
        when(hospitalAdmissionRepository.findByHospitalAdmissionCodeAndDeletedIsFalse("HA1"))
                .thenReturn(Optional.of(admission));
        when(dischargeServices.getDischargeByHospitalAdmission(admission)).thenReturn(discharge);

        service.createDischargeTransaction(
                new PayMedicalTestRequest("DI1", PaymentMethod.VNPAY, null, false), "origin", null);

        assertThat(old.getFailureReason()).isEqualTo("SUPERSEDED");
        assertThat(old.getStatus()).isEqualTo(TransactionStatus.FAILED);
        verify(transactionRepository, never()).deleteById(any());
    }

    // --- Fee on the VNPay link ---

    @Test
    @DisplayName("The VNPay link asks for amount plus fee, while the transaction keeps them as separate fields")
    void vnPayLink_amountPlusFee() {
        transaction.setFee(new BigDecimal("1500"));

        PaymentResponse response = service.createTopUpWalletPaymentUrl(transaction, PaymentMethod.VNPAY);

        assertThat(((PaymentResponse.RedirectPayment) response).paymentUrl()).contains("vnp_Amount=6150000");
        assertThat(transaction.getAmount()).isEqualByComparingTo("60000");
    }

    // --- MoMo link ---

    @Test
    @DisplayName("The mobile MoMo link is the deep link returned by MoMo")
    void momoLink_mobile() {
        transaction.setFee(new BigDecimal("1500"));
        when(momoClient.create(any(), any(), eq("61500"), any(), any(), eq(15L)))
                .thenReturn(new MomoClient.CreateResult("https://pay", "momo://deep"));

        PaymentResponse response = service.createTopUpWalletPaymentUrl(transaction, PaymentMethod.MOMO);

        assertThat(response).isEqualTo(PaymentResponse.momo("momo://deep"));
    }

    @Test
    @DisplayName("A MoMo error is passed on with its specific message")
    void momoLink_errorKeepsMessage() {
        transaction.setFee(new BigDecimal("1500"));
        when(momoClient.create(any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyLong()))
                .thenThrow(new StatusCodeException("MoMo rejected the payment: Invalid amount (resultCode 11)", 502));

        assertThatThrownBy(() -> service.createTopUpWalletPaymentUrl(transaction, PaymentMethod.MOMO))
                .isInstanceOf(StatusCodeException.class).hasMessageContaining("Invalid amount");
    }

    @Test
    @DisplayName("The MoMo callback keeps the gateway message and the fee in the event")
    void momoCallback_recordsMessageAndFee() throws Exception {
        transaction.setFee(new BigDecimal("1000"));
        when(momoConfig.hashSignature(any())).thenReturn("sig");
        when(transactionRepository.findByIdForUpdate(transaction.getTransactionId())).thenReturn(Optional.of(transaction));

        service.checkMomoBookingCallback(Map.of(
                "orderId", "1:" + transaction.getTransactionId(), "resultCode", "1006",
                "message", "Cancelled by user", "signature", "sig"));

        PaymentEvent event = savedEvent();
        assertThat(event.getMessage()).isEqualTo("Cancelled by user");
        assertThat(event.getFee()).isEqualTo("1000");
        assertThat(event.getSource()).isEqualTo("IPN");
    }

    // --- Prescription payment ---

    private Prescription outpatientPrescription(double cost) {
        PatientProfile profile = new PatientProfile();
        profile.setAccount(account);
        MedicalExaminationRecord record = new MedicalExaminationRecord();
        record.setPatientProfile(profile);
        Prescription prescription = new Prescription();
        prescription.setMedicalExaminationRecord(record);
        prescription.setTotalCost(cost);
        when(prescriptionRepository.findByPrescriptionCodeAndDeletedIsFalse("ABC123"))
                .thenReturn(Optional.of(prescription));
        return prescription;
    }

    @Test
    @DisplayName("A prescription transaction charges the medicine total plus the gateway fee and links to the prescription")
    void prescription_transaction() {
        Prescription prescription = outpatientPrescription(45000);

        Transaction created = service.createPrescriptionTransaction(
                new PayMedicalTestRequest("RXABC123", PaymentMethod.MOMO, null, false), "origin", null);

        assertThat(created.getPaymentType()).isEqualTo(PaymentType.PRESCRIPTION);
        assertThat(created.getAmount()).isEqualByComparingTo("45000");
        assertThat(created.getFee()).isEqualByComparingTo("1500");
        assertThat(created.getAccount()).isSameAs(account);
        assertThat(prescription.getTransaction()).isSameAs(created);
        verify(prescriptionRepository).save(prescription);
    }

    @Test
    @DisplayName("A prescription cannot be paid twice or after it was dispensed, and a pending payment is superseded")
    void prescription_rules() {
        Prescription prescription = outpatientPrescription(45000);
        PayMedicalTestRequest request = new PayMedicalTestRequest("RXABC123", PaymentMethod.CASH, null, false);
        Transaction pending = new Transaction();
        pending.setStatus(TransactionStatus.PENDING);
        prescription.setTransaction(pending);

        service.createPrescriptionTransaction(request, "origin", null);
        assertThat(pending.getFailureReason()).isEqualTo("SUPERSEDED");

        Transaction paid = new Transaction();
        paid.setStatus(TransactionStatus.SUCCESS);
        prescription.setTransaction(paid);
        assertThatThrownBy(() -> service.createPrescriptionTransaction(request, "origin", null))
                .isInstanceOf(BadRequestException.class);

        prescription.setTransaction(null);
        prescription.setPharmacist(new Pharmacist());
        assertThatThrownBy(() -> service.createPrescriptionTransaction(request, "origin", null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A patient can pay only their own prescription and never in cash")
    void prescription_patientOwnership() {
        outpatientPrescription(45000);
        Account other = new Account();
        other.setUserId(UUID.randomUUID());
        account.setUserId(UUID.randomUUID());
        when(accountServices.findAccountByToken("Bearer other")).thenReturn(other);
        when(accountServices.findAccountByToken("Bearer own")).thenReturn(account);

        assertThatThrownBy(() -> service.patientPayPrescription("Bearer other",
                new PayMedicalTestRequest("ABC123", PaymentMethod.MOMO, null, false), "o"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.patientPayPrescription("Bearer own",
                new PayMedicalTestRequest("ABC123", PaymentMethod.CASH, null, false), "o"))
                .isInstanceOf(BadRequestException.class);

        // A real save assigns the id
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> {
            Transaction saved = i.getArgument(0);
            saved.setTransactionId(UUID.randomUUID());
            return saved;
        });
        when(momoClient.create(any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyLong()))
                .thenReturn(new MomoClient.CreateResult("https://pay", "momo://d"));
        assertThat(service.patientPayPrescription("Bearer own",
                new PayMedicalTestRequest("ABC123", PaymentMethod.MOMO, null, true), "o"))
                .isEqualTo(PaymentResponse.momo("momo://d"));
    }

    // --- Inpatient invoice ---

    private HospitalAdmission admissionWithRoom() {
        Room room = new Room();
        room.setRoomType(RoomType.TREATMENT_ROOM_STANDARD);
        HospitalAdmission admission = new HospitalAdmission();
        admission.setHospitalAdmissionCode("HA1234");
        admission.setRoom(room);
        admission.setAdmissionDate(LocalDate.now(DateCommon.ZONE));
        admission.setRoomFee(new BigDecimal("100000"));
        admission.setPaidFee(new BigDecimal("3000000"));
        admission.setTransactions(new java.util.ArrayList<>());
        return admission;
    }

    private MedicalTest inpatientTest(String name, double price, TransactionStatus paidStatus) {
        MedicalService medicalService = new MedicalService();
        medicalService.setServiceName(name);
        MedicalTest medicalTest = new MedicalTest();
        medicalTest.setMedicalService(medicalService);
        medicalTest.setPrice(BigDecimal.valueOf(price));
        if (paidStatus != null) {
            Transaction t = new Transaction();
            t.setStatus(paidStatus);
            medicalTest.setTransaction(t);
        }
        return medicalTest;
    }

    @Test
    @DisplayName("The discharge invoice includes inpatient tests that were not paid on their own")
    void invoice_includesInpatientTests() {
        HospitalAdmission admission = admissionWithRoom();
        when(treatmentMedicineServices.getTreatmentMedicineInvoices(admission)).thenReturn(List.of());
        when(medicalTestRepository.findByHospitalAdmissionAndDeletedIsFalse(admission)).thenReturn(List.of(
                inpatientTest("Blood count", 120000, null),
                inpatientTest("X-ray", 200000, TransactionStatus.PENDING),
                inpatientTest("Urine", 50000, TransactionStatus.SUCCESS)));

        var invoice = service.getInvoicesOfHospitalAdmission(admission);

        // room 1 day x 100000 + 120000 + 200000; the paid urine test is not charged again
        assertThat(invoice.details()).hasSize(3);
        assertThat(invoice.provisionalFee()).isEqualByComparingTo("420000");
        assertThat(invoice.totalFee()).isEqualByComparingTo("-2580000");
        assertThat(invoice.refundAmount()).isEqualByComparingTo("2580000");
        assertThat(invoice.refundStatus()).isEqualTo("WILL_NEED_MANUAL_REFUND");
    }

    @Test
    @DisplayName("The invoice shows whether the surplus goes to the wallet, and what already happened")
    void invoice_refundStatus() {
        HospitalAdmission admission = admissionWithRoom();
        when(treatmentMedicineServices.getTreatmentMedicineInvoices(admission)).thenReturn(List.of());
        when(medicalTestRepository.findByHospitalAdmissionAndDeletedIsFalse(admission)).thenReturn(List.of());
        PatientProfile profile = new PatientProfile();
        account.setWalletCreatedAt(Instant.now());
        profile.setAccount(account);
        admission.setPatientProfile(profile);

        assertThat(service.getInvoicesOfHospitalAdmission(admission).refundStatus()).isEqualTo("WILL_REFUND_TO_WALLET");

        Transaction refund = new Transaction();
        refund.setPaymentType(PaymentType.REFUND);
        refund.setStatus(TransactionStatus.PENDING);
        refund.setCreatedAt(Instant.now());
        admission.getTransactions().add(refund);
        assertThat(service.getInvoicesOfHospitalAdmission(admission).refundStatus()).isEqualTo("MANUAL_REFUND_REQUIRED");

        refund.setStatus(TransactionStatus.SUCCESS);
        assertThat(service.getInvoicesOfHospitalAdmission(admission).refundStatus()).isEqualTo("REFUNDED_TO_WALLET");
    }

    private Transaction surplusDischarge(HospitalAdmission admission) {
        Discharge discharge = new Discharge();
        discharge.setHospitalAdmission(admission);
        transaction.setPaymentType(PaymentType.DISCHARGE);
        transaction.setAmount(new BigDecimal("-50000"));
        transaction.setFee(BigDecimal.ZERO);
        transaction.setDischarge(discharge);
        return transaction;
    }

    @Test
    @DisplayName("An advance payment larger than the bill is refunded to the wallet when the patient has one")
    void discharge_surplusRefundedToWallet() {
        account.setWalletCreatedAt(Instant.now());
        HospitalAdmission admission = admissionWithRoom();

        service.createDischargePaymentUrl(surplusDischarge(admission), null);

        assertThat(account.getBalance()).isEqualByComparingTo("150000");
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        Transaction refund = captor.getAllValues().stream()
                .filter(t -> t.getPaymentType() == PaymentType.REFUND).findFirst().orElseThrow();
        assertThat(refund.getAmount()).isEqualByComparingTo("50000");
        assertThat(refund.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(refund.getPaymentMethod()).isEqualTo("WALLET");
        assertThat(savedEvent().getOutcome()).isEqualTo("REFUND_TO_WALLET");
    }

    @Test
    @DisplayName("Without a wallet the surplus is recorded as a manual refund with an event")
    void discharge_surplusManualRefund() {
        HospitalAdmission admission = admissionWithRoom();

        service.createDischargePaymentUrl(surplusDischarge(admission), null);

        assertThat(account.getBalance()).isEqualByComparingTo("100000");
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        Transaction refund = captor.getAllValues().stream()
                .filter(t -> t.getPaymentType() == PaymentType.REFUND).findFirst().orElseThrow();
        assertThat(refund.getStatus()).isNotEqualTo(TransactionStatus.SUCCESS);
        assertThat(refund.getFailureReason()).isEqualTo("MANUAL_REFUND_REQUIRED");
        assertThat(savedEvent().getOutcome()).isEqualTo("MANUAL_REFUND_REQUIRED");
    }

    @Test
    @DisplayName("An inpatient test charged on the paid discharge bill cannot be paid again")
    void inpatientTest_coveredByDischarge() {
        HospitalAdmission admission = admissionWithRoom();
        admission.setPaidDischargeFee(true);
        MedicalTest medicalTest = medicalTestWithTransaction(null);
        medicalTest.setHospitalAdmission(admission);

        assertThatThrownBy(() -> service.createMedicalTestTransaction(
                new PayMedicalTestRequest("MT1", PaymentMethod.CASH, null, false), "o", null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("An unknown medical test or hospital admission is a 404 with its error code kept")
    void notFound_keepsCode() {
        when(medicalTestRepository.findByMedicalTestCodeAndDeletedIsFalse("MT9")).thenReturn(Optional.empty());
        when(hospitalAdmissionRepository.findByHospitalAdmissionCodeAndDeletedIsFalse("HA9")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createMedicalTestTransaction(
                new PayMedicalTestRequest("MT9", PaymentMethod.CASH, null, false), "o", null))
                .isInstanceOf(com.Hospital.api.common.exception.NotFoundException.class)
                .satisfies(e -> assertThat(((com.Hospital.api.common.exception.NotFoundException) e).getErrorCode())
                        .isEqualTo(10010));
        assertThatThrownBy(() -> service.createHospitalAdmissionTransaction(
                new PayMedicalTestRequest("HA9", PaymentMethod.CASH, null, false), "o", null))
                .isInstanceOf(com.Hospital.api.common.exception.NotFoundException.class)
                .satisfies(e -> assertThat(((com.Hospital.api.common.exception.NotFoundException) e).getErrorCode())
                        .isEqualTo(10010));
    }
}
