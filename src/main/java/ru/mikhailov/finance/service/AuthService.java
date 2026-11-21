package ru.mikhailov.finance.service;

import ru.mikhailov.finance.model.User;
import ru.mikhailov.finance.storage.UserStore;

import java.util.Optional;

public class AuthService {
    private final UserStore userStore;
    private User currentUser;

    public AuthService(UserStore userStore) {
        this.userStore = userStore;
    }

    public boolean register(String login, String password) {
        if (isBlank(login) || isBlank(password)) {
            return false;
        }
        return userStore.register(login.trim(), password);
    }

    public Optional<User> login(String login, String password) {
        if (login == null || password == null) {
            return Optional.empty();
        }
        Optional<User> user = userStore.find(login.trim());
        if (user.isPresent() && user.get().checkPassword(password)) {
            currentUser = user.get();
            return user;
        }
        return Optional.empty();
    }

    public void logout() {
        currentUser = null;
    }

    public boolean isAuthenticated() {
        return currentUser != null;
    }

    public User currentUser() {
        return currentUser;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
