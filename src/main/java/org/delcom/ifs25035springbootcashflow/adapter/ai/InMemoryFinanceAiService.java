package org.delcom.ifs25035springbootcashflow.adapter.ai;

import org.delcom.ifs25035springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25035springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25035springbootcashflow.domain.repository.IFinanceAiService;

import java.util.List;

/** Stub deterministik untuk unit test (tanpa jaringan). */
public class InMemoryFinanceAiService implements IFinanceAiService {

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) {
        return List.of(
                new AiGeneratedTransaction("Gaji bulanan", 5_000_000L, TransactionType.INCOME),
                new AiGeneratedTransaction("Makan siang", 25_000L, TransactionType.EXPENSE));
    }
}