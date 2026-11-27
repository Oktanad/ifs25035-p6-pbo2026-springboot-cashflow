package org.delcom.ifs25035springbootcashflow.usecase;

import org.delcom.ifs25035springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25035springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25035springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25035springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25035springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25035springbootcashflow.domain.repository.IFinanceAiService;
import org.delcom.ifs25035springbootcashflow.domain.repository.ITransactionRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;

class FinanceAiUseCaseTest {

    /** Repository palsu berbasis Mockito: hanya save(...) yang dipakai use case ini. */
    private static ITransactionRepository fakeRepo(List<Transaction> saved) {
        ITransactionRepository repo = Mockito.mock(ITransactionRepository.class);
        Mockito.when(repo.save(anyInt(), anyString(), anyLong(), any(TransactionType.class), any()))
                .thenAnswer(invocation -> {
                    Transaction t = new Transaction(saved.size() + 1,
                            invocation.getArgument(0), invocation.getArgument(1),
                            invocation.getArgument(2), invocation.getArgument(3),
                            invocation.getArgument(4), LocalDateTime.now());
                    saved.add(t);
                    return t;
                });
        return repo;
    }

    private static IFinanceAiService returning(List<AiGeneratedTransaction> result) {
        return prompt -> result;
    }

    private final AiGeneratedTransaction valid =
            new AiGeneratedTransaction(" Gaji ", 1000L, TransactionType.INCOME);

    @Test
    void generateRejectsBlankPrompt() {
        FinanceAiUseCase uc = new FinanceAiUseCase(returning(List.of(valid)), fakeRepo(new ArrayList<>()));
        assertThrows(ValidationException.class, () -> uc.generateTransactions(null));
        assertThrows(ValidationException.class, () -> uc.generateTransactions("   "));
    }

    @Test
    void generateRejectsNullOrEmptyResult() {
        ITransactionRepository repo = fakeRepo(new ArrayList<>());
        assertThrows(ValidationException.class,
                () -> new FinanceAiUseCase(returning(null), repo).generateTransactions("x"));
        assertThrows(ValidationException.class,
                () -> new FinanceAiUseCase(returning(List.of()), repo).generateTransactions("x"));
    }

    @Test
    void generateReturnsServiceResult() throws DomainException {
        FinanceAiUseCase uc = new FinanceAiUseCase(returning(List.of(valid)), fakeRepo(new ArrayList<>()));
        assertEquals(List.of(valid), uc.generateTransactions("  gaji  "));
    }

    @Test
    void saveStoresAllItemsTrimmed() throws DomainException {
        List<Transaction> store = new ArrayList<>();
        FinanceAiUseCase uc = new FinanceAiUseCase(returning(List.of()), fakeRepo(store));

        List<Transaction> saved = uc.saveGeneratedTransactions(7, List.of(valid,
                new AiGeneratedTransaction("Makan", 20L, TransactionType.EXPENSE)));

        assertEquals(2, saved.size());
        assertEquals("Gaji", saved.get(0).getDescription());
        assertEquals(7, saved.get(0).getUserId());
        assertEquals(TransactionType.EXPENSE, saved.get(1).getType());
        assertEquals(2, store.size());
    }

    @Test
    void saveRejectsNullOrEmptyList() {
        FinanceAiUseCase uc = new FinanceAiUseCase(returning(List.of()), fakeRepo(new ArrayList<>()));
        assertThrows(ValidationException.class, () -> uc.saveGeneratedTransactions(1, null));
        assertThrows(ValidationException.class, () -> uc.saveGeneratedTransactions(1, List.of()));
    }

    @Test
    void saveRejectsInvalidItemsWithoutSavingAnything() {
        List<Transaction> store = new ArrayList<>();
        FinanceAiUseCase uc = new FinanceAiUseCase(returning(List.of()), fakeRepo(store));

        assertThrows(ValidationException.class, () -> uc.saveGeneratedTransactions(1,
                List.of(valid, new AiGeneratedTransaction(null, 5L, TransactionType.INCOME))));
        assertThrows(ValidationException.class, () -> uc.saveGeneratedTransactions(1,
                List.of(new AiGeneratedTransaction("  ", 5L, TransactionType.INCOME))));
        assertThrows(ValidationException.class, () -> uc.saveGeneratedTransactions(1,
                List.of(new AiGeneratedTransaction("a", 0L, TransactionType.INCOME))));
        assertThrows(ValidationException.class, () -> uc.saveGeneratedTransactions(1,
                List.of(new AiGeneratedTransaction("a", 5L, null))));

        assertTrue(store.isEmpty());
    }
}