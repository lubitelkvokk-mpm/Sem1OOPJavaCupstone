package ru.mikhailov.finance;

import ru.mikhailov.finance.cli.CliApp;
import ru.mikhailov.finance.service.AuthService;
import ru.mikhailov.finance.service.WalletService;
import ru.mikhailov.finance.storage.UserStore;
import ru.mikhailov.finance.storage.WalletFileStorage;

import java.nio.file.Path;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Path dataDir = args.length > 0 ? Path.of(args[0]) : Path.of("data");
        AuthService authService = new AuthService(new UserStore(dataDir.resolve("users.csv")));
        WalletService walletService = new WalletService();
        WalletFileStorage storage = new WalletFileStorage(dataDir);
        Scanner scanner = new Scanner(System.in);
        new CliApp(authService, walletService, storage, scanner).run();
    }
}
