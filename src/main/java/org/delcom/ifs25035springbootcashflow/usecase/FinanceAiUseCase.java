package org.delcom.ifs25035springbootcashflow.usecase;

import org.delcom.ifs25035springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25035springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25035springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25035springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25035springbootcashflow.domain.repository.IFinanceAiService;
import org.delcom.ifs25035springbootcashflow.domain.repository.ITransactionRepository;

import java.util.ArrayList;
import java.util.List;

public class FinanceAiUseCase {

    private final IFinanceAiService aiService;
    private final ITransactionRepository repo;

    public FinanceAiUseCase(IFinanceAiService aiService, ITransactionRepository repo) {
        this.aiService = aiService;
        this.repo = repo;
    }

    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt tidak boleh kosong");
        }
        List<AiGeneratedTransaction> result = aiService.generateTransactions(prompt.trim());
        if (result == null || result.isEmpty()) {
            throw new ValidationException("AI tidak menghasilkan transaksi");
        }
        return result;
    }

    public List<Transaction> saveGeneratedTransactions(int userId, List<AiGeneratedTransaction> items)
            throws DomainException {
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Tidak ada transaksi untuk disimpan");
        }
        // validasi semua dulu, supaya tidak ada yang tersimpan setengah-setengah
        for (AiGeneratedTransaction item : items) {
            validate(item);
        }
        List<Transaction> saved = new ArrayList<>();
        for (AiGeneratedTransaction item : items) {
            saved.add(repo.save(userId, item.description().trim(), item.amount(), item.type(), null));
        }
        return saved;
    }

    private void validate(AiGeneratedTransaction item) throws ValidationException {
        if (item.description() == null || item.description().isBlank()) {
            throw new ValidationException("Keterangan hasil AI tidak boleh kosong");
        }
        if (item.amount() <= 0) {
            throw new ValidationException("Jumlah hasil AI harus lebih dari 0");
        }
        if (item.type() == null) {
            throw new ValidationException("Tipe hasil AI tidak valid");
        }
    }
}