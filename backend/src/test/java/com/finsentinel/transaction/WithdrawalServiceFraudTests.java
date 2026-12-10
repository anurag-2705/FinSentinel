package com.finsentinel.transaction;

import com.finsentinel.account.dto.AccountBalanceResponse;
import com.finsentinel.account.entity.Account;
import com.finsentinel.account.entity.AccountStatus;
import com.finsentinel.account.repository.AccountRepository;
import com.finsentinel.fraud.dto.FraudAssessmentResponse;
import com.finsentinel.fraud.entity.FraudDecision;
import com.finsentinel.fraud.service.FraudDetectionService;
import com.finsentinel.transaction.dto.WithdrawalRequest;
import com.finsentinel.transaction.entity.FinancialTransaction;
import com.finsentinel.transaction.entity.TransactionStatus;
import com.finsentinel.transaction.entity.TransactionType;
import com.finsentinel.transaction.repository.FinancialTransactionRepository;
import com.finsentinel.transaction.service.AccountBalanceService;
import com.finsentinel.transaction.service.LedgerPostingService;
import com.finsentinel.transaction.service.TransactionReferenceGenerator;
import com.finsentinel.transaction.service.WithdrawalService;
import com.finsentinel.user.entity.AppUser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WithdrawalServiceFraudTests {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private FinancialTransactionRepository transactionRepository;

    @Mock
    private AccountBalanceService accountBalanceService;

    @Mock
    private LedgerPostingService ledgerPostingService;

    @Mock
    private TransactionReferenceGenerator referenceGenerator;

    @Mock
    private FraudDetectionService fraudDetectionService;

    @Mock
    private Account account;

    @Mock
    private AppUser user;

    @InjectMocks
    private WithdrawalService withdrawalService;

    private UUID userId;
    private UUID accountId;

    private WithdrawalRequest request;

    @BeforeEach
    void setUp() {

        userId = UUID.randomUUID();
        accountId = UUID.randomUUID();

        request = new WithdrawalRequest(
                accountId,
                new BigDecimal("1000.00"),
                "Test withdrawal"
        );

        lenient().when(account.getId()).thenReturn(accountId);
        lenient().when(account.getUser()).thenReturn(user);
        lenient().when(account.getStatus())
                .thenReturn(AccountStatus.ACTIVE);
        lenient().when(account.getCurrency()).thenReturn("INR");

        lenient().when(accountRepository.findByIdAndUser_IdForUpdate(
                accountId,
                userId
        )).thenReturn(Optional.of(account));

        lenient().when(transactionRepository.findByUser_IdAndIdempotencyKey(
                userId,
                "test-key"
        )).thenReturn(Optional.empty());

        lenient().when(accountBalanceService.getBalance(
                userId,
                accountId
        )).thenReturn(new AccountBalanceResponse(
                accountId,
                "FSN123456789",
                "INR",
                new BigDecimal("5000.00")
        ));

        lenient().when(referenceGenerator.generateReference())
                .thenReturn("FSN-TEST-12345678");

        lenient().when(transactionRepository.saveAndFlush(
                any(FinancialTransaction.class)
        )).thenAnswer(invocation -> {

            FinancialTransaction transaction = invocation.getArgument(0);

            ReflectionTestUtils.setField(
                    transaction,
                    "id",
                    UUID.randomUUID()
            );

            return transaction;
        });

        lenient().when(transactionRepository.save(
                any(FinancialTransaction.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void mockFraudDecision(FraudDecision decision) {

        when(fraudDetectionService.assessTransaction(any(UUID.class)))
                .thenAnswer(invocation -> {

                    UUID transactionId = invocation.getArgument(0);

                    return new FraudAssessmentResponse(
                            UUID.randomUUID(),
                            transactionId,
                            20,
                            decision,
                            "Test fraud assessment",
                            List.of(),
                            Instant.now()
                    );
                });
    }

    @Test
    void shouldCompleteWithdrawalWhenFraudDecisionIsAllow() {

        mockFraudDecision(FraudDecision.ALLOW);

        var response = withdrawalService.withdraw(
                userId,
                request,
                "test-key"
        );

        assertEquals(
                TransactionStatus.COMPLETED,
                response.status()
        );

        assertEquals(
                TransactionType.WITHDRAWAL,
                response.transactionType()
        );

        assertEquals(
                new BigDecimal("1000.00"),
                response.amount()
        );

        assertNotNull(response.completedAt());

        verify(accountBalanceService, times(1))
                .getBalance(userId, accountId);

        verify(fraudDetectionService, times(1))
                .assessTransaction(any(UUID.class));

        verify(ledgerPostingService, times(1))
                .postWithdrawal(
                        any(FinancialTransaction.class),
                        eq(account)
                );
    }

    @Test
    void shouldKeepWithdrawalPendingWhenFraudDecisionIsHold() {

        mockFraudDecision(FraudDecision.HOLD);

        var response = withdrawalService.withdraw(
                userId,
                request,
                "test-key"
        );

        assertEquals(
                TransactionStatus.PENDING,
                response.status()
        );

        verify(fraudDetectionService, times(1))
                .assessTransaction(any(UUID.class));

        verify(ledgerPostingService, never())
                .postWithdrawal(
                        any(FinancialTransaction.class),
                        any(Account.class)
                );

        verify(transactionRepository, never())
                .save(any(FinancialTransaction.class));
    }

    @Test
    void shouldRejectWithdrawalWhenFraudDecisionIsBlock() {

        mockFraudDecision(FraudDecision.BLOCK);

        var response = withdrawalService.withdraw(
                userId,
                request,
                "test-key"
        );

        assertEquals(
                TransactionStatus.FAILED,
                response.status()
        );

        verify(fraudDetectionService, times(1))
                .assessTransaction(any(UUID.class));

        verify(ledgerPostingService, never())
                .postWithdrawal(
                        any(FinancialTransaction.class),
                        any(Account.class)
                );

        verify(transactionRepository, times(1))
                .save(any(FinancialTransaction.class));
    }

    @Test
    void shouldReturnExistingTransactionForDuplicateRequest() {

        FinancialTransaction existing = new FinancialTransaction();

        existing.setUser(user);
        existing.setSourceAccount(account);
        existing.setTransactionType(TransactionType.WITHDRAWAL);
        existing.setAmount(new BigDecimal("1000.00"));
        existing.setCurrency("INR");
        existing.setStatus(TransactionStatus.COMPLETED);
        existing.setIdempotencyKey("test-key");
        existing.setReferenceNumber("FSN-EXISTING-123");
        existing.setDescription("Test withdrawal");

        ReflectionTestUtils.setField(
                existing,
                "id",
                UUID.randomUUID()
        );

        when(transactionRepository.findByUser_IdAndIdempotencyKey(
                userId,
                "test-key"
        )).thenReturn(Optional.of(existing));

        var response = withdrawalService.withdraw(
                userId,
                request,
                "test-key"
        );

        assertEquals(
                TransactionStatus.COMPLETED,
                response.status()
        );

        assertEquals(
                "FSN-EXISTING-123",
                response.referenceNumber()
        );

        verify(accountRepository, times(1))
                .findByIdAndUser_IdForUpdate(accountId, userId);

        verify(accountBalanceService, never())
                .getBalance(any(UUID.class), any(UUID.class));

        verify(fraudDetectionService, never())
                .assessTransaction(any(UUID.class));

        verify(ledgerPostingService, never())
                .postWithdrawal(
                        any(FinancialTransaction.class),
                        any(Account.class)
                );
    }

    @Test
    void shouldRejectReusedIdempotencyKeyForDifferentRequest() {

        FinancialTransaction existing = new FinancialTransaction();

        existing.setSourceAccount(account);
        existing.setTransactionType(TransactionType.WITHDRAWAL);
        existing.setAmount(new BigDecimal("500.00"));

        when(transactionRepository.findByUser_IdAndIdempotencyKey(
                userId,
                "test-key"
        )).thenReturn(Optional.of(existing));

        assertThrows(
                IllegalArgumentException.class,
                () -> withdrawalService.withdraw(
                        userId,
                        request,
                        "test-key"
                )
        );

        verify(accountBalanceService, never())
                .getBalance(any(UUID.class), any(UUID.class));

        verify(fraudDetectionService, never())
                .assessTransaction(any(UUID.class));
    }

    @Test
    void shouldRejectWithdrawalWhenBalanceIsInsufficient() {

        when(accountBalanceService.getBalance(
                userId,
                accountId
        )).thenReturn(new AccountBalanceResponse(
                accountId,
                "FSN123456789",
                "INR",
                new BigDecimal("500.00")
        ));

        assertThrows(
                IllegalStateException.class,
                () -> withdrawalService.withdraw(
                        userId,
                        request,
                        "test-key"
                )
        );

        verify(accountBalanceService, times(1))
                .getBalance(userId, accountId);

        verify(fraudDetectionService, never())
                .assessTransaction(any(UUID.class));

        verify(ledgerPostingService, never())
                .postWithdrawal(
                        any(FinancialTransaction.class),
                        any(Account.class)
                );

        verify(transactionRepository, never())
                .saveAndFlush(any(FinancialTransaction.class));
    }

    @Test
    void shouldRejectWithdrawalWhenAccountIsInactive() {

        when(account.getStatus()).thenReturn(AccountStatus.FROZEN);

        assertThrows(
                IllegalStateException.class,
                () -> withdrawalService.withdraw(
                        userId,
                        request,
                        "test-key"
                )
        );

        verify(accountBalanceService, never())
                .getBalance(any(UUID.class), any(UUID.class));

        verify(fraudDetectionService, never())
                .assessTransaction(any(UUID.class));

        verify(ledgerPostingService, never())
                .postWithdrawal(
                        any(FinancialTransaction.class),
                        any(Account.class)
                );
    }

    @Test
    void shouldRejectInvalidIdempotencyKey() {

        assertThrows(
                IllegalArgumentException.class,
                () -> withdrawalService.withdraw(
                        userId,
                        request,
                        null
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> withdrawalService.withdraw(
                        userId,
                        request,
                        ""
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> withdrawalService.withdraw(
                        userId,
                        request,
                        "x".repeat(101)
                )
        );

        verifyNoInteractions(
                accountRepository,
                transactionRepository,
                accountBalanceService,
                fraudDetectionService,
                ledgerPostingService
        );
    }
}