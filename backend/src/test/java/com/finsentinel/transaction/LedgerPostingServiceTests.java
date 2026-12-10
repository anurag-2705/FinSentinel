package com.finsentinel.transaction;

import com.finsentinel.account.entity.Account;
import com.finsentinel.transaction.entity.FinancialTransaction;
import com.finsentinel.transaction.entity.LedgerAccount;
import com.finsentinel.transaction.entity.LedgerEntry;
import com.finsentinel.transaction.entity.LedgerEntryType;
import com.finsentinel.transaction.repository.LedgerAccountRepository;
import com.finsentinel.transaction.repository.LedgerEntryRepository;
import com.finsentinel.transaction.service.LedgerPostingService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LedgerPostingServiceTests {

    @Mock
    private LedgerAccountRepository ledgerAccountRepository;

    @Mock
    private LedgerEntryRepository ledgerEntryRepository;

    @Mock
    private FinancialTransaction transaction;

    @Mock
    private Account sourceAccount;

    @Mock
    private Account destinationAccount;

    @Mock
    private LedgerAccount bankCashLedger;

    @Mock
    private LedgerAccount sourceLedger;

    @Mock
    private LedgerAccount destinationLedger;

    @InjectMocks
    private LedgerPostingService ledgerPostingService;

    private final BigDecimal amount = new BigDecimal("500.00");

    private void stubTransaction() {
        when(transaction.getAmount()).thenReturn(amount);
        when(transaction.getCurrency()).thenReturn("INR");
    }

    private List<LedgerEntry> captureEntries() {

        ArgumentCaptor<LedgerEntry> captor =
                ArgumentCaptor.forClass(LedgerEntry.class);

        verify(ledgerEntryRepository, times(2))
                .save(captor.capture());

        return captor.getAllValues();
    }

    private void assertEntry(
            LedgerEntry entry,
            LedgerAccount expectedLedger,
            LedgerEntryType expectedType
    ) {

        assertSame(transaction, entry.getTransaction());
        assertSame(expectedLedger, entry.getLedgerAccount());
        assertEquals(expectedType, entry.getEntryType());
        assertEquals(amount, entry.getAmount());
        assertEquals("INR", entry.getCurrency());
    }

    @Test
    void shouldPostBalancedEntriesForDeposit() {

        UUID sourceAccountId = UUID.randomUUID();

        stubTransaction();

        when(sourceAccount.getId()).thenReturn(sourceAccountId);

        when(ledgerAccountRepository.findByAccountCode("BANK_CASH"))
                .thenReturn(Optional.of(bankCashLedger));

        when(ledgerAccountRepository.findByAccount_Id(sourceAccountId))
                .thenReturn(Optional.of(sourceLedger));

        ledgerPostingService.postDeposit(transaction, sourceAccount);

        List<LedgerEntry> entries = captureEntries();

        assertEntry(entries.get(0), bankCashLedger, LedgerEntryType.DEBIT);
        assertEntry(entries.get(1), sourceLedger, LedgerEntryType.CREDIT);
    }

    @Test
    void shouldPostBalancedEntriesForWithdrawal() {

        UUID sourceAccountId = UUID.randomUUID();

        stubTransaction();

        when(sourceAccount.getId()).thenReturn(sourceAccountId);

        when(ledgerAccountRepository.findByAccountCode("BANK_CASH"))
                .thenReturn(Optional.of(bankCashLedger));

        when(ledgerAccountRepository.findByAccount_Id(sourceAccountId))
                .thenReturn(Optional.of(sourceLedger));

        ledgerPostingService.postWithdrawal(transaction, sourceAccount);

        List<LedgerEntry> entries = captureEntries();

        assertEntry(entries.get(0), sourceLedger, LedgerEntryType.DEBIT);
        assertEntry(entries.get(1), bankCashLedger, LedgerEntryType.CREDIT);
    }

    @Test
    void shouldPostBalancedEntriesForTransfer() {

        UUID sourceAccountId = UUID.randomUUID();
        UUID destinationAccountId = UUID.randomUUID();

        stubTransaction();

        when(sourceAccount.getId()).thenReturn(sourceAccountId);
        when(destinationAccount.getId()).thenReturn(destinationAccountId);

        when(ledgerAccountRepository.findByAccount_Id(sourceAccountId))
                .thenReturn(Optional.of(sourceLedger));

        when(ledgerAccountRepository.findByAccount_Id(destinationAccountId))
                .thenReturn(Optional.of(destinationLedger));

        ledgerPostingService.postTransfer(
                transaction,
                sourceAccount,
                destinationAccount
        );

        List<LedgerEntry> entries = captureEntries();

        assertEntry(entries.get(0), sourceLedger, LedgerEntryType.DEBIT);
        assertEntry(entries.get(1), destinationLedger, LedgerEntryType.CREDIT);
    }

    @Test
    void shouldPostBalancedEntriesForBeneficiaryTransfer() {

        UUID sourceAccountId = UUID.randomUUID();

        stubTransaction();

        when(sourceAccount.getId()).thenReturn(sourceAccountId);

        when(ledgerAccountRepository.findByAccountCode("BANK_CASH"))
                .thenReturn(Optional.of(bankCashLedger));

        when(ledgerAccountRepository.findByAccount_Id(sourceAccountId))
                .thenReturn(Optional.of(sourceLedger));

        ledgerPostingService.postBeneficiaryTransfer(
                transaction,
                sourceAccount
        );

        List<LedgerEntry> entries = captureEntries();

        assertEntry(entries.get(0), sourceLedger, LedgerEntryType.DEBIT);
        assertEntry(entries.get(1), bankCashLedger, LedgerEntryType.CREDIT);
    }

    @Test
    void shouldThrowExceptionWhenBankCashLedgerIsMissing() {

        when(ledgerAccountRepository.findByAccountCode("BANK_CASH"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> ledgerPostingService.postDeposit(
                        transaction,
                        sourceAccount
                )
        );

        verify(ledgerEntryRepository, never())
                .save(any(LedgerEntry.class));
    }

    @Test
    void shouldThrowExceptionWhenCustomerLedgerIsMissing() {

        UUID sourceAccountId = UUID.randomUUID();

        when(sourceAccount.getId()).thenReturn(sourceAccountId);

        when(ledgerAccountRepository.findByAccountCode("BANK_CASH"))
                .thenReturn(Optional.of(bankCashLedger));

        when(ledgerAccountRepository.findByAccount_Id(sourceAccountId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> ledgerPostingService.postDeposit(
                        transaction,
                        sourceAccount
                )
        );

        verify(ledgerEntryRepository, never())
                .save(any(LedgerEntry.class));
    }

    @Test
    void shouldThrowExceptionWhenTransferDestinationLedgerIsMissing() {

        UUID sourceAccountId = UUID.randomUUID();
        UUID destinationAccountId = UUID.randomUUID();

        when(sourceAccount.getId()).thenReturn(sourceAccountId);
        when(destinationAccount.getId()).thenReturn(destinationAccountId);

        when(ledgerAccountRepository.findByAccount_Id(sourceAccountId))
                .thenReturn(Optional.of(sourceLedger));

        when(ledgerAccountRepository.findByAccount_Id(destinationAccountId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> ledgerPostingService.postTransfer(
                        transaction,
                        sourceAccount,
                        destinationAccount
                )
        );

        verify(ledgerEntryRepository, never())
                .save(any(LedgerEntry.class));
    }
}