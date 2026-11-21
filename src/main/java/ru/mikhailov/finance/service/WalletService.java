package ru.mikhailov.finance.service;

import ru.mikhailov.finance.model.TransactionType;
import ru.mikhailov.finance.model.Wallet;
import ru.mikhailov.finance.util.Money;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class WalletService {
    public static final double BUDGET_WARNING_THRESHOLD = 0.8;

    public List<String> addIncome(Wallet wallet, String category, double amount) {
        wallet.addTransaction(TransactionType.INCOME, category, amount);
        return List.of(String.format("Доход добавлен: %s в категорию «%s». Баланс: %s",
                Money.format(amount), category, Money.format(wallet.balance())));
    }

    public List<String> addExpense(Wallet wallet, String category, double amount) {
        wallet.addTransaction(TransactionType.EXPENSE, category, amount);
        List<String> messages = new ArrayList<>();
        messages.add(String.format("Расход добавлен: %s в категорию «%s». Баланс: %s",
                Money.format(amount), category, Money.format(wallet.balance())));
        if (wallet.hasBudget(category)) {
            double spent = wallet.spentIn(category);
            double budget = wallet.getBudget(category);
            if (spent > budget) {
                messages.add(String.format(
                        "ВНИМАНИЕ: превышен бюджет по категории «%s»: потрачено %s из %s.",
                        category, Money.format(spent), Money.format(budget)));
            } else if (budget > 0 && spent >= budget * BUDGET_WARNING_THRESHOLD) {
                int percent = (int) Math.round(spent / budget * 100);
                messages.add(String.format(
                        "ВНИМАНИЕ: использовано %d%% бюджета по категории «%s».",
                        percent, category));
            }
        }
        if (wallet.balance() < 0) {
            messages.add("ВНИМАНИЕ: расходы превысили доходы, баланс стал отрицательным.");
        }
        return messages;
    }

    public String fullReport(Wallet wallet) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Отчёт по финансам ===\n");
        sb.append("Баланс: ").append(Money.format(wallet.balance())).append('\n');
        sb.append("Общий доход: ").append(Money.format(wallet.totalIncome())).append('\n');
        sb.append("Доходы по категориям:\n");
        appendCategoryMap(sb, wallet.byCategory(TransactionType.INCOME));
        sb.append("Общие расходы: ").append(Money.format(wallet.totalExpense())).append('\n');
        sb.append("Расходы по категориям:\n");
        appendCategoryMap(sb, wallet.byCategory(TransactionType.EXPENSE));
        sb.append("Бюджет по категориям:\n");
        Map<String, Double> budgets = wallet.getBudgets();
        if (budgets.isEmpty()) {
            sb.append("    (бюджеты не установлены)\n");
        } else {
            budgets.forEach((category, limit) -> sb
                    .append("    ")
                    .append(category)
                    .append(": ")
                    .append(Money.format(limit))
                    .append(", Оставшийся бюджет: ")
                    .append(Money.format(limit - wallet.spentIn(category)))
                    .append('\n'));
        }
        return sb.toString();
    }

    public List<String> categoryReport(Wallet wallet, List<String> categories) {
        Map<String, Double> incomeBy = wallet.byCategory(TransactionType.INCOME);
        Map<String, Double> expenseBy = wallet.byCategory(TransactionType.EXPENSE);
        List<String> lines = new ArrayList<>();
        lines.add("=== Отчёт по категориям: " + String.join(", ", categories) + " ===");
        double income = 0.0;
        double expense = 0.0;
        for (String category : categories) {
            boolean found = wallet.hasCategory(category)
                    || incomeBy.containsKey(category)
                    || expenseBy.containsKey(category);
            if (!found) {
                lines.add("Категория «" + category + "» не найдена.");
                continue;
            }
            double inc = incomeBy.getOrDefault(category, 0.0);
            double exp = expenseBy.getOrDefault(category, 0.0);
            income += inc;
            expense += exp;
            lines.add(String.format("    %s: доход %s, расход %s",
                    category, Money.format(inc), Money.format(exp)));
        }
        lines.add(String.format("Итого по выбранным категориям: доход %s, расход %s",
                Money.format(income), Money.format(expense)));
        return lines;
    }

    private void appendCategoryMap(StringBuilder sb, Map<String, Double> map) {
        if (map.isEmpty()) {
            sb.append("    (нет данных)\n");
            return;
        }
        map.forEach((category, value) -> sb
                .append("    ")
                .append(category)
                .append(": ")
                .append(Money.format(value))
                .append('\n'));
    }
}
