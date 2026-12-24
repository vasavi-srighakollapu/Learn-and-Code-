package com.wedding.service;

import com.wedding.dao.UserDAO;
import com.wedding.model.Role;
import com.wedding.model.User;
import com.wedding.util.PasswordUtil;

import java.sql.SQLException;

public class AuthService {
    private final UserDAO userDAO = new UserDAO();

    public User register(String username, String password, Role role) throws SQLException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }
        if (userDAO.findByUsername(username.trim()) != null) {
            throw new IllegalArgumentException("Username already exists.");
        }
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(password, salt);

        User user = new User();
        user.setUsername(username.trim());
        user.setSalt(salt);
        user.setPasswordHash(hash);
        user.setRole(role);
        userDAO.createUser(user);
        return user;
    }

    public User login(String username, String password) throws SQLException {
        if (username == null || password == null) {
            return null;
        }
        User user = userDAO.findByUsername(username.trim());
        if (user == null) {
            return null;
        }
        if (PasswordUtil.verifyPassword(password, user.getSalt(), user.getPasswordHash())) {
            return user;
        }
        return null;
    }
}
