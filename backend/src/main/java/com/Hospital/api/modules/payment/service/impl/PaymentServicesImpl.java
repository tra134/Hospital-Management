package com.Hospital.api.modules.payment.service.impl;

import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.payment.constant.Fee;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.schedule.entity.TimeSlot;
import com.Hospital.api.modules.payment.entity.PaymentEvent;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.inpatient.entity.DepartmentTransfer;
import com.Hospital.api.modules.payment.event.DischargePaidEvent;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.examination.repository.MedicalTestRepository;
import com.Hospital.api.modules.schedule.repository.TimeSlotRepository;
import com.Hospital.api.modules.payment.repository.PaymentEventRepository;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.inpatient.service.IDischargeServices;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import com.Hospital.api.modules.payment.service.IWalletServices;
import com.Hospital.api.modules.inpatient.service.ITreatmentMedicineServices;
import com.Hospital.api.modules.payment.client.MomoClient;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionRepository;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.Hospital.api.modules.payment.config.MomoConfig;
import com.Hospital.api.modules.payment.config.VNPayConfig;
import com.Hospital.api.modules.booking.dto.request.BookingRequest;
import com.Hospital.api.modules.payment.dto.request.PayMedicalTestRequest;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionInvoiceRequest;
import com.Hospital.api.modules.inpatient.dto.request.InvoiceDetailsRequest;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.inpatient.dto.response.HospitalAdmissionResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static com.Hospital.api.modules.payment.constant.PaymentMethod.*;

@Slf4j
@Service
public class PaymentServicesImpl implements IPaymentServices {
    // Payment event outcomes and transaction failure reasons
    private static final String SUCCESS = "SUCCESS";
    private static final String DUPLICATE = "DUPLICATE";
    private static final String LATE_PAYMENT_NEED_REFUND = "LATE_PAYMENT_NEED_REFUND";
    private static final String REJECTED = "REJECTED";
    private static final String FAILED = "FAILED";
    private static final String EXPIRED = "EXPIRED";
    private static final String SLOT_FULL = "SLOT_FULL";
    private static final String SUPERSEDED = "SUPERSEDED";
    private static final String PAYMENT_FAILED = "PAYMENT_FAILED";
    private static final String MANUAL_REFUND_REQUIRED = "MANUAL_REFUND_REQUIRED";
    private static final String REFUND_TO_WALLET = "REFUND_TO_WALLET";
    private static final String IPN = "IPN";
    private static final String RETURN_URL = "RETURN_URL";

    // Value from application.properties
    @Value("${server.callback.url}")
    private String callbackUrl;
    // Where the payment gateways send the user back to after paying.
    @Value("${app.frontend.url:http://localhost:8081}")
    private String frontendUrl;
    @Value("${app.mobile.scheme:hospital://app}")
    private String mobileScheme;
    // How long a MoMo or VNPay payment can be completed after it is created
    @Value("${app.payment.expire-minutes:15}")
    private long expireMinutes;
    private final MomoConfig momoConfig;
    private final MomoClient momoClient;
    private final PrescriptionRepository prescriptionRepository;
    // Lazy because WalletServicesImpl also depends on this service
    private final IWalletServices walletServices;
    private final IAccountServices accountServices;
    private final TransactionRepository transactionRepository;
    private final BookingRepository bookingRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final MedicalTestRepository medicalTestRepository;
    private final HospitalAdmissionRepository hospitalAdmissionRepository;
    private final IDischargeServices dischargeServices;
    private final ITreatmentMedicineServices treatmentMedicineServices;
    private final PaymentEventRepository paymentEventRepository;
    private final ApplicationEventPublisher eventPublisher;

    public PaymentServicesImpl(
            MomoConfig momoConfig,
            MomoClient momoClient,
            PrescriptionRepository prescriptionRepository,
            @Lazy IWalletServices walletServices,
            IAccountServices accountServices,
            TransactionRepository transactionRepository,
            BookingRepository bookingRepository,
            TimeSlotRepository timeSlotRepository,
            MedicalTestRepository medicalTestRepository,
            HospitalAdmissionRepository hospitalAdmissionRepository,
            IDischargeServices dischargeServices,
            ITreatmentMedicineServices treatmentMedicineServices,
            PaymentEventRepository paymentEventRepository,
            ApplicationEventPublisher eventPublisher) {
        this.momoConfig = momoConfig;
        this.momoClient = momoClient;
        this.prescriptionRepository = prescriptionRepository;
        this.walletServices = walletServices;
        this.accountServices = accountServices;
        this.transactionRepository = transactionRepository;
        this.bookingRepository = bookingRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.medicalTestRepository = medicalTestRepository;
        this.hospitalAdmissionRepository = hospitalAdmissionRepository;
        this.dischargeServices = dischargeServices;
        this.treatmentMedicineServices = treatmentMedicineServices;
        this.paymentEventRepository = paymentEventRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public PaymentResponse vnPayCreatePaymentUrl(BigDecimal amount,
                                                 UUID transactionId) {
        String vnPayUrl = callbackUrl + "/booking/callback/vnPay";

        String vnp_Version = "2.1.0";
        String vnp_Command = "pay";
        String orderType = "other";
        String vnp_TxnRef = VNPayConfig.getRandomNumber(8);
        String vnp_IpAddr = "127.0.0.1";

        String vnp_TmnCode = VNPayConfig.vnp_TmnCode;

        Map<String, String> vnp_Params = new HashMap<>();
        vnp_Params.put("vnp_Version", vnp_Version);
        vnp_Params.put("vnp_Command", vnp_Command);
        vnp_Params.put("vnp_TmnCode", vnp_TmnCode);
        vnp_Params.put("vnp_Amount", amount.movePointRight(2).toBigInteger().toString());
        vnp_Params.put("vnp_CurrCode", "VND");

        vnp_Params.put("vnp_TxnRef", vnp_TxnRef);
        vnp_Params.put("vnp_OrderInfo", "Thanh toan don hang:" + transactionId.toString());
        vnp_Params.put("vnp_OrderType", orderType);

        vnp_Params.put("vnp_Locale", "vn");
        vnp_Params.put("vnp_ReturnUrl", vnPayUrl);
        vnp_Params.put("vnp_IpAddr", vnp_IpAddr);

        // VNPay expects Vietnam time (UTC+7). The old "Etc/GMT+7" zone is actually UTC-7.
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        LocalDateTime createTime = LocalDateTime.now(DateCommon.ZONE);
        vnp_Params.put("vnp_CreateDate", formatter.format(createTime));
        vnp_Params.put("vnp_ExpireDate", formatter.format(createTime.plusMinutes(expireMinutes)));

        List<String> fieldNames = new ArrayList<>(vnp_Params.keySet());
        Collections.sort(fieldNames);
        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        Iterator<String> itr = fieldNames.iterator();
        while (itr.hasNext()) {
            String fieldName = itr.next();
            String fieldValue = vnp_Params.get(fieldName);
            if ((fieldValue != null) && (!fieldValue.isEmpty())) {
                //Build hash data
                hashData.append(fieldName);
                hashData.append('=');
                hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                //Build query
                query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII));
                query.append('=');
                query.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                if (itr.hasNext()) {
                    query.append('&');
                    hashData.append('&');
                }
            }
        }
        String queryUrl = query.toString();
        String vnp_SecureHash = VNPayConfig.hmacSHA512(VNPayConfig.secretKey, hashData.toString());
        queryUrl += "&vnp_SecureHash=" + vnp_SecureHash;

