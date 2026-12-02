<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Access denied - Fleet Tracker</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
</head>
<body class="bg-light">
    <main class="container min-vh-100 d-flex align-items-center justify-content-center">
        <section class="card border-0 shadow-sm text-center p-4" style="max-width: 32rem;">
            <div class="card-body">
                <h1 class="h4 text-danger">You don't have access to this page</h1>
                <p class="text-muted mb-4">Your account role does not allow this action. Return to your dashboard or contact an administrator if you need access.</p>
                <a class="btn btn-primary" href="<%= request.getContextPath() %>/dashboard.jsp">Back to dashboard</a>
            </div>
        </section>
    </main>
</body>
</html>
