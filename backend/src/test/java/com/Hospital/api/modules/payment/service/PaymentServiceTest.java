package com.Hospital.api.modules.payment.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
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
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.payment.service.impl.PaymentServicesImpl;
import com.Hospital.api.modules.schedule.repository.TimeSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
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

    private PaymentServicesImpl service;
    private Account account;
    private Transaction transaction;

    @BeforeEach
    void setUp() {
        service = new PaymentServicesImpl(momoConfig, walletServices, accountServices, transactionRepository,
                bookingRepository, timeSlotRepository, medicalTestRepository, hospitalAdmissionRepository,
                dischargeServices, treatmentMedicineServices);
        ReflectionTestUtils.setField(service, "callbackUrl", "http://localhost:8080");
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
        verify(transactionRepository, never()).findById(any());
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
        verify(transactionRepository, never()).findById(any());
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
        verify(transactionRepository, never()).findById(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("A valid MoMo callback for a failed payment marks the transaction failed and is accepted")
    void momoCallback_paymentFailed() throws Exception {
        when(momoConfig.hashSignature(any())).thenReturn("real-signature");
        when(transactionRepository.findById(transaction.getTransactionId())).thenReturn(Optional.of(transaction));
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
        when(transactionRepository.findById(transaction.getTransactionId())).thenReturn(Optional.of(transaction));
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
        when(transactionRepository.findById(transaction.getTransactionId())).thenReturn(Optional.of(transaction));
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
