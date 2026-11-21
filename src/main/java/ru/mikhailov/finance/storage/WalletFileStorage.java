package ru.mikhailov.finance.storage;

import ru.mikhailov.finance.model.Transaction;
import ru.mikhailov.finance.model.TransactionType;
import ru.mikhailov.finance.model.Wallet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WalletFileStorage {
    private static final String SEP = ";";

    private final Path directory;

    public WalletFileStorage(Path directory) {
        this.directory = directory;
    }

    public Path pathFor(String login) {
        return directory.resolve(login + ".csv");
    }

    public void save(Wallet wallet) throws IOException {
        saveTo(wallet, pathFor(wallet.getOwner()));
    }

    public void saveTo(Wallet wallet, Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        List<String> lines = new ArrayList<>();
        lines.add("OWNER" + SEP + wallet.getOwner());
        for (String category : wallet.getCategories()) {
            lines.add("CATEGORY" + SEP + category);
        }
        wallet.getBudgets().forEach((category, limit) ->
                lines.add("BUDGET" + SEP + category + SEP + limit));
        for (Transaction t : wallet.getTransactions()) {
            lines.add("TX" + SEP + t.getType() + SEP + t.getCategory()
                    + SEP + t.getAmount() + SEP + t.getTime());
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    public Optional<Wallet> load(String login) {
        return load(pathFor(login));
    }

    public Optional<Wallet> load(Path file) {
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            Wallet wallet = null;
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] p = line.split(SEP);
                switch (p[0]) {
                    case "OWNER" -> wallet = new Wallet(p[1]);
                    case "CATEGORY" -> wallet.addCategory(p[1]);
                    case "BUDGET" -> wallet.setBudget(p[1], Double.parseDouble(p[2]));
                    case "TX" -> wallet.addTransaction(
                            TransactionType.valueOf(p[1]), p[2],
                            Double.parseDouble(p[3]), LocalDateTime.parse(p[4]));
                    default -> {
                    }
                }
            }
            return Optional.ofNullable(wallet);
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }
}
