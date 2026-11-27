package org.delcom.ifs25035springbootcashflow.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionTypeFilterTest {

    private Transaction of(TransactionType type) {
        return new Transaction(1, 1, "x", 100L, type, null, LocalDateTime.now());
    }

    @Test
    void allMatchesEverything() {
        assertTrue(TransactionTypeFilter.ALL.matches(of(TransactionType.INCOME)));
        assertTrue(TransactionTypeFilter.ALL.matches(of(TransactionType.EXPENSE)));
    }

    @Test
    void incomeMatchesOnlyIncome() {
        assertTrue(TransactionTypeFilter.INCOME.matches(of(TransactionType.INCOME)));
        assertFalse(TransactionTypeFilter.INCOME.matches(of(TransactionType.EXPENSE)));
    }

    @Test
    void expenseMatchesOnlyExpense() {
        assertTrue(TransactionTypeFilter.EXPENSE.matches(of(TransactionType.EXPENSE)));
        assertFalse(TransactionTypeFilter.EXPENSE.matches(of(TransactionType.INCOME)));
    }

    @Test
    void labelsAreIndonesian() {
        assertEquals("Semua", TransactionTypeFilter.ALL.getLabel());
        assertEquals("Pemasukan", TransactionTypeFilter.INCOME.getLabel());
        assertEquals("Pengeluaran", TransactionTypeFilter.EXPENSE.getLabel());
    }
}