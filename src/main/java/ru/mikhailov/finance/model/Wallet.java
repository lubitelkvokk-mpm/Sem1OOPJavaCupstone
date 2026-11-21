package ru.mikhailov.finance.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Wallet {
    private final String owner;
    private final Set<String> categories = new LinkedHashSet<>();
    private final Map<String, Double> budgets = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();

    public Wallet(String owner) {
        this.owner = owner;
    }

    public String getOwner() {
        return owner;
    }

    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    public Set<String> getCategories() {
        return Collections.unmodifiableSet(categories);
    }

    public Map<String, Double> getBudgets() {
        return Collections.unmodifiableMap(budgets);
    }

    public boolean addCategory(String name) {
        return categories.add(name);
    }

    public boolean removeCategory(String name) {
        boolean removed = categories.remove(name);
        budgets.remove(name);
        return removed;
    }

    public boolean hasCategory(String name) {
        return categories.contains(name);
    }

    public void setBudget(String category, double limit) {
        budgets.put(category, limit);
    }

    public boolean hasBudget(String category) {
        return budgets.containsKey(category);
    }

    public double getBudget(String category) {
        return budgets.getOrDefault(category, 0.0);
    }

    public void removeBudget(String category) {
        budgets.remove(category);
    }

    public void addTransaction(TransactionType type, String category, double amount) {
        addTransaction(type, category, amount, LocalDateTime.now());
    }

    public void addTransaction(TransactionType type, String category, double amount, LocalDateTime time) {
        transactions.add(new Transaction(type, category, amount, time));
        categories.add(category);
    }

    public double totalIncome() {
        return sumBy(TransactionType.INCOME, (String) null);
    }

    public double totalExpense() {
        return sumBy(TransactionType.EXPENSE, (String) null);
    }

    public double balance() {
        return totalIncome() - totalExpense();
    }

    public double sumBy(TransactionType type, String category) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .filter(t -> category == null || t.getCategory().equals(category))
                .mapToDouble(Transaction::getAmount)
                .sum();
    }

    public double sumBy(TransactionType type, Collection<String> categories) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .filter(t -> categories.contains(t.getCategory()))
                .mapToDouble(Transaction::getAmount)
                .sum();
    }

    public Map<String, Double> byCategory(TransactionType type) {
        Map<String, Double> result = new LinkedHashMap<>();
        for (Transaction t : transactions) {
            if (t.getType() == type) {
                result.merge(t.getCategory(), t.getAmount(), Double::sum);
            }
        }
        return result;
    }

    public boolean hasTransactionsIn(String category) {
        return transactions.stream().anyMatch(t -> t.getCategory().equals(category));
    }

    public double spentIn(String category) {
        return sumBy(TransactionType.EXPENSE, category);
    }

    public double remainingBudget(String category) {
        return getBudget(category) - spentIn(category);
    }

    public boolean isBudgetExceeded(String category) {
        return hasBudget(category) && spentIn(category) > getBudget(category);
    }

    public void importFrom(Wallet other) {
        categories.clear();
        budgets.clear();
        transactions.clear();
        categories.addAll(other.getCategories());
        budgets.putAll(other.getBudgets());
        transactions.addAll(other.getTransactions());
    }
}
