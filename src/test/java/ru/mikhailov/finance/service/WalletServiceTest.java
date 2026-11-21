package ru.mikhailov.finance.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.mikhailov.finance.model.TransactionType;
import ru.mikhailov.finance.model.Wallet;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalletServiceTest {

    private WalletService service;
    private Wallet wallet;

    @BeforeEach
    void setUp() {
        service = new WalletService();
        wallet = new Wallet("alice");
    }

    @Test
    void addIncome_updatesBalance() {
        List<String> messages = service.addIncome(wallet, "Зарплата", 20000);
        assertEquals(20000.0, wallet.balance());
        assertEquals(1, messages.size());
        assertTrue(messages.get(0).contains("20,000.0"));
    }

    @Test
    void addExpense_budgetExceeded_warns() {
        wallet.addCategory("Еда");
        wallet.setBudget("Еда", 4000);
        List<String> messages = service.addExpense(wallet, "Еда", 5000);
        assertTrue(messages.stream().anyMatch(m -> m.contains("превышен бюджет")));
    }

    @Test
    void addExpense_budgetNearLimit_warns() {
        wallet.addCategory("Еда");
        wallet.setBudget("Еда", 1000);
        List<String> messages = service.addExpense(wallet, "Еда", 800);
        assertTrue(messages.stream().anyMatch(m -> m.contains("80%")));
    }

    @Test
    void addExpense_smallSpend_noBudgetWarning() {
        wallet.addCategory("Еда");
        wallet.setBudget("Еда", 10000);
        service.addIncome(wallet, "Зарплата", 50000);
        List<String> messages = service.addExpense(wallet, "Еда", 100);
        assertFalse(messages.stream().anyMatch(m -> m.contains("ВНИМАНИЕ")));
    }

    @Test
    void addExpense_negativeBalance_warns() {
        List<String> messages = service.addExpense(wallet, "Еда", 100);
        assertTrue(messages.stream().anyMatch(m -> m.contains("расходы превысили доходы")));
    }

    @Test
    void fullReport_containsTotalsAndBudgets() {
        service.addIncome(wallet, "Зарплата", 20000);
        wallet.addCategory("Еда");
        wallet.setBudget("Еда", 4000);
        service.addExpense(wallet, "Еда", 800);
        String report = service.fullReport(wallet);
        assertTrue(report.contains("Общий доход: 20,000.0"));
        assertTrue(report.contains("Общие расходы: 800.0"));
        assertTrue(report.contains("Еда: 4,000.0, Оставшийся бюджет: 3,200.0"));
    }

    @Test
    void categoryReport_selectedCategories() {
        wallet.addTransaction(TransactionType.EXPENSE, "Еда", 800);
        wallet.addTransaction(TransactionType.EXPENSE, "Такси", 1500);
        List<String> lines = service.categoryReport(wallet, List.of("Еда", "Такси"));
        assertTrue(lines.stream().anyMatch(l -> l.contains("Еда: доход 0.0, расход 800.0")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("расход 2,300.0")));
    }

    @Test
    void categoryReport_unknownCategory_notifies() {
        List<String> lines = service.categoryReport(wallet, List.of("НетТакой"));
        assertTrue(lines.stream().anyMatch(l -> l.contains("не найдена")));
    }
}
