package org.delcom.ifs25035springbootcashflow.domain.entity;

public enum TransactionTypeFilter {
    ALL("Semua"),
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran");

    private final String label;

    TransactionTypeFilter(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean matches(Transaction transaction) {
        return this == ALL || transaction.getType().name().equals(name());
    }
}