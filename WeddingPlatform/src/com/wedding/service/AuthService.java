package com.wedding.service;

import com.wedding.dao.UserDAO;
import com.wedding.model.Role;
import com.wedding.model.User;
import com.wedding.util.PasswordUtil;

import java.util.Optional;

public class AuthService {
    private final UserDAO userDAO;

    public AuthService() {
        this(new UserDAO());
    }

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public User register(String username, String password, Role role) {
        validateCredentials(username, password);
        String trimmedUsername = username.trim();
        if (userDAO.findByUsername(trimmedUsername).isPresent()) {
            throw new IllegalArgumentException("Username already exists.");
        }

        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(password, salt);

        User user = new User();
        user.setUsername(trimmedUsername);
        user.setSalt(salt);
        user.setPasswordHash(hash);
        user.setRole(role);
        userDAO.createUser(user);
        return user;
    }

    public Optional<User> login(String username, String password) {
        if (username == null || password == null) {
            return Optional.empty();
        }
        return userDAO.findByUsername(username.trim())
                .filter(user -> PasswordUtil.verifyPassword(password, user.getSalt(), user.getPasswordHash()));
    }

    private void validateCredentials(String username, String password) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }
    }
}
