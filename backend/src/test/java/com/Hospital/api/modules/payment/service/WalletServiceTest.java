package com.Hospital.api.modules.payment.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.dto.request.OpenWalletRequest;
import com.Hospital.api.modules.payment.dto.request.TopUpWalletRequest;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.payment.service.impl.WalletServicesImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private IAccountServices accountServices;
    @Mock
    private IPaymentServices paymentServices;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private WalletServicesImpl service;

    private Account account;

    @BeforeEach
    void setUp() {
        account = new Account();
        account.setWalletLocked(false);
        account.setWalletPin("hash");
        account.setWalletPinCount(0);
        account.setBalance(BigDecimal.TEN);
    }

    @Test
    @DisplayName("A wrong PIN is counted and the wallet locks on the third failure")
    void wrongPin_locksAfterThree() {
        when(passwordEncoder.matches("000000", "hash")).thenReturn(false);

        assertThat(service.checkWalletCode(account, "000000")).isFalse();
        assertThat(service.checkWalletCode(account, "000000")).isFalse();
        assertThat(account.getWalletLocked()).isFalse();
        assertThat(service.checkWalletCode(account, "000000")).isFalse();

        assertThat(account.getWalletLocked()).isTrue();
        assertThatThrownBy(() -> service.checkWalletCode(account, "123456")).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A wrong PIN on an unlocked wallet increments the counter and saves the account")
    void wrongPin_incrementsCounter() {
        when(passwordEncoder.matches("000000", "hash")).thenReturn(false);

        assertThat(service.checkWalletCode(account, "000000")).isFalse();

        assertThat(account.getWalletPinCount()).isEqualTo(1);
        assertThat(account.getWalletLocked()).isFalse();
        verify(accountServices).saveAccount(account);
    }

    @Test
    @DisplayName("Top-up with an invalid payment method creates no transaction")
    void topUp_invalidPaymentMethod() {
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(passwordEncoder.matches("123456", "hash")).thenReturn(true);

        assertThatThrownBy(() -> service.topUpWallet(
                "t", new TopUpWalletRequest("123456", 50000.0, PaymentMethod.WALLET), "o"))
                .isInstanceOf(BadRequestException.class);
        verify(transactionRepository, never()).save(any());
        verify(paymentServices, never()).createTopUpWalletPaymentUrl(any(), any());
    }

    @Test
    @DisplayName("A correct PIN resets the failure counter")
    void correctPin_resetsCounter() {
        account.setWalletPinCount(2);
        when(passwordEncoder.matches("123456", "hash")).thenReturn(true);

        assertThat(service.checkWalletCode(account, "123456")).isTrue();

        assertThat(account.getWalletPinCount()).isZero();
    }

    @Test
    @DisplayName("Opening an already opened wallet is rejected")
    void open_alreadyOpened() {
        when(accountServices.findAccountByToken("t")).thenReturn(account);

        assertThatThrownBy(() -> service.openWallet("t", new OpenWalletRequest("123456", "123456")))
                .isInstanceOf(BadRequestException.class);
        verify(accountServices, never()).saveAccount(any());
    }

    @Test
    @DisplayName("Opening a locked wallet stores the hashed PIN, a zero balance and unlocks it")
    void open_ok() {
        account.setWalletLocked(true);
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(passwordEncoder.encode("123456")).thenReturn("encoded");

        assertThat(service.openWallet("t", new OpenWalletRequest("123456", "123456"))).isTrue();

        assertThat(account.getWalletPin()).isEqualTo("encoded");
        assertThat(account.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(account.getWalletLocked()).isFalse();
        assertThat(account.getWalletCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Reopening a locked wallet that was opened before keeps its balance")
    void open_keepsBalance() {
        account.setWalletLocked(true);
        account.setWalletCreatedAt(java.time.Instant.now());
        account.setBalance(new BigDecimal("500000"));
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(passwordEncoder.encode("123456")).thenReturn("encoded");

        assertThat(service.openWallet("t", new OpenWalletRequest("123456", "123456"))).isTrue();

        assertThat(account.getBalance()).isEqualByComparingTo("500000");
        assertThat(account.getWalletLocked()).isFalse();
    }

    @Test
    @DisplayName("Opening a never-opened wallet gives a zero balance")
    void open_neverOpenedZero() {
        account.setWalletLocked(true);
        account.setWalletCreatedAt(null);
        account.setBalance(new BigDecimal("500000"));
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(passwordEncoder.encode("123456")).thenReturn("encoded");

        service.openWallet("t", new OpenWalletRequest("123456", "123456"));

        assertThat(account.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Top-up with a wrong PIN creates no transaction")
    void topUp_wrongPin() {
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(passwordEncoder.matches("000000", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.topUpWallet(
                "t", new TopUpWalletRequest("000000", 50000.0, PaymentMethod.MOMO), "o"))
                .isInstanceOf(BadRequestException.class);
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Top-up creates a TOP_UP transaction with the gateway fee")
    void topUp_ok() {
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(passwordEncoder.matches("123456", "hash")).thenReturn(true);
        PaymentResponse expected = PaymentResponse.momo("momo://pay");
        when(paymentServices.createTopUpWalletPaymentUrl(any(Transaction.class), any(PaymentMethod.class)))
                .thenReturn(expected);

        PaymentResponse result = service.topUpWallet(
                "t", new TopUpWalletRequest("123456", 50000.0, PaymentMethod.MOMO), "http://app");

        assertThat(result).isSameAs(expected);
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertThat(captor.getValue().getPaymentType()).isEqualTo(PaymentType.TOP_UP);
        assertThat(captor.getValue().getAmount()).isEqualByComparingTo(new BigDecimal("50000"));
        assertThat(captor.getValue().getFee()).isEqualByComparingTo(new BigDecimal("1500"));
    }

    @Test
    @DisplayName("Statistics for an invalid month are rejected")
    void statistic_invalidMonth() {
        assertThatThrownBy(() -> service.getWalletStatistic("t", 13, 2026)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Statistics for an invalid year are rejected")
    void statistic_invalidYear() {
        assertThatThrownBy(() -> service.getWalletStatistic("t", 5, 10000)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.getWalletStatistic("t", 5, 1969)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Wallet info shows a zero balance, not null, before the wallet is opened")
    void walletInfo_zeroBalanceBeforeOpening() {
        account.setBalance(null);
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(transactionRepository.findByCreatedAtBetweenAndAccountAndStatusOrderByCreatedAtDesc(
                any(), any(), any(), any(), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(org.springframework.data.domain.Page.empty());
        when(transactionRepository.findByCreatedAtBetweenAndAccountAndStatusOrderByCreatedAtDesc(
                any(), any(), any(), any())).thenReturn(java.util.List.of());

        assertThat(service.getWalletInfo("t").balance()).isEqualByComparingTo("0");
        assertThat(service.getWalletStatistic("t", 5, 2026).balance()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Checking the PIN by token runs in its own new transaction, so the attempt counter survives a rollback")
    void checkWalletCodeByToken_opensNewTransaction() {
        when(accountServices.findAccountByToken("Bearer t")).thenReturn(account);
        when(passwordEncoder.matches("000000", "hash")).thenReturn(false);
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());

        assertThat(service.checkWalletCode("Bearer t", "000000")).isFalse();

        ArgumentCaptor<TransactionDefinition> definition = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactionManager).getTransaction(definition.capture());
        assertThat(definition.getValue().getPropagationBehavior())
                .isEqualTo(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        verify(transactionManager).commit(any());
        assertThat(account.getWalletPinCount()).isEqualTo(1);
    }
}
