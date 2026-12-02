package com.fleet.dao;

import com.fleet.model.User;
import com.fleet.util.BCryptUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class UserDAO {

    protected Connection getConnection() throws SQLException {
        return DBConnection.getConnection();
    }

    /**
     * Authenticate user with BCrypt password verification.
     * Also handles password migration from plain text to BCrypt on first login.
     * Updates last_login timestamp on successful authentication.
     */
    public User authenticate(String email, String password) {
        User user = null;
        // First, get user by email only (don't check password in SQL)
        String sql = "SELECT u.id, u.email, u.name, u.password, u.failed_login_attempts, " +
                     "u.account_locked_until, r.role_name " +
                     "FROM users u JOIN roles r ON u.role_id = r.id " +
                     "WHERE u.email = ?";

        try (Connection connection = getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {

            preparedStatement.setString(1, email);

            ResultSet rs = preparedStatement.executeQuery();

            if (rs.next()) {
                String storedPassword = rs.getString("password");
                int failedAttempts = rs.getInt("failed_login_attempts");
                Timestamp lockedUntil = rs.getTimestamp("account_locked_until");

                // Check if account is temporarily locked
                if (lockedUntil != null && lockedUntil.toLocalDateTime().isAfter(LocalDateTime.now())) {
                    throw new SecurityException("Account temporarily locked due to failed attempts. Try again later.");
                }

                // Verify password with BCrypt
                boolean passwordMatches = BCryptUtil.checkPassword(password, storedPassword);

                if (passwordMatches) {
                    // Success - reset failed attempts and update last_login
                    user = new User();
                    user.setId(rs.getInt("id"));
                    user.setEmail(rs.getString("email"));
                    user.setName(rs.getString("name"));
                    user.setRole(rs.getString("role_name"));

                    // Reset failed attempts and update last_login
                    resetFailedAttemptsAndUpdateLastLogin(connection, user.getId());

                } else {
                    // Failed login - increment failed attempts
                    incrementFailedAttempts(connection, rs.getInt("id"), failedAttempts + 1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } catch (SecurityException e) {
            // Re-throw security exceptions (account locked)
            throw e;
        }
        return user;
    }

    /**
     * Reset failed login attempts and update last_login timestamp.
     */
    private void resetFailedAttemptsAndUpdateLastLogin(Connection connection, int userId) throws SQLException {
        String sql = "UPDATE users SET failed_login_attempts = 0, account_locked_until = NULL, " +
                     "last_login = CURRENT_TIMESTAMP WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    /**
     * Increment failed login attempts and lock account if threshold exceeded.
     */
    private void incrementFailedAttempts(Connection connection, int userId, int newAttemptCount) throws SQLException {
        // Lock after 5 failed attempts for 15 minutes
        final int MAX_ATTEMPTS = 5;
        final int LOCK_MINUTES = 15;

        String sql;
        if (newAttemptCount >= MAX_ATTEMPTS) {
            sql = "UPDATE users SET failed_login_attempts = ?, " +
                  "account_locked_until = DATE_ADD(CURRENT_TIMESTAMP, INTERVAL ? MINUTE) " +
                  "WHERE id = ?";
        } else {
            sql = "UPDATE users SET failed_login_attempts = ? WHERE id = ?";
        }

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, newAttemptCount);
            if (newAttemptCount >= MAX_ATTEMPTS) {
                ps.setInt(2, LOCK_MINUTES);
                ps.setInt(3, userId);
            } else {
                ps.setInt(2, userId);
            }
            ps.executeUpdate();
        }
    }

    /**
     * Create a new user with BCrypt hashed password.
     */
    public boolean createUser(String email, String plainPassword, String name, int roleId) {
        String hashedPassword = BCryptUtil.hashPassword(plainPassword);
        String sql = "INSERT INTO users (email, password, name, role_id) VALUES (?, ?, ?, ?)";

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, email.toLowerCase().trim());
            ps.setString(2, hashedPassword);
            ps.setString(3, name.trim());
            ps.setInt(4, roleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Update user's password (for password change/reset).
     */
    public boolean updatePassword(int userId, String newPlainPassword) {
        String hashedPassword = BCryptUtil.hashPassword(newPlainPassword);
        String sql = "UPDATE users SET password = ?, failed_login_attempts = 0, " +
                     "account_locked_until = NULL WHERE id = ?";

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, hashedPassword);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Check if email already exists.
     */
    public boolean isEmailExists(String email) {
        String sql = "SELECT COUNT(*) FROM users WHERE email = ?";
        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, email.toLowerCase().trim());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
