package ru.mikhailov.finance.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalletTest {

    private final Wallet wallet = new Wallet("alice");

    @Test
    void addIncome_increasesBalance() {
        wallet.addTransaction(TransactionType.INCOME, "Зарплата", 20000);
        assertEquals(20000.0, wallet.balance());
    }

    @Test
    void addExpense_decreasesBalance() {
        wallet.addTransaction(TransactionType.INCOME, "Зарплата", 20000);
        wallet.addTransaction(TransactionType.EXPENSE, "Еда", 300);
        assertEquals(19700.0, wallet.balance());
    }

    @Test
    void totalIncomeAndExpense_areCalculated() {
        wallet.addTransaction(TransactionType.INCOME, "Зарплата", 20000);
        wallet.addTransaction(TransactionType.INCOME, "Бонус", 3000);
        wallet.addTransaction(TransactionType.EXPENSE, "Еда", 300);
        wallet.addTransaction(TransactionType.EXPENSE, "Такси", 1500);
        assertEquals(23000.0, wallet.totalIncome());
        assertEquals(1800.0, wallet.totalExpense());
    }

    @Test
    void byCategory_groupsTransactions() {
        wallet.addTransaction(TransactionType.EXPENSE, "Еда", 300);
        wallet.addTransaction(TransactionType.EXPENSE, "Еда", 500);
        wallet.addTransaction(TransactionType.EXPENSE, "Такси", 1500);
        Map<String, Double> byCategory = wallet.byCategory(TransactionType.EXPENSE);
        assertEquals(800.0, byCategory.get("Еда"));
        assertEquals(1500.0, byCategory.get("Такси"));
        assertEquals(2, byCategory.size());
    }

    @Test
    void sumBySelectedCategories() {
        wallet.addTransaction(TransactionType.EXPENSE, "Еда", 300);
        wallet.addTransaction(TransactionType.EXPENSE, "Такси", 1500);
        wallet.addTransaction(TransactionType.EXPENSE, "Развлечения", 3000);
        double sum = wallet.sumBy(TransactionType.EXPENSE, List.of("Еда", "Такси"));
        assertEquals(1800.0, sum);
    }

    @Test
    void addTransaction_registersCategory() {
        wallet.addTransaction(TransactionType.INCOME, "Зарплата", 100);
        assertTrue(wallet.hasCategory("Зарплата"));
    }

    @Test
    void addCategory_and_removeCategory() {
        assertTrue(wallet.addCategory("Еда"));
        assertTrue(wallet.hasCategory("Еда"));
        assertFalse(wallet.addCategory("Еда"));
        assertTrue(wallet.removeCategory("Еда"));
        assertFalse(wallet.hasCategory("Еда"));
    }

    @Test
    void removeCategory_alsoRemovesBudget() {
        wallet.addCategory("Еда");
        wallet.setBudget("Еда", 4000);
        wallet.removeCategory("Еда");
        assertFalse(wallet.hasBudget("Еда"));
    }

    @Test
    void setBudget_and_remainingBudget() {
        wallet.addCategory("Еда");
        wallet.setBudget("Еда", 4000);
        wallet.addTransaction(TransactionType.EXPENSE, "Еда", 800);
        assertEquals(3200.0, wallet.remainingBudget("Еда"));
        assertFalse(wallet.isBudgetExceeded("Еда"));
    }

    @Test
    void isBudgetExceeded_whenSpentMoreThanLimit() {
        wallet.addCategory("Еда");
        wallet.setBudget("Еда", 4000);
        wallet.addTransaction(TransactionType.EXPENSE, "Еда", 5000);
        assertTrue(wallet.isBudgetExceeded("Еда"));
        assertEquals(-1000.0, wallet.remainingBudget("Еда"));
    }

    @Test
    void removeBudget() {
        wallet.addCategory("Еда");
        wallet.setBudget("Еда", 4000);
        wallet.removeBudget("Еда");
        assertFalse(wallet.hasBudget("Еда"));
    }
}
