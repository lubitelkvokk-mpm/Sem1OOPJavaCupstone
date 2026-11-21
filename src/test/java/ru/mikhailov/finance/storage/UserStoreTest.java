package ru.mikhailov.finance.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.mikhailov.finance.model.User;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void usersArePersistedAcrossInstances() {
        Path file = tempDir.resolve("users.csv");
        new UserStore(file).register("alice", "secret");

        UserStore reloaded = new UserStore(file);
        Optional<User> user = reloaded.find("alice");
        assertTrue(user.isPresent());
        assertTrue(user.get().checkPassword("secret"));
        assertFalse(user.get().checkPassword("wrong"));
    }

    @Test
    void register_duplicate_fails() {
        UserStore store = new UserStore(null);
        assertTrue(store.register("alice", "secret"));
        assertFalse(store.register("alice", "other"));
    }

    @Test
    void find_unknownUser_returnsEmpty() {
        UserStore store = new UserStore(null);
        assertTrue(store.find("nobody").isEmpty());
    }
}
