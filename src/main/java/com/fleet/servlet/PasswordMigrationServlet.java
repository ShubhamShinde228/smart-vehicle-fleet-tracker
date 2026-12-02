package com.fleet.servlet;

import com.fleet.dao.DBConnection;
import com.fleet.util.BCryptUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * One-time servlet to migrate plain-text passwords to BCrypt hashes.
 *
 * USAGE:
 * 1. Deploy the application
 * 2. Access: http://localhost:8080/Smart_Vehicle_Fleet/migrate-passwords?confirm=true
 * 3. This will hash all plain-text passwords in the users table
 * 4. REMOVE or disable this servlet after migration is complete!
 *
 * SECURITY NOTE: This servlet should only be accessible in development/staging.
 * Remove it from production deployments.
 */
@WebServlet("/migrate-passwords")
public class PasswordMigrationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String confirm = request.getParameter("confirm");
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        out.println("<!DOCTYPE html><html><head><title>Password Migration</title>");
        out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("</head><body class='p-4'><div class='container'>");

        if (!"true".equals(confirm)) {
            out.println("<div class='alert alert-warning'>");
            out.println("<h4>Password Migration Utility</h4>");
            out.println("<p>This will migrate all plain-text passwords to BCrypt hashes.</p>");
            out.println("<p><strong>Warning:</strong> This should only be run once!</p>");
            out.println("<a href='?confirm=true' class='btn btn-danger'>Run Migration Now</a>");
            out.println("</div>");
            out.println("</div></body></html>");
            return;
        }

        out.println("<div class='alert alert-info'><h4>Migration Results:</h4></div>");

        try (Connection conn = DBConnection.getConnection()) {
            // Find users with plain-text passwords (not yet migrated)
            // BCrypt hashes start with $2a$, $2b$, or $2y$
            String selectSql = "SELECT id, email, password, name FROM users " +
                               "WHERE password NOT LIKE '$2a$%' AND password NOT LIKE '$2b$%' AND password NOT LIKE '$2y$%'";

            try (PreparedStatement selectStmt = conn.prepareStatement(selectSql);
                 ResultSet rs = selectStmt.executeQuery()) {

                int migratedCount = 0;
                int alreadyHashedCount = 0;

                // First count total users
                String countSql = "SELECT COUNT(*) FROM users";
                try (PreparedStatement countStmt = conn.prepareStatement(countSql);
                     ResultSet countRs = countStmt.executeQuery()) {
                    countRs.next();
                    out.println("<p>Total users in database: " + countRs.getInt(1) + "</p>");
                }

                // Count already hashed
                String hashedSql = "SELECT COUNT(*) FROM users WHERE password LIKE '$2a$%' OR password LIKE '$2b$%' OR password LIKE '$2y$%'";
                try (PreparedStatement hashedStmt = conn.prepareStatement(hashedSql);
                     ResultSet hashedRs = hashedStmt.executeQuery()) {
                    hashedRs.next();
                    alreadyHashedCount = hashedRs.getInt(1);
                    out.println("<p>Already hashed (BCrypt): " + alreadyHashedCount + "</p>");
                }

                // Migrate plain-text passwords
                while (rs.next()) {
                    int userId = rs.getInt("id");
                    String email = rs.getString("email");
                    String plainPassword = rs.getString("password");
                    String name = rs.getString("name");

                    // Hash the plain-text password
                    String hashedPassword = BCryptUtil.hashPassword(plainPassword);

                    // Update the database
                    String updateSql = "UPDATE users SET password = ? WHERE id = ?";
                    try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                        updateStmt.setString(1, hashedPassword);
                        updateStmt.setInt(2, userId);
                        int updated = updateStmt.executeUpdate();
                        if (updated > 0) {
                            migratedCount++;
                            out.println("<div class='alert alert-success'>Migrated: " + email + " (" + name + ")</div>");
                        }
                    }
                }

                out.println("<hr>");
                out.println("<div class='alert alert-" + (migratedCount > 0 ? "success" : "info") + "'>");
                out.println("<strong>Migration Complete!</strong><br>");
                out.println("Passwords migrated: " + migratedCount + "<br>");
                out.println("Already hashed: " + alreadyHashedCount + "<br>");
                out.println("<strong>IMPORTANT:</strong> Remove or disable this servlet after migration!");
                out.println("</div>");

            }
        } catch (SQLException e) {
            out.println("<div class='alert alert-danger'>Error: " + e.getMessage() + "</div>");
            e.printStackTrace(out);
        }

        out.println("</div></body></html>");
    }
}