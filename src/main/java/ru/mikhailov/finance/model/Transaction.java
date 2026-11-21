package ru.mikhailov.finance.model;

import java.time.LocalDateTime;

public class Transaction {
    private final TransactionType type;
    private final String category;
    private final double amount;
    private final LocalDateTime time;

    public Transaction(TransactionType type, String category, double amount, LocalDateTime time) {
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.time = time;
    }

    public TransactionType getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDateTime getTime() {
        return time;
    }
}
