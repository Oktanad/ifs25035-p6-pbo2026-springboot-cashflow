package org.delcom.ifs25035springbootcashflow.adapter.ai;

import org.delcom.ifs25035springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25035springbootcashflow.domain.entity.TransactionType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InMemoryFinanceAiServiceTest {

    @Test
    void returnsFixedTransactions() {
        List<AiGeneratedTransaction> result = new InMemoryFinanceAiService().generateTransactions("apa saja");

        assertEquals(2, result.size());
        assertEquals("Gaji bulanan", result.get(0).description());
        assertEquals(5_000_000L, result.get(0).amount());
        assertEquals(TransactionType.INCOME, result.get(0).type());
        assertEquals(TransactionType.EXPENSE, result.get(1).type());
    }
}