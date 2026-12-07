<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Connexion - MediPriority</title>
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/images/favicon.svg">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/theme.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/auth.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/includes/icons.jsp"/>
<div class="auth">
    <jsp:include page="includes/aside.jsp"/>
    <main class="auth-main">
        <div class="auth-card">
            <h1>Connexion</h1>
            <p class="lead">Accédez à votre espace patient.</p>
            <div class="title-rule"></div>

            <c:if test="${not empty success}">
                <div class="alert alert-success" role="status"><svg class="icon"><use href="#ic-check-circle"/></svg><span><c:out value="${success}"/></span></div>
            </c:if>
            <c:if test="${not empty error}">
                <div class="alert alert-error" role="alert"><svg class="icon"><use href="#ic-alert"/></svg><span><c:out value="${error}"/></span></div>
            </c:if>

            <form method="post" action="${pageContext.request.contextPath}/login" novalidate>
                <input type="hidden" name="csrf" value="${csrfToken}">
                <div class="field">
                    <label for="email">Adresse e-mail</label>
                    <input class="input" type="email" id="email" name="email" autocomplete="email" required value="<c:out value='${emailValue}'/>">
                </div>
                <div class="field">
                    <label for="password">Mot de passe</label>
                    <input class="input" type="password" id="password" name="password" autocomplete="current-password" required>
                </div>
                <button class="btn btn-primary" type="submit">Se connecter</button>
            </form>
            <p class="auth-switch">Pas encore de compte ? <a href="${pageContext.request.contextPath}/register">Créer un compte patient</a></p>
        </div>
    </main>
</div>
</body>
</html>
