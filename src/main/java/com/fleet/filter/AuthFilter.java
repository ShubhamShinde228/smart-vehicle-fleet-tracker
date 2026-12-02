package com.fleet.filter;

import com.fleet.model.User;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;

@WebFilter(urlPatterns = "/*")
public class AuthFilter implements Filter {

    private static final Set<String> PUBLIC_PATHS = Set.of("/login", "/login.jsp");

    private static final Set<String> COMMON_PATHS = Set.of(
            "", "/", "/index.jsp", "/dashboard.jsp", "/logout", "/access-denied.jsp"
    );

    private static final Set<String> MANAGER_PATHS = Set.of(
            "/vehicle-list.jsp", "/add-vehicle.jsp", "/edit-vehicle.jsp", "/vehicle-details.jsp",
            "/driver-list.jsp", "/add-driver.jsp", "/edit-driver.jsp", "/driver-details.jsp",
            "/assign-vehicle.jsp", "/assignment-list.jsp", "/assignment-history.jsp",
            "/live-tracking.jsp", "/vehicle-map.jsp", "/live-map.jsp",
            "/live-vehicle-tracking.jsp", "/traccar-live.jsp", "/mobile-tracking.jsp",
            "/fuel-logs.jsp", "/fuel-log-form.jsp",
            "/geofence-list.jsp", "/geofence-alerts.jsp", "/maintenance-notifications.jsp",
            "/add-vehicle", "/update-vehicle", "/delete-vehicle",
            "/add-driver", "/update-driver", "/delete-driver",
            "/assign-vehicle", "/unassign-vehicle",
            "/add-fuel-log", "/delete-fuel-log", "/maintenance-notification",
            "/geofence", "/resolve-geofence-alert",
            "/get-latest-locations", "/get-vehicle-history",
            "/live-vehicle-tracking", "/traccar-live"
    );

    private static final Set<String> JSON_PATHS = Set.of(
            "/get-latest-locations", "/get-vehicle-history"
    );

    private static final Set<String> STATIC_EXTENSIONS = Set.of(
            ".css", ".js", ".map", ".png", ".jpg", ".jpeg", ".gif", ".svg", ".ico",
            ".woff", ".woff2", ".ttf"
    );

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String path = httpRequest.getServletPath();

        if (PUBLIC_PATHS.contains(path) || isStaticAsset(path) || "/updateLocation".equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        httpResponse.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        httpResponse.setHeader("Pragma", "no-cache");
        httpResponse.setDateHeader("Expires", 0);

        HttpSession session = httpRequest.getSession(false);
        Object currentUser = session == null ? null : session.getAttribute("currentUser");
        if (!(currentUser instanceof User user)) {
            if (JSON_PATHS.contains(path)) {
                writeJsonError(httpResponse, HttpServletResponse.SC_UNAUTHORIZED,
                        "Authentication required.");
            } else {
                httpResponse.sendRedirect(httpRequest.getContextPath() + "/login.jsp");
            }
            return;
        }

        if (!isAuthorized(path, user.getRole())) {
            if (JSON_PATHS.contains(path)) {
                writeJsonError(httpResponse, HttpServletResponse.SC_FORBIDDEN,
                        "Your role does not have permission to access this resource.");
            } else {
                httpResponse.setStatus(HttpServletResponse.SC_FORBIDDEN);
                httpRequest.getRequestDispatcher("/access-denied.jsp").forward(request, response);
            }
            return;
        }

        chain.doFilter(request, response);
    }

    static boolean isAuthorized(String path, String role) {
        if (role == null) {
            return false;
        }
        if ("Admin".equalsIgnoreCase(role)) {
            return true;
        }
        if ("Manager".equalsIgnoreCase(role)) {
            return COMMON_PATHS.contains(path) || MANAGER_PATHS.contains(path);
        }
        if ("Driver".equalsIgnoreCase(role)) {
            return COMMON_PATHS.contains(path);
        }
        return false;
    }

    private boolean isStaticAsset(String path) {
        String normalizedPath = path.toLowerCase(Locale.ROOT);
        int extensionStart = normalizedPath.lastIndexOf('.');
        return extensionStart >= 0
                && STATIC_EXTENSIONS.contains(normalizedPath.substring(extensionStart));
    }

    private void writeJsonError(HttpServletResponse response, int status, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\"}");
    }

    @Override
    public void destroy() {}
}
