package com.finsentinel.transaction;

import com.finsentinel.account.dto.AccountBalanceResponse;
import com.finsentinel.account.entity.Account;
import com.finsentinel.account.entity.AccountStatus;
import com.finsentinel.account.repository.AccountRepository;
import com.finsentinel.transaction.dto.TransferRequest;
import com.finsentinel.transaction.entity.FinancialTransaction;
import com.finsentinel.transaction.entity.TransactionStatus;
import com.finsentinel.transaction.entity.TransactionType;
import com.finsentinel.transaction.repository.FinancialTransactionRepository;
import com.finsentinel.transaction.service.AccountBalanceService;
import com.finsentinel.transaction.service.LedgerPostingService;
import com.finsentinel.transaction.service.TransactionReferenceGenerator;
import com.finsentinel.transaction.service.TransferService;
import com.finsentinel.user.entity.AppUser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceValidationTests {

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
    private com.finsentinel.fraud.service.FraudDetectionService fraudDetectionService;

    @Mock
    private Account sourceAccount;

    @Mock
    private Account destinationAccount;

    @Mock
    private AppUser user;

    @InjectMocks
    private TransferService transferService;

    private UUID userId;
    private UUID sourceId;
    private UUID destinationId;

    private TransferRequest request;

    @BeforeEach
    void setUp() {

        userId = UUID.randomUUID();
        sourceId = UUID.randomUUID();
        destinationId = UUID.randomUUID();

        request = new TransferRequest(
                sourceId,
                destinationId,
                new BigDecimal("500.00"),
                "Test transfer"
        );
    }

    private void stubAccountLookup() {

    when(accountRepository.findByIdAndUser_IdForUpdate(
            any(UUID.class),
            eq(userId)
    )).thenAnswer(invocation -> {

        UUID accountId = invocation.getArgument(0);

        if (accountId.equals(sourceId)) {
            return Optional.of(sourceAccount);
        }

        if (accountId.equals(destinationId)) {
            return Optional.of(destinationAccount);
        }

        return Optional.empty();
    });
}

    private void stubActiveAccounts() {

        when(sourceAccount.getStatus())
                .thenReturn(AccountStatus.ACTIVE);

        when(destinationAccount.getStatus())
                .thenReturn(AccountStatus.ACTIVE);

        when(sourceAccount.getCurrency())
                .thenReturn("INR");

        when(destinationAccount.getCurrency())
                .thenReturn("INR");
    }

    private void stubIdempotencyKeyUnused() {

        when(transactionRepository.findByUser_IdAndIdempotencyKey(
                userId,
                "test-key"
        )).thenReturn(Optional.empty());
    }

    private void stubSufficientBalance() {

        when(accountBalanceService.getBalance(userId, sourceId))
                .thenReturn(new AccountBalanceResponse(
                        sourceId,
                        "FSN123456789",
                        "INR",
                        new BigDecimal("5000.00")
                ));
    }

    private FinancialTransaction createExistingTransaction(
            BigDecimal amount
    ) {

        FinancialTransaction existing = new FinancialTransaction();

        UUID transactionId = UUID.randomUUID();

        ReflectionTestUtils.setField(
                existing,
                "id",
                transactionId
        );

        existing.setTransactionType(TransactionType.TRANSFER);
        existing.setAmount(amount);
        existing.setCurrency("INR");
        existing.setStatus(TransactionStatus.COMPLETED);
        existing.setReferenceNumber("FSN-EXISTING-123");
        existing.setIdempotencyKey("test-key");
        existing.setSourceAccount(sourceAccount);
        existing.setDestinationAccount(destinationAccount);

        return existing;
    }

    @Test
    void shouldRejectNullIdempotencyKey() {

        assertThrows(
                IllegalArgumentException.class,
                () -> transferService.transfer(
                        userId,
                        request,
                        null
                )
        );

        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldRejectBlankIdempotencyKey() {

        assertThrows(
                IllegalArgumentException.class,
                () -> transferService.transfer(
                        userId,
                        request,
                        " "
                )
        );

        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldRejectIdempotencyKeyLongerThan100Characters() {

        String invalidKey = "A".repeat(101);

        assertThrows(
                IllegalArgumentException.class,
                () -> transferService.transfer(
                        userId,
                        request,
                        invalidKey
                )
        );

        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldRejectTransferBetweenSameAccount() {

        TransferRequest sameAccountRequest = new TransferRequest(
                sourceId,
                sourceId,
                new BigDecimal("500.00"),
                "Same account transfer"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> transferService.transfer(
                        userId,
                        sameAccountRequest,
                        "test-key"
                )
        );

        verifyNoInteractions(accountRepository);
    }

    @Test
void shouldRejectTransferWhenAccountIsFrozen() {

    stubAccountLookup();

    when(sourceAccount.getStatus())
            .thenReturn(AccountStatus.FROZEN);

    stubIdempotencyKeyUnused();

    assertThrows(
            IllegalStateException.class,
            () -> transferService.transfer(
                    userId,
                    request,
                    "test-key"
            )
    );

    verify(accountBalanceService, never())
            .getBalance(any(UUID.class), any(UUID.class));

    verify(ledgerPostingService, never())
            .postTransfer(
                    any(FinancialTransaction.class),
                    any(Account.class),
                    any(Account.class)
            );
}

    @Test
    void shouldRejectTransferWhenAccountIsClosed() {

        stubAccountLookup();

        when(sourceAccount.getStatus())
                .thenReturn(AccountStatus.ACTIVE);

        when(destinationAccount.getStatus())
                .thenReturn(AccountStatus.CLOSED);

        stubIdempotencyKeyUnused();

        assertThrows(
                IllegalStateException.class,
                () -> transferService.transfer(
                        userId,
                        request,
                        "test-key"
                )
        );

        verify(accountBalanceService, never())
                .getBalance(any(UUID.class), any(UUID.class));
    }

    @Test
    void shouldRejectTransferWhenCurrenciesDoNotMatch() {

        stubAccountLookup();
        stubActiveAccounts();
        stubIdempotencyKeyUnused();

        when(destinationAccount.getCurrency())
                .thenReturn("USD");

        assertThrows(
                IllegalArgumentException.class,
                () -> transferService.transfer(
                        userId,
                        request,
                        "test-key"
                )
        );

        verify(accountBalanceService, never())
                .getBalance(any(UUID.class), any(UUID.class));
    }

    @Test
    void shouldRejectTransferWhenBalanceIsInsufficient() {

        stubAccountLookup();
        stubActiveAccounts();
        stubIdempotencyKeyUnused();

        when(accountBalanceService.getBalance(userId, sourceId))
                .thenReturn(new AccountBalanceResponse(
                        sourceId,
                        "FSN123456789",
                        "INR",
                        new BigDecimal("100.00")
                ));

        assertThrows(
                IllegalStateException.class,
                () -> transferService.transfer(
                        userId,
                        request,
                        "test-key"
                )
        );

        verify(transactionRepository, never())
                .saveAndFlush(any(FinancialTransaction.class));

        verify(ledgerPostingService, never())
                .postTransfer(
                        any(FinancialTransaction.class),
                        any(Account.class),
                        any(Account.class)
                );
    }

    @Test
    void shouldReturnExistingTransactionForDuplicateRequest() {

        stubAccountLookup();
when(sourceAccount.getId()).thenReturn(sourceId);
when(destinationAccount.getId()).thenReturn(destinationId);
        FinancialTransaction existing =
                createExistingTransaction(new BigDecimal("500.00"));

        when(transactionRepository.findByUser_IdAndIdempotencyKey(
                userId,
                "test-key"
        )).thenReturn(Optional.of(existing));

        var response = transferService.transfer(
                userId,
                request,
                "test-key"
        );

        assertEquals(existing.getId(), response.id());

        assertEquals(
                TransactionStatus.COMPLETED,
                response.status()
        );

        assertEquals(
                new BigDecimal("500.00"),
                response.amount()
        );

        verify(accountBalanceService, never())
                .getBalance(any(UUID.class), any(UUID.class));

        verify(fraudDetectionService, never())
                .assessTransaction(any(UUID.class));

        verify(ledgerPostingService, never())
                .postTransfer(
                        any(FinancialTransaction.class),
                        any(Account.class),
                        any(Account.class)
                );
    }

    @Test
    void shouldRejectIdempotencyKeyUsedForDifferentAmount() {

        stubAccountLookup();

        FinancialTransaction existing =
                createExistingTransaction(new BigDecimal("1000.00"));

        when(transactionRepository.findByUser_IdAndIdempotencyKey(
                userId,
                "test-key"
        )).thenReturn(Optional.of(existing));

        assertThrows(
                IllegalArgumentException.class,
                () -> transferService.transfer(
                        userId,
                        request,
                        "test-key"
                )
        );

        verify(accountBalanceService, never())
                .getBalance(any(UUID.class), any(UUID.class));

        verify(ledgerPostingService, never())
                .postTransfer(
                        any(FinancialTransaction.class),
                        any(Account.class),
                        any(Account.class)
                );
    }
}