package ru.mikhailov.finance.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.mikhailov.finance.model.TransactionType;
import ru.mikhailov.finance.model.Wallet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalletFileStorageTest {

    @TempDir
    Path tempDir;

    private Wallet sampleWallet() {
        Wallet wallet = new Wallet("alice");
        wallet.addCategory("Еда");
        wallet.setBudget("Еда", 4000);
        wallet.addTransaction(TransactionType.INCOME, "Зарплата", 20000,
                LocalDateTime.of(2026, 11, 21, 10, 0));
        wallet.addTransaction(TransactionType.EXPENSE, "Еда", 300,
                LocalDateTime.of(2026, 11, 21, 12, 30));
        return wallet;
    }

    @Test
    void saveAndLoad_roundtrip() throws IOException {
        WalletFileStorage storage = new WalletFileStorage(tempDir);
        storage.save(sampleWallet());

        Optional<Wallet> loaded = storage.load("alice");
        assertTrue(loaded.isPresent());
        Wallet w = loaded.get();
        assertEquals("alice", w.getOwner());
        assertEquals(20000.0, w.totalIncome());
        assertEquals(300.0, w.totalExpense());
        assertEquals(4000.0, w.getBudget("Еда"));
        assertTrue(w.hasCategory("Еда"));
        assertEquals(2, w.getTransactions().size());
        assertEquals(LocalDateTime.of(2026, 11, 21, 10, 0),
                w.getTransactions().get(0).getTime());
    }

    @Test
    void load_missingFile_returnsEmpty() {
        WalletFileStorage storage = new WalletFileStorage(tempDir);
        assertTrue(storage.load("nobody").isEmpty());
    }

    @Test
    void saveTo_customPath_andLoad() throws IOException {
        WalletFileStorage storage = new WalletFileStorage(tempDir);
        Path export = tempDir.resolve("export/backup.csv");
        storage.saveTo(sampleWallet(), export);

        Optional<Wallet> loaded = storage.load(export);
        assertTrue(loaded.isPresent());
        assertEquals(19700.0, loaded.get().balance());
    }

    @Test
    void load_corruptedFile_returnsEmpty() throws IOException {
        WalletFileStorage storage = new WalletFileStorage(tempDir);
        Path file = tempDir.resolve("bad.csv");
        Files.write(file, "TX;BOGUS;Еда;abc;not-a-time".getBytes(StandardCharsets.UTF_8));
        assertTrue(storage.load(file).isEmpty());
    }
}
