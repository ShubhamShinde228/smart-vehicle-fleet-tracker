package com.fleet.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Utility class for BCrypt password hashing and verification.
 * Provides secure password handling with configurable work factor.
 */
public class BCryptUtil {

    // Default work factor (log rounds) - higher = more secure but slower
    // 10 is a good balance for 2024-2025 hardware
    private static final int DEFAULT_WORK_FACTOR = 10;

    private BCryptUtil() {
        // Utility class - prevent instantiation
    }

    /**
     * Hash a plain-text password using BCrypt with default work factor.
     *
     * @param plainPassword the plain-text password to hash
     * @return BCrypt hash string (60 characters)
     * @throws IllegalArgumentException if password is null or empty
     */
    public static String hashPassword(String plainPassword) {
        return hashPassword(plainPassword, DEFAULT_WORK_FACTOR);
    }

    /**
     * Hash a plain-text password using BCrypt with custom work factor.
     *
     * @param plainPassword the plain-text password to hash
     * @param workFactor    the log2 number of rounds (4-31)
     * @return BCrypt hash string (60 characters)
     * @throws IllegalArgumentException if password is null/empty or workFactor invalid
     */
    public static String hashPassword(String plainPassword, int workFactor) {
        validatePassword(plainPassword);
        validateWorkFactor(workFactor);
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(workFactor));
    }

    /**
     * Verify a plain-text password against a BCrypt hash.
     *
     * @param plainPassword the plain-text password to check
     * @param hashedPassword the stored BCrypt hash
     * @return true if password matches, false otherwise
     */
    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null) {
            return false;
        }
        if (plainPassword.isEmpty() || hashedPassword.isEmpty()) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (IllegalArgumentException e) {
            // Invalid hash format
            return false;
        }
    }

    /**
     * Check if a hashed password needs rehashing (e.g., work factor too low).
     *
     * @param hashedPassword the stored BCrypt hash
     * @param workFactor     the desired work factor
     * @return true if rehashing is recommended
     */
    public static boolean needsRehash(String hashedPassword, int workFactor) {
        if (hashedPassword == null || hashedPassword.isEmpty()) {
            return true;
        }
        if (hashedPassword.length() != 60 ||
            !hashedPassword.startsWith("$2a$") ||
            hashedPassword.charAt(6) != '$') {
            return true;
        }
        try {
            int storedWorkFactor = Integer.parseInt(hashedPassword.substring(4, 6));
            if (storedWorkFactor < 4 || storedWorkFactor > 31) {
                return true;
            }
            return storedWorkFactor < workFactor;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    /**
     * Generate a new secure random password (useful for temporary passwords).
     *
     * @param length desired length (minimum 8)
     * @return random password string
     */
    public static String generateRandomPassword(int length) {
        if (length < 8) length = 8;
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*";
        StringBuilder sb = new StringBuilder(length);
        java.security.SecureRandom random = new java.security.SecureRandom();
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    // Private validation helpers
    private static void validatePassword(String password) {
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }
        if (password.length() > 72) {
            // BCrypt truncates at 72 chars - warn but allow
            System.err.println("WARNING: Password longer than 72 characters will be truncated by BCrypt");
        }
    }

    private static void validateWorkFactor(int workFactor) {
        if (workFactor < 4 || workFactor > 31) {
            throw new IllegalArgumentException("Work factor must be between 4 and 31");
        }
    }

    /**
     * Main method for testing and generating hashes manually.
     * Usage: java com.fleet.util.BCryptUtil "your_password"
     */
    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Usage: java com.fleet.util.BCryptUtil \"password\" [workFactor]");
            System.out.println("Example: java com.fleet.util.BCryptUtil \"admin123\" 10");
            return;
        }

        String password = args[0];
        int workFactor = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_WORK_FACTOR;

        String hash = hashPassword(password, workFactor);
        System.out.println("Password: " + password);
        System.out.println("Work Factor: " + workFactor);
        System.out.println("BCrypt Hash: " + hash);
        System.out.println("Verification: " + checkPassword(password, hash));

        // Test with wrong password
        System.out.println("Wrong password test: " + checkPassword("wrong", hash));
    }
}