        return PaymentResponse.vnpay(VNPayConfig.vnp_PayUrl + "?" + queryUrl);
    }

    private PaymentResponse momoCreatePaymentUrl(BigDecimal amountInput,
                                                UUID transactionId,
                                                boolean mobile) {
        String notifyUrl = callbackUrl + "/booking/callback/momo";
        long date = System.currentTimeMillis();
        String requestId = date + "id";
        String orderId = date + ":" + transactionId.toString();
        String amount = amountInput.toBigInteger().toString();

        String returnUrl = frontendUrl + "/payment-success?transactionId=" + transactionId;
        if (mobile)
            returnUrl = mobileScheme + "/payment/" + transactionId;

        MomoClient.CreateResult result = momoClient.create(
                orderId, requestId, amount, returnUrl, notifyUrl, expireMinutes);
        if (mobile) {
            if (result.deeplink() == null) {
                throw new StatusCodeException("MoMo did not return a deep link", 502);
            }
            return PaymentResponse.momo(result.deeplink());
        }
        // Web has no app to open, so it is sent to MoMo's payment page instead.
        if (result.payUrl() == null) {
            throw new StatusCodeException("MoMo did not return a payment link", 502);
        }
        return new PaymentResponse.RedirectPayment(MOMO, result.payUrl());
    }

    @Override
    public PaymentResponse createBookingPaymentUrl(
            Transaction transaction,
            BookingRequest request
    ) {
        PaymentMethod paymentMethod = request.paymentMethod();
        String pinCode = request.pinCode();
        boolean mobile = request.mobile();

        if (paymentMethod == WALLET) {
            // BookingController checks the PIN before the booking transaction starts
            return PaymentResponse.wallet(chargeWallet(transaction));
        }
        return createPaymentResponse(transaction, paymentMethod, pinCode, mobile);
    }

    @Override
    public PaymentResponse createMedicalTestPaymentUrl(
            Transaction transaction,
            PayMedicalTestRequest request
    ) {
        PaymentMethod paymentMethod = request.paymentMethod();
        String pinCode = request.pinCode();

        return createPaymentResponse(transaction, paymentMethod, pinCode, request.mobile());
    }

    @Override
    public PaymentResponse createHospitalAdmissionPaymentUrl(Transaction transaction,
                                                             PayMedicalTestRequest request) {
        PaymentMethod paymentMethod = request.paymentMethod();
        String pinCode = request.pinCode();

        return createPaymentResponse(transaction, paymentMethod, pinCode, request.mobile());
    }

    @Override
    public PaymentResponse createDischargePaymentUrl(Transaction transaction,
                                                     PayMedicalTestRequest request) {
        if (transaction.getAmount().signum() <= 0) {
            updateTransactionAndBooking(
                    transaction,
                    "CASH",
                    "CASH",
                    TransactionStatus.SUCCESS
            );

            return PaymentResponse.cash(true);
        }

        PaymentMethod paymentMethod = request.paymentMethod();
        String pinCode = request.pinCode();

        return createPaymentResponse(transaction, paymentMethod, pinCode, request.mobile());
    }

    @Override
    public PaymentResponse createTopUpWalletPaymentUrl(
            Transaction transaction,
            PaymentMethod paymentMethod
    ) {
        if (paymentMethod != MOMO && paymentMethod != VNPAY)
            throw new BadRequestException("Invalid payment method", 10032);

        return createPaymentResponse(
                transaction,
                paymentMethod,
                null,
                true
        );
    }

    @Override
    @Transactional
    public String checkVNPayBookingCallback(Map<String, String> vnpParams) {
        return processVNPay(vnpParams, RETURN_URL).redirectUrl();
    }

    @Override
    @Transactional
    public Map<String, String> handleVNPayIpn(Map<String, String> vnpParams) {
        VNPayResult result = processVNPay(vnpParams, IPN);
        Map<String, String> body = new LinkedHashMap<>();
        body.put("RspCode", result.rspCode());
        body.put("Message", result.message());
        return body;
    }

    // What both VNPay entry points answer: the IPN uses the code, the browser return uses the redirect
    private record VNPayResult(String rspCode, String message, String redirectUrl) {
    }

    // Shared by the IPN and the ReturnUrl. Idempotent, so the one that arrives second changes nothing.
    private VNPayResult processVNPay(Map<String, String> vnpParams, String source) {
        Map<String, String> results = new HashMap<>();
        for (Map.Entry<String, String> entry : vnpParams.entrySet()) {
            results.put(
                    URLEncoder.encode(entry.getKey(), StandardCharsets.US_ASCII),
                    URLEncoder.encode(entry.getValue() == null ? "" : entry.getValue(), StandardCharsets.US_ASCII)
            );
        }

        results.remove("vnp_SecureHashType");
        results.remove("vnp_SecureHash");
        String secureHash = VNPayConfig.hashAllFields(results);
        String vnp_SecureHash = vnpParams.get("vnp_SecureHash");
        String failedUrl = frontendUrl + "/payment-failed";

        PaymentEvent event = newPaymentEvent("VNPAY", vnpParams.get("vnp_TxnRef"), null,
                vnpParams.get("vnp_TransactionNo"), vnpParams.get("vnp_Amount"),
                vnpParams.get("vnp_ResponseCode"), vnpParams);
        event.setSource(source);
        event.setMessage(vnpParams.get("vnp_TransactionStatus"));

        // A forged callback must not change any transaction
        if (!signatureMatches(secureHash, vnp_SecureHash)) {
            savePaymentEvent(event, null, REJECTED);
            return new VNPayResult("97", "Invalid signature", failedUrl);
        }

        UUID transactionId = parseTransactionId(vnpParams.get("vnp_OrderInfo"));
        Transaction transaction = transactionId == null
                ? null
                : transactionRepository.findByIdForUpdate(transactionId).orElse(null);
        if (transaction == null) {
            savePaymentEvent(event, transactionId, REJECTED);
            return new VNPayResult("01", "Order not found", failedUrl);
        }
        event.setFee(transaction.getFee() == null ? null : transaction.getFee().toPlainString());

        String origin = transaction.getOrigin() == null ? frontendUrl : transaction.getOrigin();
        String successUrl = origin + "/payment-success?transactionId=" + transaction.getTransactionId();
        failedUrl = origin + "/payment-failed";
        boolean paidResponse = "00".equals(vnpParams.get("vnp_ResponseCode"));

        if (transaction.getStatus() == TransactionStatus.SUCCESS) {
            savePaymentEvent(event, transactionId, DUPLICATE);
            return new VNPayResult("02", "Order already confirmed", successUrl);
        }

        if (!paidResponse) {
            // FAILED is final, so a repeated failure notification changes nothing
            if (transaction.getStatus() == TransactionStatus.FAILED) {
                savePaymentEvent(event, transactionId, DUPLICATE);
            } else {
                updateTransactionAndBooking(transaction, null, null, TransactionStatus.FAILED);
                savePaymentEvent(event, transactionId, FAILED);
            }
            return new VNPayResult("00", "Confirm Success", failedUrl);
        }

        // vnp_Amount is in VND x 100 and includes the gateway fee, like the amount sent when the link was made
        String expectedAmount = transaction.getAmount().add(transaction.getFee())
                .movePointRight(2).toBigInteger().toString();
        if (!expectedAmount.equals(vnpParams.get("vnp_Amount"))) {
            log.warn("VNPay amount mismatch for transaction {}: expected {}, got {}",
                    transactionId, expectedAmount, vnpParams.get("vnp_Amount"));
            savePaymentEvent(event, transactionId, REJECTED);
            return new VNPayResult("04", "Invalid amount", failedUrl);
        }

        String outcome = confirmPayment(transaction, vnpParams.get("vnp_BankCode"), "VNPAY");
        savePaymentEvent(event, transactionId, outcome);
        return new VNPayResult("00", "Confirm Success", SUCCESS.equals(outcome) ? successUrl : failedUrl);
    }

    @Override
    @Transactional
    public boolean checkMomoBookingCallback(Map<String, String> params) throws IOException {
        String accessKey = momoConfig.getAccessKey();
        String amount = params.get("amount");
        String extraData = params.get("extraData");
        String message = params.get("message");
        String orderId = params.get("orderId");
        String orderInfo = params.get("orderInfo");
        String orderType = params.get("orderType");
        String partnerCode = params.get("partnerCode");
        String payType = params.get("payType");
        String requestId = params.get("requestId");
        String responseTime = params.get("responseTime");
        String resultCode = params.get("resultCode");
        String transId = params.get("transId");
        String signatureFromMomo = params.get("signature");

        String signatureRaw = "accessKey=" + accessKey + "&amount=" + amount + "&extraData=" + extraData
                + "&message=" + message + "&orderId=" + orderId + "&orderInfo=" + orderInfo + "&orderType=" + orderType
                + "&partnerCode=" + partnerCode + "&payType=" + payType + "&requestId=" + requestId
                + "&responseTime=" + responseTime + "&resultCode=" + resultCode + "&transId=" + transId;
        String signature;
        try {
            signature = momoConfig.hashSignature(signatureRaw);
        } catch (Exception e) {
            throw new StatusCodeException("Internal server error", 500);
        }

        PaymentEvent event = newPaymentEvent("MOMO", orderId, requestId, transId, amount, resultCode, params);
        event.setSource(IPN);
        event.setMessage(message);

        // A forged callback must not change any transaction
        if (!signatureMatches(signature, signatureFromMomo)) {
            savePaymentEvent(event, null, REJECTED);
            return false;
        }

        // Returns true when the notification is valid and handled, even if the payment failed or came
        // too late, so that MoMo gets 204 and does not retry it
        UUID transactionId = parseTransactionId(orderId);
        Transaction transaction = transactionId == null
                ? null
                : transactionRepository.findByIdForUpdate(transactionId).orElse(null);
        if (transaction == null) {
            savePaymentEvent(event, transactionId, REJECTED);
            return false;
        }

        if (transaction.getStatus() == TransactionStatus.SUCCESS) {
            savePaymentEvent(event, transactionId, DUPLICATE);
            return true;
        }

        event.setFee(transaction.getFee() == null ? null : transaction.getFee().toPlainString());

        if (!"0".equals(resultCode)) {
            // FAILED is final, so a repeated failure notification changes nothing
            if (transaction.getStatus() == TransactionStatus.FAILED) {
                savePaymentEvent(event, transactionId, DUPLICATE);
            } else {
                updateTransactionAndBooking(transaction, null, null, TransactionStatus.FAILED);
                savePaymentEvent(event, transactionId, FAILED);
            }
            return true;
        }

        // Same amount that momoCreatePaymentUrl sent to MoMo
        String expectedAmount = transaction.getAmount().add(transaction.getFee()).toBigInteger().toString();
        if (!expectedAmount.equals(amount)) {
            log.warn("MoMo amount mismatch for transaction {}: expected {}, got {}",
                    transactionId, expectedAmount, amount);
            savePaymentEvent(event, transactionId, REJECTED);
            return false;
        }

        savePaymentEvent(event, transactionId, confirmPayment(transaction, transId, "MOMO"));
        return true;
    }

    // Applies a valid notification of a successful payment and returns the event outcome.
    // A payment that arrives after the transaction expired or failed changes nothing and needs a refund.
    private String confirmPayment(Transaction transaction, String bankCode, String paymentMethod) {
        if (transaction.getStatus() == TransactionStatus.PENDING
                && transaction.getExpiresAt() != null
                && Instant.now().isAfter(transaction.getExpiresAt())) {
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setFailureReason(EXPIRED);
            transactionRepository.save(transaction);
        }
        if (transaction.getStatus() == TransactionStatus.FAILED) {
            return LATE_PAYMENT_NEED_REFUND;
        }

        updateTransactionAndBooking(transaction, bankCode, paymentMethod, TransactionStatus.SUCCESS);
        return transaction.getStatus() == TransactionStatus.SUCCESS ? SUCCESS : LATE_PAYMENT_NEED_REFUND;
    }

    private static PaymentEvent newPaymentEvent(String provider, String orderId, String requestId,
                                                String providerTransId, String amount, String resultCode,
                                                Map<String, String> params) {
        PaymentEvent event = new PaymentEvent();
        event.setProvider(provider);
        event.setOrderId(orderId);
        event.setRequestId(requestId);
        event.setProviderTransId(providerTransId);
        event.setAmount(amount);
        event.setResultCode(resultCode);
        event.setRawPayload(new Gson().toJson(params));
        return event;
    }

    private void savePaymentEvent(PaymentEvent event, UUID transactionId, String outcome) {
        event.setTransactionId(transactionId);
        event.setOutcome(outcome);
        paymentEventRepository.save(event);
        if (LATE_PAYMENT_NEED_REFUND.equals(outcome)) {
            log.warn("{} payment needs a refund: transaction {}, orderId {}, transId {}, amount {}",
                    event.getProvider(), transactionId, event.getOrderId(), event.getProviderTransId(),
                    event.getAmount());
        }
    }

    // Both gateways send the transaction id after the first ':' of the order id or order info
    private static UUID parseTransactionId(String value) {
        String[] parts = value == null ? new String[0] : value.split(":");
        if (parts.length < 2) {
            return null;
        }
        try {
            return UUID.fromString(parts[1]);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean signatureMatches(String expected, String actual) {
        if (expected == null || actual == null)
            return false;
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );
    }

    private PaymentResponse createPaymentResponse(
            Transaction transaction,
            PaymentMethod paymentMethod,
            String pinCode,
            boolean mobile
    ) {
        if (paymentMethod == VNPAY || paymentMethod == MOMO) {
            transaction.setExpiresAt(Instant.now().plus(expireMinutes, ChronoUnit.MINUTES));
            transactionRepository.save(transaction);
        }
        return switch (paymentMethod) {
            case VNPAY -> vnPayCreatePaymentUrl(
                    transaction.getAmount().add(transaction.getFee()),
                    transaction.getTransactionId()
            );
            case MOMO -> momoCreatePaymentUrl(
                    transaction.getAmount().add(transaction.getFee()),
                    transaction.getTransactionId(),
                    mobile
            );
            case WALLET -> PaymentResponse.wallet(paymentWithWallet(transaction, pinCode));
            case CASH -> PaymentResponse.cash(paymentWithCash(transaction));
            default -> throw new BadRequestException("Invalid payment method");
        };
    }

    @Override
    public boolean paymentWithWallet(Transaction transaction,
                                     String pinCode) {
        if (pinCode == null || pinCode.isEmpty())
            throw new BadRequestException("Pin code is required", 10031);

        Account account = transaction.getAccount();
        // Counts wrong attempts and locks the wallet after too many
        if (!walletServices.checkWalletCode(account, pinCode))
            throw new BadRequestException("Invalid pin code", 10014);
        return chargeWallet(transaction);
    }

    private boolean chargeWallet(Transaction transaction) {
        Account account = transaction.getAccount();
        if (account.getBalance().compareTo(transaction.getAmount()) < 0)
            throw new BadRequestException("Not enough balance", 10030);

        updateTransactionAndBooking(
                transaction,
                "WALLET",
                "WALLET",
                TransactionStatus.SUCCESS
        );
        // Nothing is taken from the wallet unless the transaction was really paid (it may be final already)
        if (transaction.getStatus() != TransactionStatus.SUCCESS) {
            throw new BadRequestException("This payment can no longer be completed", 10011);
        }
        account.setBalance(account.getBalance().subtract(transaction.getAmount()));
        accountServices.saveAccount(account);

        return true;
    }

    @Override
    public boolean paymentWithCash(Transaction transaction) {
        updateTransactionAndBooking(
                transaction,
                "CASH",
                "CASH",
                TransactionStatus.SUCCESS
        );
        if (transaction.getStatus() != TransactionStatus.SUCCESS) {
            throw new BadRequestException("This payment can no longer be completed", 10011);
        }

        return true;
    }

    @Override
    public Transaction createMedicalTestTransaction(
            PayMedicalTestRequest request,
            String origin,
            Cashier cashier
    ) {
        try {
            Optional<MedicalTest> optional = medicalTestRepository
                    .findByMedicalTestCodeAndDeletedIsFalse(
                            request.referenceCode()
                    );

            if (optional.isEmpty()) {
                throw new NotFoundException("Not found medical test", 10010);
            }
            MedicalTest medicalTest = optional.get();
            if (medicalTest.getTransaction() != null &&
                    medicalTest.getTransaction().getStatus() == TransactionStatus.SUCCESS
            ) {
                throw new BadRequestException("This medical test has been paid", 10011);
            }

            // An inpatient test already charged on the discharge bill is paid too
            if (medicalTest.getHospitalAdmission() != null
                    && Boolean.TRUE.equals(medicalTest.getHospitalAdmission().getPaidDischargeFee())) {
                throw new BadRequestException("This medical test has been paid", 10011);
            }
            // Kept, so a late notification for the old payment link is still recognised
            supersede(medicalTest.getTransaction());

            Transaction transaction = getMedicalTestTransaction(
                    medicalTest,
                    origin,
                    request.paymentMethod(),
                    cashier
            );
            transaction.setMedicalTest(medicalTest);
            transactionRepository.save(transaction);

            medicalTest.setTransaction(transaction);
            medicalTestRepository.save(medicalTest);

            return transaction;
        } catch (BadRequestException | NotFoundException e) {
            throw e;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            throw new BadRequestException("Error when create transaction", 400);
        }
    }

    @Override
    public Transaction createDischargeTransaction(PayMedicalTestRequest request,
                                                  String origin,
                                                  Cashier cashier) {
        try {
            Optional<HospitalAdmission> optional = hospitalAdmissionRepository
                    .findByHospitalAdmissionCodeAndDeletedIsFalse(
                            "HA" + request.referenceCode().substring(2)
                    );
            if (optional.isEmpty()) {
                throw new NotFoundException("Not found hospital admission", 10010);
            }
            HospitalAdmission hospitalAdmission = optional.get();
            Discharge discharge = dischargeServices
                    .getDischargeByHospitalAdmission(hospitalAdmission);

            // If paid
            if (discharge.getTransaction() != null
                    && discharge.getTransaction().getStatus() == TransactionStatus.SUCCESS
            ) {
                throw new BadRequestException("This hospital admission has been paid", 10011);
            }
            // If exist but not success
            supersede(discharge.getTransaction());

            Transaction transaction = getDischargeTransaction(
                    discharge,
                    origin,
                    request.paymentMethod(),
                    cashier
            );
            transaction.setDischarge(discharge);
            transactionRepository.save(transaction);

            discharge.setTransaction(transaction);
            dischargeServices.saveDischarge(discharge);
            return transaction;
        } catch (BadRequestException | NotFoundException e) {
            throw e;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            throw new BadRequestException("Error when create transaction", 400);
        }
    }

    @Override
    public Transaction createHospitalAdmissionTransaction(PayMedicalTestRequest request,
                                                          String origin,
                                                          Cashier cashier) {
        try {
            Optional<HospitalAdmission> optional = hospitalAdmissionRepository
                    .findByHospitalAdmissionCodeAndDeletedIsFalse(
                            request.referenceCode()
                    );
            if (optional.isEmpty()) {
                throw new NotFoundException("Not found hospital admission", 10010);
            }
            HospitalAdmission hospitalAdmission = optional.get();
            List<Transaction> advanceFees = hospitalAdmission.getTransactions()
                    .stream()
                    .filter(transaction -> transaction.getPaymentType() == PaymentType.ADVANCE_FEE)
                    .toList();
            if (advanceFees.stream().anyMatch(t -> t.getStatus() == TransactionStatus.SUCCESS)) {
                throw new BadRequestException("This hospital admission has been paid", 10011);
            }
            advanceFees.forEach(this::supersede);

            Transaction transaction = getHospitalAdmissionTransaction(
                    hospitalAdmission,
                    origin,
                    request.paymentMethod(),
                    cashier
            );
            transaction.setHospitalAdmission(hospitalAdmission);
            transactionRepository.save(transaction);

            return transaction;
        } catch (BadRequestException | NotFoundException e) {
            throw e;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            throw new BadRequestException("Error when create transaction", 400);
        }
    }

    // Replaces an unpaid transaction by a new one without deleting it. The old payment link may
    // still be paid, and that late notification must find the transaction to record a refund.
    private void supersede(Transaction old) {
        if (old != null && old.getStatus() == TransactionStatus.PENDING) {
            old.setStatus(TransactionStatus.FAILED);
            old.setFailureReason(SUPERSEDED);
            transactionRepository.save(old);
        }
    }

    @Override
    public Transaction createPrescriptionTransaction(PayMedicalTestRequest request,
                                                     String origin,
                                                     Cashier cashier) {
        String code = request.referenceCode().startsWith("RX")
                ? request.referenceCode().substring(2) : request.referenceCode();
        Prescription prescription = prescriptionRepository.findByPrescriptionCodeAndDeletedIsFalse(code)
                .orElseThrow(() -> new BadRequestException("Not found prescription", 10010));
        if (prescription.getMedicalExaminationRecord() == null || prescription.getTotalCost() <= 0) {
            throw new BadRequestException("This prescription does not need a payment", 10012);
        }
        if (prescription.getPharmacist() != null) {
            throw new BadRequestException("Prescription has been dispensed", 10011);
        }
        Transaction old = prescription.getTransaction();
        if (old != null && old.getStatus() == TransactionStatus.SUCCESS) {
            throw new BadRequestException("This prescription has been paid", 10011);
        }
        supersede(old);

        PaymentMethod method = request.paymentMethod();
        Transaction transaction = new Transaction();
        transaction.setCashier(cashier);
        transaction.setAccount(prescription.getMedicalExaminationRecord().getPatientProfile().getAccount());
        transaction.setAmount(BigDecimal.valueOf(prescription.getTotalCost()));
        transaction.setFee(method == PaymentMethod.VNPAY ? Fee.VNPAY_PRESCRIPTION_FEE
                : method == PaymentMethod.MOMO ? Fee.MOMO_PRESCRIPTION_FEE : BigDecimal.ZERO);
        transaction.setOrigin(origin);
        transaction.setPaymentType(PaymentType.PRESCRIPTION);
        transactionRepository.save(transaction);

        prescription.setTransaction(transaction);
        prescriptionRepository.save(prescription);
        return transaction;
    }

    @Override
    @Transactional
    public PaymentResponse patientPayPrescription(String authorization, PayMedicalTestRequest request, String origin) {
        // Cash is taken only at the cashier counter.
        if (request.paymentMethod() == CASH) {
            throw new BadRequestException("Payment method not supported", 10013);
        }
        Account account = accountServices.findAccountByToken(authorization);
        String code = request.referenceCode().startsWith("RX")
                ? request.referenceCode().substring(2) : request.referenceCode();
        Prescription prescription = prescriptionRepository.findByPrescriptionCodeAndDeletedIsFalse(code)
                .orElseThrow(() -> new BadRequestException("Not found prescription", 10010));
        Account owner = prescription.getMedicalExaminationRecord() == null ? null
                : prescription.getMedicalExaminationRecord().getPatientProfile().getAccount();
        if (owner == null || !owner.getUserId().equals(account.getUserId())) {
            throw new BadRequestException("Prescription does not belong to this account", 403);
        }
        Transaction transaction = createPrescriptionTransaction(request, origin, null);
        return createPrescriptionPaymentUrl(transaction, request);
    }

    @Override
    public PaymentResponse createPrescriptionPaymentUrl(Transaction transaction,
                                                        PayMedicalTestRequest request) {
        return createPaymentResponse(transaction, request.paymentMethod(), request.pinCode(), request.mobile());
    }

    @Override
    public HospitalAdmissionInvoiceRequest getInvoicesOfHospitalAdmission(HospitalAdmission hospitalAdmission) {
        if (hospitalAdmission.getRoom() == null || hospitalAdmission.getAdmissionDate() == null) {
            throw new BadRequestException("Hospital admission has not been assigned a room");
        }
        LocalDate today = LocalDate.now(DateCommon.ZONE);

        // Room Fee: one line per stay. After a department transfer, each earlier room is charged for
        // the days up to the transfer day, and the current room from that day.
        List<InvoiceDetailsRequest> details = new ArrayList<>();
        for (DepartmentTransfer transfer : hospitalAdmission.getAcceptedTransfers()) {
            long previousDays = DateCommon.getDaysBetween(
                    transfer.getPreviousRoomStartDate(), transfer.getTransferDate());
            if (previousDays > 0) {
                details.add(InvoiceDetailsRequest.of(
                        roomLabel(transfer.getPreviousRoomType()),
                        BigDecimal.valueOf(previousDays),
                        transfer.getPreviousRoomFee()
                ));
            }
        }
        long days = DateCommon.getDaysBetween(hospitalAdmission.getCurrentRoomStartDate(), today) + 1;
        Room room = hospitalAdmission.getRoom();
        details.add(InvoiceDetailsRequest.of(
                roomLabel(room.getRoomType()),
                BigDecimal.valueOf(days),
                hospitalAdmission.getRoomFee()
        ));

        // Medicine Fee
        details.addAll(treatmentMedicineServices.getTreatmentMedicineInvoices(hospitalAdmission));

        // Inpatient tests that were not paid on their own at the cashier
        for (MedicalTest medicalTest : medicalTestRepository.findByHospitalAdmissionAndDeletedIsFalse(hospitalAdmission)) {
            if (medicalTest.getTransaction() != null
                    && medicalTest.getTransaction().getStatus() == TransactionStatus.SUCCESS) {
                continue;
            }
            String name = medicalTest.getMedicalService() == null
                    ? medicalTest.getMedicalTestCode() : medicalTest.getMedicalService().getServiceName();
            details.add(InvoiceDetailsRequest.of("Xét nghiệm: " + name, BigDecimal.ONE, medicalTest.getPrice()));
        }

        HospitalAdmissionInvoiceRequest invoice = HospitalAdmissionInvoiceRequest.of(
                HospitalAdmissionResponse.from(hospitalAdmission),
                details,
                hospitalAdmission.getPaidFee(),
                "DI" + hospitalAdmission.getHospitalAdmissionCode().substring(2)
        );
        return invoice.withRefundStatus(refundStatusOf(hospitalAdmission, invoice.refundAmount()));
    }

    // Where the money of an advance payment larger than the bill goes
    private static String refundStatusOf(HospitalAdmission hospitalAdmission, BigDecimal refundAmount) {
        if (refundAmount.signum() <= 0) {
            return "NONE";
        }
        Optional<Transaction> refund = hospitalAdmission.getTransactions().stream()
                .filter(t -> t.getPaymentType() == PaymentType.REFUND && t.getStatus() != TransactionStatus.FAILED)
                .max(Comparator.comparing(Transaction::getCreatedAt));
        if (refund.isPresent()) {
            if (refund.get().getStatus() != TransactionStatus.SUCCESS) {
                return MANUAL_REFUND_REQUIRED;
            }
            return "CASH".equals(refund.get().getPaymentMethod()) ? "MANUAL_REFUND_PAID" : "REFUNDED_TO_WALLET";
        }
        Account account = hospitalAdmission.getPatientProfile() == null
                ? null : hospitalAdmission.getPatientProfile().getAccount();
        return hasWallet(account) ? "WILL_REFUND_TO_WALLET" : "WILL_NEED_MANUAL_REFUND";
    }

    private static boolean hasWallet(Account account) {
        return account != null && account.getWalletCreatedAt() != null && account.getBalance() != null;
    }

    // The advance payment was larger than the bill: pay the difference back to the wallet, or note it
    // for the cashier when the patient has no wallet
    private void refundAdvanceSurplus(HospitalAdmission hospitalAdmission, Account account, BigDecimal surplus) {
        Transaction refund = new Transaction();
        refund.setAmount(surplus);
        refund.setFee(BigDecimal.ZERO);
        refund.setPaymentType(PaymentType.REFUND);
        refund.setHospitalAdmission(hospitalAdmission);
        refund.setAccount(account);

        PaymentEvent event = new PaymentEvent();
        event.setProvider("HOSPITAL");
        event.setOrderId(hospitalAdmission.getHospitalAdmissionCode());
        event.setAmount(surplus.toPlainString());
        event.setSource("SYSTEM");

        String outcome;
        if (hasWallet(account)) {
            refund.setPaymentMethod("WALLET");
            transactionRepository.save(refund);
            account.setBalance(account.getBalance().add(surplus));
            accountServices.saveAccount(account);
            refund.setStatus(TransactionStatus.SUCCESS);
            transactionRepository.save(refund);
            outcome = REFUND_TO_WALLET;
        } else {
            refund.setPaymentMethod("CASH");
            refund.setFailureReason(MANUAL_REFUND_REQUIRED);
            transactionRepository.save(refund);
            outcome = MANUAL_REFUND_REQUIRED;
            log.warn("Advance payment surplus of {} for {} must be refunded by hand",
                    surplus, hospitalAdmission.getHospitalAdmissionCode());
        }
        savePaymentEvent(event, refund.getTransactionId(), outcome);
    }

    private static String roomLabel(RoomType roomType) {
        return roomType == RoomType.TREATMENT_ROOM_STANDARD ? "Phòng điều trị thường" : "Phòng dịch vụ";
    }

    private Transaction getHospitalAdmissionTransaction(
            HospitalAdmission hospitalAdmission,
            String origin,
            PaymentMethod paymentMethod,
            Cashier cashier
    ) {
        Account account = null;
        try {
            account = hospitalAdmission
                    .getPatientProfile()
                    .getAccount();
        } catch (Exception e) {
            System.out.println(hospitalAdmission.getHospitalAdmissionId() + ": " + "Not found account");
        }

        Transaction transaction = new Transaction();
        transaction.setCashier(cashier);
        transaction.setAccount(account);
        transaction.setAmount(Fee.HOSPITAL_ADMISSION_FEE);
        BigDecimal fee = paymentMethod == PaymentMethod.WALLET
                ? BigDecimal.ZERO
                : paymentMethod == PaymentMethod.VNPAY
                ? Fee.VNPAY_HOSPITAL_ADMISSION_FEE
                : Fee.MOMO_HOSPITAL_ADMISSION_FEE;
        transaction.setFee(fee);
        transaction.setOrigin(origin);
        transaction.setPaymentType(PaymentType.ADVANCE_FEE);

        return transaction;
    }

    private Transaction getDischargeTransaction(
            Discharge discharge,
            String origin,
            PaymentMethod paymentMethod,
            Cashier cashier
    ) {
        Account account = null;
        HospitalAdmission hospitalAdmission = discharge.getHospitalAdmission();
        try {
            account = hospitalAdmission
                    .getPatientProfile()
                    .getAccount();
        } catch (Exception e) {
            System.out.println(discharge.getDischargeId() + ": " + "Not found account");
        }

        Transaction transaction = new Transaction();
        transaction.setCashier(cashier);
        transaction.setAccount(account);

        HospitalAdmissionInvoiceRequest hospitalAdmissionInvoice = getInvoicesOfHospitalAdmission(
                hospitalAdmission
        );

        BigDecimal totalFee = hospitalAdmissionInvoice.totalFee();
        BigDecimal provisionalFee = hospitalAdmissionInvoice.provisionalFee();
        transaction.setAmount(totalFee);
        BigDecimal fee = paymentMethod == PaymentMethod.WALLET || totalFee.signum() <= 0
                ? BigDecimal.ZERO
                : paymentMethod == PaymentMethod.VNPAY
                ? Fee.VNPAY_HOSPITAL_ADMISSION_FEE
                : Fee.MOMO_HOSPITAL_ADMISSION_FEE;
        transaction.setFee(fee);
        transaction.setOrigin(origin);
        transaction.setPaymentType(PaymentType.DISCHARGE);

        hospitalAdmission.setTotalFee(provisionalFee);
        hospitalAdmissionRepository.save(hospitalAdmission);

        return transaction;
    }

    private Transaction getMedicalTestTransaction(
            MedicalTest medicalTest,
            String origin,
            PaymentMethod paymentMethod,
            Cashier cashier
    ) {
        Account account = null;
        try {
            account = medicalTest
                    .getMedicalExaminationRecord()
                    .getPatientProfile()
                    .getAccount();
        } catch (Exception e) {
            System.out.println(medicalTest.getMedicalTestId() + ": " + "Not found account");
        }

        Transaction transaction = new Transaction();
        transaction.setCashier(cashier);
        transaction.setAccount(account);
        transaction.setAmount(BigDecimal.valueOf(medicalTest.getMedicalService().getPrice()));
        BigDecimal fee = paymentMethod == PaymentMethod.WALLET
                ? BigDecimal.ZERO
                : paymentMethod == PaymentMethod.VNPAY
                ? Fee.VNPAY_MEDICAL_TEST_FEE
                : Fee.MOMO_MEDICAL_TEST_FEE;
        transaction.setFee(fee);
        transaction.setOrigin(origin);
        transaction.setPaymentType(PaymentType.MEDICAL_TEST);

        return transaction;
    }

    private Transaction updateTransactionAndBooking(
            Transaction transaction,
            String bankCode,
            String paymentMethod,
            TransactionStatus status
    ) {
        // SUCCESS and FAILED are final: a later notification must not change them
        if (transaction.getStatus() == TransactionStatus.SUCCESS
                || transaction.getStatus() == TransactionStatus.FAILED) {
            return transaction;
        }
        if (status == TransactionStatus.FAILED) {
            transaction.setStatus(status);
            if (transaction.getFailureReason() == null) {
                transaction.setFailureReason(PAYMENT_FAILED);
            }
            transactionRepository.save(transaction);
            return transaction;
        }
        // Lock the time slots before using them, so two payments cannot take the same place
        // in ascending id order, the same order as at booking time, so two bookings cannot deadlock
        List<Booking> bookings = transaction.getPaymentType() == PaymentType.BOOKING
                ? transaction.getBookings().stream()
                .sorted(Comparator.comparing(b -> b.getTimeSlot().getTimeSlotId()))
                .toList()
                : List.of();
        List<TimeSlot> timeSlots = new ArrayList<>();
        if (transaction.getPaymentType() == PaymentType.BOOKING) {
            for (Booking booking : bookings) {
                TimeSlot timeSlot = timeSlotRepository
                        .findByIdForUpdate(booking.getTimeSlot().getTimeSlotId())
                        .orElseThrow(() -> new StatusCodeException("Time slot not found", 404));
                if (timeSlot.getCurrentSlot() >= timeSlot.getMaxSlot()) {
                    // Should not happen while pending bookings hold their place, but never overbook
                    transaction.setStatus(TransactionStatus.FAILED);
                    transaction.setFailureReason(SLOT_FULL);
                    transactionRepository.save(transaction);
                    return transaction;
                }
                timeSlots.add(timeSlot);
            }
        }

        String method = paymentMethod == null ? "CASH" : paymentMethod;
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setBankCode(method.equals("MOMO") ? "MOMO" : bankCode);
        transaction.setPaymentMethod(method);
        transaction.setMomoTransactionId(method.equals("MOMO") ? bankCode : null);
        transactionRepository.save(transaction);

        // Update Booking
        if (transaction.getPaymentType() == PaymentType.BOOKING) {
            for (int i = 0; i < bookings.size(); i++) {
                Booking booking = bookings.get(i);
                TimeSlot timeSlot = timeSlots.get(i);

                booking.setQueueNumber(timeSlot.getStartNumber() + timeSlot.getCurrentSlot());
                booking.setDeleted(false);
                bookingRepository.save(booking);

                timeSlot.setCurrentSlot(timeSlot.getCurrentSlot() + 1);
                timeSlotRepository.save(timeSlot);
            }
        } else if (transaction.getPaymentType() == PaymentType.TOP_UP) {
            Account account = transaction.getAccount();
            account.setBalance(account.getBalance().add(transaction.getAmount()));
            accountServices.saveAccount(account);
        } else if (transaction.getPaymentType() == PaymentType.ADVANCE_FEE) {
            HospitalAdmission hospitalAdmission = transaction.getHospitalAdmission();
            hospitalAdmission.setState(HospitalAdmissionState.WAITING_FOR_TREATMENT);
            hospitalAdmission.setPaidFee(hospitalAdmission.getPaidFee().add(transaction.getAmount()));
            hospitalAdmissionRepository.save(hospitalAdmission);
        } else if (transaction.getPaymentType() == PaymentType.DISCHARGE) {
            Discharge discharge = transaction.getDischarge();
            HospitalAdmission hospitalAdmission = discharge.getHospitalAdmission();
            hospitalAdmission.setPaidDischargeFee(true);
            hospitalAdmission.setDischargeFee(
                    transaction.getAmount()
            );
            hospitalAdmissionRepository.save(hospitalAdmission);
            if (transaction.getAmount().signum() < 0) {
                refundAdvanceSurplus(hospitalAdmission, transaction.getAccount(), transaction.getAmount().negate());
            }
            eventPublisher.publishEvent(new DischargePaidEvent(transaction.getTransactionId()));
        }

        return transaction;
    }
}