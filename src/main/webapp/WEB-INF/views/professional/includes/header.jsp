<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- En-tête commun de l'espace professionnel : ouvre <html>, la barre latérale et la zone principale. Fermé par footer.jsp. --%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${pageTitle}"/> - MediPriority</title>
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/images/favicon.svg">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/theme.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/patient.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/professional.css">
</head>
<body>
<jsp:include page="/WEB-INF/views/includes/icons.jsp"/>
<div class="app">
    <jsp:include page="/WEB-INF/views/professional/includes/sidebar.jsp"/>
    <div class="main">
        <div class="topbar">
            <span class="user-chip">
                <span class="avatar" aria-hidden="true"><c:out value="${currentInitials}"/></span>
                <span class="user-name"><c:out value="${currentName}"/></span>
            </span>
        </div>
        <main class="content">
            <c:if test="${not empty success}">
                <div class="alert alert-success" role="status"><svg class="icon"><use href="#ic-check-circle"/></svg><span><c:out value="${success}"/></span></div>
            </c:if>
            <c:if test="${not empty error}">
                <div class="alert alert-error" role="alert"><svg class="icon"><use href="#ic-alert"/></svg><span><c:out value="${error}"/></span></div>
            </c:if>
