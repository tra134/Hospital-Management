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
                                                 UUID transactionId) throws UnsupportedEncodingException {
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
                                                boolean mobile) throws IOException {
        String notifyUrl = callbackUrl + "/booking/callback/momo";
        OkHttpClient client = new OkHttpClient();

        long date = System.currentTimeMillis();
        String requestId = date + "id";
        String orderId = date + ":" + transactionId.toString();
        String amount = amountInput.toBigInteger().toString();

        String requestType = "captureWallet";
        String returnUrl = frontendUrl + "/payment-success?transactionId=" + transactionId;
        if (mobile)
            returnUrl = mobileScheme + "/payment/" + transactionId;
        String orderInfo = "Thanh toan phieu kham benh Hospital Management";
        String extraData = "ew0KImVtYWlsIjogImh1b25neGRAZ21haWwuY29tIg0KfQ==";

        String signatureRaw = "accessKey=" + momoConfig.getAccessKey() + "&amount=" + amount + "&extraData=" + extraData
                + "&ipnUrl=" + notifyUrl + "&orderId=" + orderId + "&orderInfo=" + orderInfo
                + "&partnerCode=" + momoConfig.getPartnerCode() + "&redirectUrl=" + returnUrl + "&requestId=" + requestId
                + "&requestType=" + requestType;

        String signature = "";
        try {
            signature = momoConfig.hashSignature(signatureRaw);
        } catch (Exception e) {
            throw new StatusCodeException("Internal server error", 500);
        }

        JsonObject json = new JsonObject();
        json.addProperty("partnerCode", momoConfig.getPartnerCode());
        json.addProperty("partnerName", "Test");
        json.addProperty("storeId", momoConfig.getPartnerCode());
        json.addProperty("requestId", requestId);
        json.addProperty("amount", amount);
        json.addProperty("orderId", orderId);
        json.addProperty("orderInfo", orderInfo);
        json.addProperty("redirectUrl", returnUrl);
        json.addProperty("ipnUrl", notifyUrl);
        json.addProperty("lang", "vi");
        json.addProperty("extraData", extraData);
        json.addProperty("requestType", requestType);
        json.addProperty("signature", signature);
        // Not part of the signature; MoMo expects a number of minutes
        json.addProperty("orderExpireTime", expireMinutes);

        String jsonData = json.toString();
        log.debug("MoMo create request: {}", jsonData);
        MediaType mediaType = MediaType.parse("application/json; charset=utf-8");
        RequestBody body = RequestBody.create(jsonData, mediaType);
        Request request = new Request.Builder()
                .url("https://test-payment.momo.vn/v2/gateway/api/create")
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new StatusCodeException("Internal server error", 500);
            }

            JsonObject jsonObject = new Gson().fromJson(response.body().string(), JsonObject.class);
            if (mobile) {
                return PaymentResponse.momo(jsonObject.get("deeplink").getAsString());
            }
            // Web has no app to open, so it is sent to MoMo's payment page instead.
            return new PaymentResponse.RedirectPayment(MOMO, jsonObject.get("payUrl").getAsString());
        }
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
        Map<String, String> results = new HashMap<>();
        List<String> keys = vnpParams.keySet().stream().toList();
        for (String key : keys) {
            results.put(
                    URLEncoder.encode(key, StandardCharsets.US_ASCII),
                    URLEncoder.encode(vnpParams.get(key), StandardCharsets.US_ASCII)
            );
        }

        results.remove("vnp_SecureHashType");
        results.remove("vnp_SecureHash");
        String secureHash = VNPayConfig.hashAllFields(results);
        String vnp_SecureHash = vnpParams.get("vnp_SecureHash");

        PaymentEvent event = newPaymentEvent("VNPAY", vnpParams.get("vnp_TxnRef"), null,
                vnpParams.get("vnp_TransactionNo"), vnpParams.get("vnp_Amount"),
                vnpParams.get("vnp_ResponseCode"), vnpParams);

        // A forged callback must not change any transaction
        if (!signatureMatches(secureHash, vnp_SecureHash)) {
            savePaymentEvent(event, null, REJECTED);
            return frontendUrl + "/payment-failed";
        }

        UUID transactionId = parseTransactionId(vnpParams.get("vnp_OrderInfo"));
        Transaction transaction = transactionId == null
                ? null
                : transactionRepository.findByIdForUpdate(transactionId).orElse(null);
        if (transaction == null) {
            savePaymentEvent(event, transactionId, REJECTED);
            return frontendUrl + "/payment-failed";
        }

        String origin = transaction.getOrigin() == null ? frontendUrl : transaction.getOrigin();
        String successUrl = origin + "/payment-success?transactionId=" + transaction.getTransactionId();
        String failedUrl = origin + "/payment-failed";

        if (transaction.getStatus() == TransactionStatus.SUCCESS) {
            savePaymentEvent(event, transactionId, DUPLICATE);
            return successUrl;
        }

        if (!"00".equals(vnpParams.get("vnp_ResponseCode"))) {
            updateTransactionAndBooking(transaction, null, null, TransactionStatus.FAILED);
            savePaymentEvent(event, transactionId, FAILED);
            return failedUrl;
        }

        String outcome = confirmPayment(transaction, vnpParams.get("vnp_BankCode"), "VNPAY");
        savePaymentEvent(event, transactionId, outcome);
        return SUCCESS.equals(outcome) ? successUrl : failedUrl;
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

        if (!"0".equals(resultCode)) {
            updateTransactionAndBooking(transaction, null, null, TransactionStatus.FAILED);
            savePaymentEvent(event, transactionId, FAILED);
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
        try {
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
        } catch (IOException e) {
            throw new StatusCodeException("Can't create payment. Internal Server Error", 500);
        }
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

        account.setBalance(account.getBalance().subtract(transaction.getAmount()));

        updateTransactionAndBooking(
                transaction,
                "WALLET",
                "WALLET",
                TransactionStatus.SUCCESS
        );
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
                throw new BadRequestException("Not found medical test", 10010);
            }
            MedicalTest medicalTest = optional.get();
            if (medicalTest.getTransaction() != null &&
                    medicalTest.getTransaction().getStatus() == TransactionStatus.SUCCESS
            ) {
                throw new BadRequestException("This medical test has been paid", 10011);
            }

            UUID oldTransactionId = medicalTest.getTransaction() != null ?
                    medicalTest.getTransaction().getTransactionId() : null;
            if (oldTransactionId != null)
                transactionRepository.deleteById(oldTransactionId);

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
        } catch (BadRequestException e) {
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
                throw new BadRequestException("Not found hospital admission", 10010);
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
            if (discharge.getTransaction() != null) {
                transactionRepository.deleteById(
                        discharge.getTransaction()
                                .getTransactionId()
                );
            }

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
        } catch (BadRequestException e) {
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
                throw new BadRequestException("Not found hospital admission", 10010);
            }
            HospitalAdmission hospitalAdmission = optional.get();
            List<Transaction> transactionList = hospitalAdmission.getTransactions()
                    .stream()
                    .filter(transaction -> transaction.getPaymentType() == PaymentType.ADVANCE_FEE)
                    .toList();
            Transaction oldTransaction = transactionList.isEmpty() ? null : transactionList.get(0);

            if (oldTransaction != null && oldTransaction.getStatus() == TransactionStatus.SUCCESS) {
                throw new BadRequestException("This hospital admission has been paid", 10011);
            } else if (oldTransaction != null) {
                transactionRepository.deleteById(oldTransaction.getTransactionId());
            }

            Transaction transaction = getHospitalAdmissionTransaction(
                    hospitalAdmission,
                    origin,
                    request.paymentMethod(),
                    cashier
            );
            transaction.setHospitalAdmission(hospitalAdmission);
            transactionRepository.save(transaction);

            return transaction;
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            throw new BadRequestException("Error when create transaction", 400);
        }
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

        return HospitalAdmissionInvoiceRequest.of(
                HospitalAdmissionResponse.from(hospitalAdmission),
                details,
                hospitalAdmission.getPaidFee(),
                "DI" + hospitalAdmission.getHospitalAdmissionCode().substring(2)
        );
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
        if (transaction.getStatus() == TransactionStatus.SUCCESS) {
            return transaction;
        }
        if (status == TransactionStatus.FAILED) {
            transaction.setStatus(status);
            transactionRepository.save(transaction);
            return transaction;
        }
        // Lock the time slots before using them, so two payments cannot take the same place
        List<TimeSlot> timeSlots = new ArrayList<>();
        if (transaction.getPaymentType() == PaymentType.BOOKING) {
            for (Booking booking : transaction.getBookings()) {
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
            List<Booking> bookings = transaction.getBookings();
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
            eventPublisher.publishEvent(new DischargePaidEvent(transaction.getTransactionId()));
        }

        return transaction;
    }
}