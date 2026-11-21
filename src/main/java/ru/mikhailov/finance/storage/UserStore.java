package ru.mikhailov.finance.storage;

import ru.mikhailov.finance.model.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class UserStore {
    private static final String SEP = ";";

    private final Map<String, User> users = new ConcurrentHashMap<>();
    private final Path file;

    public UserStore(Path file) {
        this.file = file;
        load();
    }

    public boolean register(String login, String password) {
        User user = User.withPassword(login, password);
        User existing = users.putIfAbsent(login, user);
        if (existing == null) {
            save();
        }
        return existing == null;
    }

    public Optional<User> find(String login) {
        return Optional.ofNullable(users.get(login));
    }

    private void load() {
        if (file == null || !Files.exists(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                String[] p = line.split(SEP);
                if (p.length == 2) {
                    users.put(p[0], User.fromStoredHash(p[0], p[1]));
                }
            }
        } catch (IOException e) {
            // повреждённый файл — начинаем с пустого списка пользователей
        }
    }

    private void save() {
        if (file == null) {
            return;
        }
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<String> lines = new ArrayList<>();
            users.forEach((login, user) -> lines.add(login + SEP + user.getPasswordHash()));
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            // не удалось сохранить — пользователи остаются в памяти
        }
    }
}
