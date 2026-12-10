package com.finsentinel.transaction;

import com.finsentinel.account.entity.Account;
import com.finsentinel.account.entity.AccountStatus;
import com.finsentinel.account.repository.AccountRepository;
import com.finsentinel.fraud.dto.FraudAssessmentResponse;
import com.finsentinel.fraud.entity.FraudDecision;
import com.finsentinel.fraud.service.FraudDetectionService;
import com.finsentinel.transaction.dto.DepositRequest;
import com.finsentinel.transaction.entity.FinancialTransaction;
import com.finsentinel.transaction.entity.TransactionStatus;
import com.finsentinel.transaction.entity.TransactionType;
import com.finsentinel.transaction.repository.FinancialTransactionRepository;
import com.finsentinel.transaction.service.DepositService;
import com.finsentinel.transaction.service.LedgerPostingService;
import com.finsentinel.transaction.service.TransactionReferenceGenerator;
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
class DepositServiceFraudTests {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private FinancialTransactionRepository transactionRepository;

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
    private DepositService depositService;

    private UUID userId;
    private UUID accountId;

    private DepositRequest request;

    @BeforeEach
    void setUp() {

        userId = UUID.randomUUID();
        accountId = UUID.randomUUID();

        request = new DepositRequest(
                accountId,
                new BigDecimal("1000.00"),
                "Test deposit"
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
    void shouldCompleteDepositWhenFraudDecisionIsAllow() {

        mockFraudDecision(FraudDecision.ALLOW);

        var response = depositService.deposit(
                userId,
                request,
                "test-key"
        );

        assertEquals(
                TransactionStatus.COMPLETED,
                response.status()
        );

        assertEquals(
                TransactionType.DEPOSIT,
                response.transactionType()
        );

        assertEquals(
                new BigDecimal("1000.00"),
                response.amount()
        );

        assertNotNull(response.completedAt());

        verify(fraudDetectionService, times(1))
                .assessTransaction(any(UUID.class));

        verify(ledgerPostingService, times(1))
                .postDeposit(
                        any(FinancialTransaction.class),
                        eq(account)
                );
    }

    @Test
    void shouldKeepDepositPendingWhenFraudDecisionIsHold() {

        mockFraudDecision(FraudDecision.HOLD);

        var response = depositService.deposit(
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
                .postDeposit(
                        any(FinancialTransaction.class),
                        any(Account.class)
                );

        verify(transactionRepository, never())
                .save(any(FinancialTransaction.class));
    }

    @Test
    void shouldRejectDepositWhenFraudDecisionIsBlock() {

        mockFraudDecision(FraudDecision.BLOCK);

        var response = depositService.deposit(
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
                .postDeposit(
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
        existing.setDestinationAccount(account);
        existing.setTransactionType(TransactionType.DEPOSIT);
        existing.setAmount(new BigDecimal("1000.00"));
        existing.setCurrency("INR");
        existing.setStatus(TransactionStatus.COMPLETED);
        existing.setIdempotencyKey("test-key");
        existing.setReferenceNumber("FSN-EXISTING-123");
        existing.setDescription("Test deposit");

        ReflectionTestUtils.setField(
                existing,
                "id",
                UUID.randomUUID()
        );

        when(transactionRepository.findByUser_IdAndIdempotencyKey(
                userId,
                "test-key"
        )).thenReturn(Optional.of(existing));

        var response = depositService.deposit(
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

        verify(accountRepository, never())
                .findByIdAndUser_IdForUpdate(any(UUID.class), any(UUID.class));

        verify(fraudDetectionService, never())
                .assessTransaction(any(UUID.class));

        verify(ledgerPostingService, never())
                .postDeposit(
                        any(FinancialTransaction.class),
                        any(Account.class)
                );
    }

    @Test
    void shouldRejectReusedIdempotencyKeyForDifferentRequest() {

        FinancialTransaction existing = new FinancialTransaction();

        existing.setDestinationAccount(account);
        existing.setTransactionType(TransactionType.DEPOSIT);
        existing.setAmount(new BigDecimal("500.00"));

        when(transactionRepository.findByUser_IdAndIdempotencyKey(
                userId,
                "test-key"
        )).thenReturn(Optional.of(existing));

        assertThrows(
                IllegalArgumentException.class,
                () -> depositService.deposit(
                        userId,
                        request,
                        "test-key"
                )
        );

        verify(accountRepository, never())
                .findByIdAndUser_IdForUpdate(any(UUID.class), any(UUID.class));

        verify(fraudDetectionService, never())
                .assessTransaction(any(UUID.class));
    }

    @Test
    void shouldRejectInvalidIdempotencyKey() {

        assertThrows(
                IllegalArgumentException.class,
                () -> depositService.deposit(
                        userId,
                        request,
                        null
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> depositService.deposit(
                        userId,
                        request,
                        ""
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> depositService.deposit(
                        userId,
                        request,
                        "x".repeat(101)
                )
        );

        verifyNoInteractions(
                accountRepository,
                transactionRepository,
                fraudDetectionService,
                ledgerPostingService
        );
    }

    @Test
    void shouldRejectDepositWhenAccountIsInactive() {

        when(account.getStatus()).thenReturn(AccountStatus.FROZEN);

        assertThrows(
                IllegalStateException.class,
                () -> depositService.deposit(
                        userId,
                        request,
                        "test-key"
                )
        );

        verify(fraudDetectionService, never())
                .assessTransaction(any(UUID.class));

        verify(ledgerPostingService, never())
                .postDeposit(
                        any(FinancialTransaction.class),
                        any(Account.class)
                );
    }
}