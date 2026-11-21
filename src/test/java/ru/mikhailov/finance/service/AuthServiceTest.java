package ru.mikhailov.finance.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.mikhailov.finance.model.User;
import ru.mikhailov.finance.storage.UserStore;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(new UserStore(null));
    }

    @Test
    void register_success() {
        assertTrue(authService.register("alice", "secret"));
    }

    @Test
    void register_duplicate_fails() {
        authService.register("alice", "secret");
        assertFalse(authService.register("alice", "other"));
    }

    @Test
    void register_blankLogin_fails() {
        assertFalse(authService.register("  ", "secret"));
    }

    @Test
    void register_blankPassword_fails() {
        assertFalse(authService.register("alice", " "));
    }

    @Test
    void login_success() {
        authService.register("alice", "secret");
        Optional<User> user = authService.login("alice", "secret");
        assertTrue(user.isPresent());
        assertEquals("alice", user.get().getLogin());
        assertTrue(authService.isAuthenticated());
    }

    @Test
    void login_wrongPassword_fails() {
        authService.register("alice", "secret");
        assertTrue(authService.login("alice", "wrong").isEmpty());
        assertFalse(authService.isAuthenticated());
    }

    @Test
    void login_unknownUser_fails() {
        assertTrue(authService.login("nobody", "secret").isEmpty());
    }

    @Test
    void logout_clearsCurrentUser() {
        authService.register("alice", "secret");
        authService.login("alice", "secret");
        authService.logout();
        assertFalse(authService.isAuthenticated());
        assertNull(authService.currentUser());
    }
}
