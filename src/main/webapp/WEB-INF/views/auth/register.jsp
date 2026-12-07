<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Inscription - MediPriority</title>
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
            <h1>Créer un compte</h1>
            <p class="lead">Quelques informations suffisent pour accéder à votre espace patient.</p>
            <div class="title-rule"></div>

            <form method="post" action="${pageContext.request.contextPath}/register" novalidate>
                <input type="hidden" name="csrf" value="${csrfToken}">
                <div class="field ${not empty errors.fullName ? 'has-error' : ''}">
                    <label for="fullName">Nom complet</label>
                    <input class="input" type="text" id="fullName" name="fullName" maxlength="120" autocomplete="name" required value="<c:out value='${fullNameValue}'/>">
                    <c:if test="${not empty errors.fullName}"><p class="field-error"><c:out value="${errors.fullName}"/></p></c:if>
                </div>
                <div class="field ${not empty errors.email ? 'has-error' : ''}">
                    <label for="email">Adresse e-mail</label>
                    <input class="input" type="email" id="email" name="email" maxlength="150" autocomplete="email" required value="<c:out value='${emailValue}'/>">
                    <c:if test="${not empty errors.email}"><p class="field-error"><c:out value="${errors.email}"/></p></c:if>
                </div>
                <div class="field ${not empty errors.phone ? 'has-error' : ''}">
                    <label for="phone">Téléphone</label>
                    <input class="input" type="tel" id="phone" name="phone" maxlength="30" autocomplete="tel" required value="<c:out value='${phoneValue}'/>">
                    <c:if test="${not empty errors.phone}"><p class="field-error"><c:out value="${errors.phone}"/></p></c:if>
                </div>
                <div class="field ${not empty errors.birthDate ? 'has-error' : ''}">
                    <label for="birthDate">Date de naissance</label>
                    <input class="input" type="date" id="birthDate" name="birthDate" autocomplete="bday" required value="<c:out value='${birthDateValue}'/>">
                    <c:if test="${not empty errors.birthDate}"><p class="field-error"><c:out value="${errors.birthDate}"/></p></c:if>
                </div>
                <div class="field ${not empty errors.password ? 'has-error' : ''}">
                    <label for="password">Mot de passe</label>
                    <input class="input" type="password" id="password" name="password" autocomplete="new-password" required>
                    <p class="hint">8 caractères minimum, avec au moins une lettre et un chiffre.</p>
                    <c:if test="${not empty errors.password}"><p class="field-error"><c:out value="${errors.password}"/></p></c:if>
                </div>
                <div class="field ${not empty errors.confirmPassword ? 'has-error' : ''}">
                    <label for="confirmPassword">Confirmation du mot de passe</label>
                    <input class="input" type="password" id="confirmPassword" name="confirmPassword" autocomplete="new-password" required>
                    <c:if test="${not empty errors.confirmPassword}"><p class="field-error"><c:out value="${errors.confirmPassword}"/></p></c:if>
                </div>
                <button class="btn btn-primary" type="submit">Créer mon compte</button>
            </form>
            <p class="auth-switch">Vous avez déjà un compte ? <a href="${pageContext.request.contextPath}/login">Se connecter</a></p>
        </div>
    </main>
</div>
</body>
</html>
