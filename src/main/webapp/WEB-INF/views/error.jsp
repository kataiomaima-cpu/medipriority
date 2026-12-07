<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Erreur - MediPriority</title>
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/images/favicon.svg">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/theme.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/patient.css">
</head>
<body>
<main class="content content--narrow">
    <%-- Message volontairement générique : aucun détail technique n'est affiché. --%>
    <div class="empty">
        <h3>
            <c:choose>
                <c:when test="${requestScope['jakarta.servlet.error.status_code'] == 404}">Page introuvable</c:when>
                <c:when test="${requestScope['jakarta.servlet.error.status_code'] == 403}">Accès refusé</c:when>
                <c:otherwise>Une erreur est survenue</c:otherwise>
            </c:choose>
        </h3>
        <p>La page demandée n'est pas disponible. Vous pouvez revenir à l'accueil.</p>
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/">Retour à l'accueil</a>
    </div>
</main>
</body>
</html>
