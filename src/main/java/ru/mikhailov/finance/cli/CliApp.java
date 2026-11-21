package ru.mikhailov.finance.cli;

import ru.mikhailov.finance.model.Transaction;
import ru.mikhailov.finance.model.TransactionType;
import ru.mikhailov.finance.model.Wallet;
import ru.mikhailov.finance.service.AuthService;
import ru.mikhailov.finance.service.WalletService;
import ru.mikhailov.finance.storage.WalletFileStorage;
import ru.mikhailov.finance.util.Money;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class CliApp {
    private final AuthService authService;
    private final WalletService walletService;
    private final WalletFileStorage storage;
    private final Scanner scanner;
    private Wallet wallet;

    public CliApp(AuthService authService, WalletService walletService,
                  WalletFileStorage storage, Scanner scanner) {
        this.authService = authService;
        this.walletService = walletService;
        this.storage = storage;
        this.scanner = scanner;
    }

    public void run() {
        System.out.println("Добро пожаловать в приложение для управления личными финансами!");
        System.out.println("Введите 'help' для списка команд.");
        while (scanner.hasNextLine()) {
            System.out.print("> ");
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }
            if (!handle(line)) {
                break;
            }
        }
        if (authService.isAuthenticated()) {
            saveWallet();
            System.out.println("Данные кошелька сохранены.");
        }
    }

    private boolean handle(String line) {
        List<String> parts = List.of(line.split("\\s+"));
        String command = parts.get(0).toLowerCase();
        try {
            switch (command) {
                case "help" -> printHelp();
                case "register" -> doRegister(parts);
                case "login" -> doLogin(parts);
                case "logout" -> doLogout();
                case "add" -> doAdd(parts);
                case "category" -> doCategory(parts);
                case "budget" -> doBudget(parts);
                case "stats" -> doStats(parts);
                case "report" -> doReport(parts);
                case "history" -> doHistory();
                case "export" -> doExport(parts);
                case "import" -> doImport(parts);
                case "exit" -> {
                    doExit();
                    return false;
                }
                default -> System.out.println(
                        "Неизвестная команда: " + command + ". Введите 'help' для списка команд.");
            }
        } catch (CliException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
        return true;
    }

    private void doRegister(List<String> parts) {
        if (authService.isAuthenticated()) {
            throw new CliException("Сначала выполните logout.");
        }
        requireArgs(parts, 3, "register <login> <password>");
        String login = parts.get(1);
        String password = parts.get(2);
        if (login.isBlank()) {
            throw new CliException("Логин не может быть пустым.");
        }
        if (!login.matches("[A-Za-z0-9_-]+")) {
            throw new CliException("Логин может содержать только буквы, цифры, '_' и '-'");
        }
        if (password.isBlank()) {
            throw new CliException("Пароль не может быть пустым.");
        }
        if (authService.register(login, password)) {
            System.out.println("Пользователь «" + login + "» зарегистрирован. Выполните login.");
        } else {
            System.out.println("Пользователь «" + login + "» уже существует.");
        }
    }

    private void doLogin(List<String> parts) {
        if (authService.isAuthenticated()) {
            throw new CliException("Вы уже вошли как " + authService.currentUser().getLogin() + ".");
        }
        requireArgs(parts, 3, "login <login> <password>");
        if (authService.login(parts.get(1), parts.get(2)).isPresent()) {
            String login = authService.currentUser().getLogin();
            Optional<Wallet> loaded = storage.load(login);
            wallet = loaded.orElseGet(() -> new Wallet(login));
            System.out.println("Вход выполнен. "
                    + (loaded.isPresent() ? "Кошелёк загружен из файла." : "Создан новый кошелёк."));
        } else {
            System.out.println("Неверный логин или пароль.");
        }
    }

    private void doLogout() {
        if (!authService.isAuthenticated()) {
            throw new CliException("Вы не вошли в аккаунт.");
        }
        saveWallet();
        authService.logout();
        wallet = null;
        System.out.println("Выход выполнен. Данные кошелька сохранены.");
    }

    private void doAdd(List<String> parts) {
        requireAuth();
        if (parts.size() < 4) {
            throw new CliException("Неверный формат команды. Использование: add income|expense <категория> <сумма>");
        }
        TransactionType type;
        String typeKeyword = parts.get(1).toLowerCase();
        if (typeKeyword.equals("income")) {
            type = TransactionType.INCOME;
        } else if (typeKeyword.equals("expense")) {
            type = TransactionType.EXPENSE;
        } else {
            throw new CliException("Тип операции должен быть 'income' или 'expense'.");
        }
        String category = validateCategory(joinMiddle(parts, 2));
        double amount = parseAmount(parts.get(parts.size() - 1));
        List<String> messages = type == TransactionType.INCOME
                ? walletService.addIncome(wallet, category, amount)
                : walletService.addExpense(wallet, category, amount);
        messages.forEach(System.out::println);
    }

    private void doCategory(List<String> parts) {
        requireAuth();
        if (parts.size() < 3) {
            throw new CliException("Неверный формат команды. Использование: category add|remove <категория>");
        }
        String action = parts.get(1).toLowerCase();
        String name = validateCategory(joinTail(parts, 2));
        switch (action) {
            case "add" -> {
                if (wallet.addCategory(name)) {
                    System.out.println("Категория «" + name + "» добавлена.");
                } else {
                    System.out.println("Категория «" + name + "» уже существует.");
                }
            }
            case "remove" -> {
                if (wallet.removeCategory(name)) {
                    System.out.println("Категория «" + name + "» удалена.");
                } else {
                    System.out.println("Категория «" + name + "» не найдена.");
                }
            }
            default -> throw new CliException("Действие должно быть 'add' или 'remove'.");
        }
    }

    private void doBudget(List<String> parts) {
        requireAuth();
        String action = parts.size() > 1 ? parts.get(1).toLowerCase() : "";
        switch (action) {
            case "set" -> {
                if (parts.size() < 4) {
                    throw new CliException("Неверный формат команды. Использование: budget set <категория> <сумма>");
                }
                String category = validateCategory(joinMiddle(parts, 2));
                if (!wallet.hasCategory(category)) {
                    throw new CliException("Категория «" + category
                            + "» не найдена. Сначала создайте её: category add " + category);
                }
                double limit = parseAmount(parts.get(parts.size() - 1));
                wallet.setBudget(category, limit);
                System.out.println("Бюджет по категории «" + category + "» установлен: "
                        + Money.format(limit));
            }
            case "remove" -> {
                if (parts.size() < 3) {
                    throw new CliException("Неверный формат команды. Использование: budget remove <категория>");
                }
                String category = validateCategory(joinTail(parts, 2));
                if (wallet.hasBudget(category)) {
                    wallet.removeBudget(category);
                    System.out.println("Бюджет по категории «" + category + "» удалён.");
                } else {
                    System.out.println("Бюджет по категории «" + category + "» не установлен.");
                }
            }
            default -> throw new CliException(
                    "Используйте 'budget set <категория> <сумма>' или 'budget remove <категория>'.");
        }
    }

    private void doStats(List<String> parts) {
        requireAuth();
        if (parts.size() == 1) {
            System.out.println(walletService.fullReport(wallet));
            return;
        }
        List<String> tokens = new ArrayList<>();
        for (int i = 1; i < parts.size(); i++) {
            tokens.add(validateCategory(parts.get(i)));
        }
        walletService.categoryReport(wallet, resolveCategories(tokens)).forEach(System.out::println);
    }

    private void doReport(List<String> parts) {
        requireAuth();
        requireArgs(parts, 2, "report <файл>");
        try {
            Path file = Path.of(parts.get(1));
            Files.write(file, walletService.fullReport(wallet).getBytes(StandardCharsets.UTF_8));
            System.out.println("Отчёт сохранён в файл: " + file.toAbsolutePath());
        } catch (IOException e) {
            throw new CliException("Не удалось записать файл: " + e.getMessage());
        }
    }

    private void doHistory() {
        requireAuth();
        List<Transaction> transactions = wallet.getTransactions();
        if (transactions.isEmpty()) {
            System.out.println("Операций пока нет.");
            return;
        }
        System.out.println("=== История операций ===");
        int index = 1;
        for (Transaction t : transactions) {
            System.out.printf("%d. %s %s: %s (%s)%n", index++,
                    t.getType() == TransactionType.INCOME ? "Доход" : "Расход",
                    t.getCategory(), Money.format(t.getAmount()), t.getTime());
        }
    }

    private void doExport(List<String> parts) {
        requireAuth();
        requireArgs(parts, 2, "export <файл>");
        try {
            Path file = Path.of(parts.get(1));
            storage.saveTo(wallet, file);
            System.out.println("Данные кошелька сохранены в файл: " + file.toAbsolutePath());
        } catch (IOException e) {
            throw new CliException("Не удалось записать файл: " + e.getMessage());
        }
    }

    private void doImport(List<String> parts) {
        requireAuth();
        requireArgs(parts, 2, "import <файл>");
        Path file = Path.of(parts.get(1));
        Optional<Wallet> loaded = storage.load(file);
        if (loaded.isEmpty()) {
            throw new CliException("Файл не найден или не удалось его прочитать: "
                    + file.toAbsolutePath());
        }
        wallet.importFrom(loaded.get());
        System.out.println("Данные кошелька загружены из файла: " + file.toAbsolutePath());
    }

    private void doExit() {
        if (authService.isAuthenticated()) {
            saveWallet();
            authService.logout();
            wallet = null;
            System.out.println("Данные кошелька сохранены.");
        }
        System.out.println("До свидания!");
    }

    private void saveWallet() {
        try {
            storage.save(wallet);
        } catch (IOException e) {
            System.out.println("Ошибка: не удалось сохранить данные кошелька: " + e.getMessage());
        }
    }

    private void requireAuth() {
        if (!authService.isAuthenticated()) {
            throw new CliException("Сначала войдите в аккаунт: login <login> <password>");
        }
    }

    private void requireArgs(List<String> parts, int count, String usage) {
        if (parts.size() != count) {
            throw new CliException("Неверный формат команды. Использование: " + usage);
        }
    }

    private List<String> resolveCategories(List<String> tokens) {
        List<String> result = new ArrayList<>();
        int i = 0;
        while (i < tokens.size()) {
            int matched = -1;
            for (int end = tokens.size(); end > i; end--) {
                String candidate = String.join(" ", tokens.subList(i, end));
                if (wallet.hasCategory(candidate) || wallet.hasTransactionsIn(candidate)) {
                    matched = end;
                    break;
                }
            }
            if (matched == -1) {
                matched = i + 1;
            }
            result.add(String.join(" ", tokens.subList(i, matched)));
            i = matched;
        }
        return result;
    }

    private String joinMiddle(List<String> parts, int from) {
        return String.join(" ", parts.subList(from, parts.size() - 1));
    }

    private String joinTail(List<String> parts, int from) {
        return String.join(" ", parts.subList(from, parts.size()));
    }

    private String validateCategory(String raw) {
        String category = raw.trim();
        if (category.isEmpty()) {
            throw new CliException("Название категории не может быть пустым.");
        }
        if (category.contains(";")) {
            throw new CliException("Название категории не может содержать символ ';'.");
        }
        return category;
    }

    private double parseAmount(String raw) {
        Double amount = tryParse(raw);
        if (amount == null) {
            amount = tryParse(raw.replace(',', '.'));
        }
        if (amount == null || amount <= 0 || Double.isInfinite(amount)) {
            throw new CliException("Сумма должна быть положительным числом, например: 1500 или 1500.50");
        }
        return amount;
    }

    private Double tryParse(String raw) {
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void printHelp() {
        System.out.println("""
                Команды:
                  register <login> <password>        — зарегистрировать пользователя
                  login <login> <password>           — войти в аккаунт
                  logout                             — выйти из аккаунта (данные сохранятся)
                  add income <категория> <сумма>     — добавить доход
                  add expense <категория> <сумма>    — добавить расход
                  category add <категория>           — создать категорию
                  category remove <категория>        — удалить категорию
                  budget set <категория> <сумма>     — установить бюджет категории
                  budget remove <категория>          — снять бюджет с категории
                  stats [категория ...]              — общий отчёт или отчёт по выбранным категориям
                  report <файл>                      — сохранить отчёт в файл
                  history                            — история операций
                  export <файл>                      — сохранить данные кошелька в файл
                  import <файл>                      — загрузить данные кошелька из файла
                  exit                               — сохранить данные и выйти
                Пример:
                  add expense Еда 300
                """);
    }
}
