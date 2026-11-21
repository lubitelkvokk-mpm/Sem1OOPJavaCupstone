package ru.mikhailov.finance.cli;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.mikhailov.finance.service.AuthService;
import ru.mikhailov.finance.service.WalletService;
import ru.mikhailov.finance.storage.UserStore;
import ru.mikhailov.finance.storage.WalletFileStorage;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CliAppTest {

    @TempDir
    Path tempDir;

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private PrintStream originalOut;

    @BeforeEach
    void setUp() {
        originalOut = System.out;
        System.setOut(new PrintStream(out, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    private String runSession(String commands) {
        Scanner scanner = new Scanner(
                new ByteArrayInputStream(commands.getBytes(StandardCharsets.UTF_8)), "UTF-8");
        CliApp app = new CliApp(
                new AuthService(new UserStore(tempDir.resolve("users.csv"))),
                new WalletService(),
                new WalletFileStorage(tempDir),
                scanner);
        app.run();
        return out.toString(StandardCharsets.UTF_8);
    }

    @Test
    void fullSession_addsTransactionsAndShowsReport() {
        String result = runSession(String.join("\n",
                "register alice secret",
                "login alice secret",
                "add income Зарплата 20000",
                "add expense Еда 300",
                "stats",
                "exit"));
        assertTrue(result.contains("Пользователь «alice» зарегистрирован"));
        assertTrue(result.contains("Общий доход: 20,000.0"));
        assertTrue(result.contains("Общие расходы: 300.0"));
        assertTrue(result.contains("До свидания!"));
    }

    @Test
    void invalidInputs_produceFriendlyErrors() {
        String result = runSession(String.join("\n",
                "register alice secret",
                "login alice secret",
                "add expense Еда abc",
                "add expense Еда -100",
                "stats НетТакой",
                "unknown",
                "exit"));
        assertTrue(result.contains("Сумма должна быть положительным числом"));
        assertTrue(result.contains("Категория «НетТакой» не найдена"));
        assertTrue(result.contains("Неизвестная команда: unknown"));
    }

    @Test
    void walletIsPersistedAcrossSessions() {
        runSession(String.join("\n",
                "register alice secret",
                "login alice secret",
                "add income Зарплата 5000",
                "exit"));

        String result = runSession(String.join("\n",
                "login alice secret",
                "stats",
                "exit"));
        assertTrue(result.contains("Кошелёк загружен из файла"));
        assertTrue(result.contains("Общий доход: 5,000.0"));
    }

    @Test
    void statsResolvesMultiWordCategories() {
        String result = runSession(String.join("\n",
                "register alice secret",
                "login alice secret",
                "add expense Коммунальные услуги 3000",
                "add expense Такси 1500",
                "stats Коммунальные услуги Такси",
                "stats Еда Развлечения",
                "exit"));
        assertTrue(result.contains("Коммунальные услуги: доход 0.0, расход 3,000.0"));
        assertTrue(result.contains("Такси: доход 0.0, расход 1,500.0"));
        assertTrue(result.contains("Категория «Еда» не найдена"));
        assertTrue(result.contains("Категория «Развлечения» не найдена"));
    }

    @Test
    void loginWithInvalidCharset_isRejected() {
        String result = runSession(String.join("\n",
                "register a;b secret",
                "register ../x secret",
                "register ok_user secret",
                "exit"));
        assertTrue(result.contains("Логин может содержать только буквы, цифры, '_' и '-'"));
        assertTrue(result.contains("Пользователь «ok_user» зарегистрирован"));
    }
}
