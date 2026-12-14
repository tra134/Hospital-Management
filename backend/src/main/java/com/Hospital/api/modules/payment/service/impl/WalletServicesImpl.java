package com.Hospital.api.modules.payment.service.impl;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.payment.constant.Fee;
import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.dto.request.OpenWalletRequest;
import com.Hospital.api.modules.payment.dto.request.TopUpWalletRequest;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.payment.dto.response.TransactionInfoResponse;
import com.Hospital.api.modules.payment.dto.response.WalletChartResponse;
import com.Hospital.api.modules.payment.dto.response.WalletInfoResponse;
import com.Hospital.api.modules.payment.dto.response.WalletStatisticResponse;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import com.Hospital.api.modules.payment.service.IWalletServices;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class WalletServicesImpl implements IWalletServices {
    private static final int MAX_PIN_ATTEMPTS = 3;

    private final IAccountServices accountServices;
    private final IPaymentServices paymentServices;
    private final PasswordEncoder passwordEncoder;
    private final TransactionRepository transactionRepository;
    // Calling the Account overload through "this" skips the Spring proxy, so its REQUIRES_NEW would
    // never apply on the token path. The template opens the new transaction explicitly instead.
    private final TransactionTemplate newTransaction;

    public WalletServicesImpl(
            IAccountServices accountServices,
            IPaymentServices paymentServices,
            PasswordEncoder passwordEncoder,
            TransactionRepository transactionRepository,
            PlatformTransactionManager transactionManager
    ) {
        this.accountServices = accountServices;
        this.paymentServices = paymentServices;
        this.passwordEncoder = passwordEncoder;
        this.transactionRepository = transactionRepository;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    // A wrong PIN must not undo the attempt counter
    @Transactional(noRollbackFor = BadRequestException.class)
    public PaymentResponse topUpWallet(String authorization, TopUpWalletRequest request, String origin) {
        Account account = accountServices.findAccountByToken(authorization);

        if (!checkWalletCode(account, request.pincode())) {
            throw new BadRequestException("Pin code isn't correct", 10014);
        }
        if (request.amount() == null || request.amount() <= 0) {
            throw new BadRequestException("Amount must be positive", 10115);
        }
        if (request.paymentMethod() != PaymentMethod.MOMO && request.paymentMethod() != PaymentMethod.VNPAY) {
            throw new BadRequestException("Invalid payment method", 10032);
        }

        Transaction transaction = new Transaction();
        transaction.setAccount(account);
        transaction.setAmount(BigDecimal.valueOf(request.amount()));
        transaction.setFee(request.paymentMethod() == PaymentMethod.MOMO
                ? Fee.MOMO_TOP_UP_WALLET_FEE
                : Fee.VNPAY_TOP_UP_WALLET_FEE);
        transaction.setOrigin(origin);
        transaction.setPaymentType(PaymentType.TOP_UP);
        transactionRepository.save(transaction);

        return paymentServices.createTopUpWalletPaymentUrl(transaction, request.paymentMethod());
    }

    @Override
    public boolean openWallet(String authorization, OpenWalletRequest request) {
        if (!request.pinCode().equals(request.rePinCode())) {
            throw new BadRequestException("Pin code and re-pin code must be the same", 10112);
        }

        Account account = accountServices.findAccountByToken(authorization);
        if (!account.getWalletLocked()) {
            throw new BadRequestException("Wallet is already opened", 10113);
        }

        account.setWalletPin(passwordEncoder.encode(request.pinCode()));
        if (account.getWalletCreatedAt() == null) {
            account.setBalance(BigDecimal.ZERO);
        }
        account.setWalletLocked(false);
        account.setWalletCreatedAt(Instant.now());
        accountServices.saveAccount(account);
        return true;
    }

    @Override
    public boolean checkWalletCode(String authorization, String code) {
        Account account = accountServices.findAccountByToken(authorization);
        return Boolean.TRUE.equals(newTransaction.execute(status -> checkWalletCode(account, code)));
    }

    @Override
    // Own transaction, so the attempt counter is kept even when the caller's payment rolls back
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean checkWalletCode(Account account, String code) {
        if (account.getWalletLocked()) {
            throw new BadRequestException("Wallet is locked", 10113);
        }

        if (!passwordEncoder.matches(code, account.getWalletPin())) {
            account.setWalletPinCount(account.getWalletPinCount() + 1);
            if (account.getWalletPinCount() >= MAX_PIN_ATTEMPTS) {
                account.setWalletLocked(true);
            }
            accountServices.saveAccount(account);
            return false;
        }

        account.setWalletPinCount(0);
        accountServices.saveAccount(account);
        return true;
    }

    @Override
    public WalletInfoResponse getWalletInfo(String authorization) {
        Account account = accountServices.findAccountByToken(authorization);

        YearMonth thisMonth = YearMonth.now(DateCommon.ZONE);
        Instant start = startOf(thisMonth);
        Instant end = endOf(thisMonth);

        BigDecimal totalThisMonth = transactionRepository
                .sumAmountByCreatedAtBetweenAndAccount(start, end, account, TransactionStatus.SUCCESS);

        List<TransactionInfoResponse> last5Transactions = transactionRepository
                .findByCreatedAtBetweenAndAccountAndStatusOrderByCreatedAtDesc(
                        start, end, account, TransactionStatus.SUCCESS, PageRequest.of(0, 5))
                .stream()
                .map(TransactionInfoResponse::from)
                .toList();

        return new WalletInfoResponse(
                account.getPhoneNumber(),
                account.getFullName(),
                account.getWalletCreatedAt(),
                account.getBalance() == null ? BigDecimal.ZERO : account.getBalance(),
                totalThisMonth == null ? BigDecimal.ZERO : totalThisMonth,
                last5Transactions
        );
    }

    @Override
    public WalletStatisticResponse getWalletStatistic(String authorization, int month, int year) {
        if (month < 1 || month > 12) {
            throw new BadRequestException("Invalid month");
        }
        if (year < 1970 || year > 9999) {
            throw new BadRequestException("Invalid year");
        }
        Account account = accountServices.findAccountByToken(authorization);
        YearMonth yearMonth = YearMonth.of(year, month);

        List<Transaction> transactions = transactionRepository
                .findByCreatedAtBetweenAndAccountAndStatusOrderByCreatedAtDesc(
                        startOf(yearMonth), endOf(yearMonth), account, TransactionStatus.SUCCESS);

        Map<PaymentType, Integer> paymentTypeCount = new EnumMap<>(PaymentType.class);
        for (PaymentType type : List.of(PaymentType.TOP_UP, PaymentType.MEDICAL_TEST, PaymentType.REFUND,
                PaymentType.BOOKING, PaymentType.ADVANCE_FEE)) {
            paymentTypeCount.put(type, 0);
        }
        for (Transaction transaction : transactions) {
            paymentTypeCount.computeIfPresent(transaction.getPaymentType(), (type, count) -> count + 1);
        }

        return new WalletStatisticResponse(
                account.getBalance() == null ? BigDecimal.ZERO : account.getBalance(),
                month,
                year,
                paymentTypeCount.entrySet().stream()
                        .map(entry -> new WalletChartResponse(entry.getKey(), entry.getValue()))
                        .toList(),
                transactions.stream().map(TransactionInfoResponse::from).toList()
        );
    }

    private static Instant startOf(YearMonth month) {
        return month.atDay(1).atStartOfDay(DateCommon.ZONE).toInstant();
    }

    private static Instant endOf(YearMonth month) {
        LocalDate firstOfNext = month.plusMonths(1).atDay(1);
        return firstOfNext.atStartOfDay(DateCommon.ZONE).toInstant().minusMillis(1);
    }
}
