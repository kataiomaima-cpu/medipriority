<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="includes/header.jsp"/>

<div class="page-head page-head--plain">
    <div class="page-head-text">
        <h1 class="page-title">Mes demandes</h1>
        <p class="page-intro">Retrouvez toutes vos demandes, de la plus récente à la plus ancienne.</p>
        <div class="title-rule"></div>
    </div>
</div>

<nav class="filters" aria-label="Filtrer par statut">
    <a class="chip ${empty selectedStatus ? 'is-active' : ''}" href="${pageContext.request.contextPath}/patient/requests/">Toutes</a>
    <c:forEach var="o" items="${statusOptions}">
        <a class="chip ${selectedStatus == o.value ? 'is-active' : ''}" href="${pageContext.request.contextPath}/patient/requests/?status=${o.value}"><c:out value="${o.label}"/></a>
    </c:forEach>
</nav>

<c:choose>
    <c:when test="${empty requests}">
        <div class="empty">
            <svg class="icon"><use href="#ic-file"/></svg>
            <h3>Aucune demande à afficher</h3>
            <p><c:choose>
                <c:when test="${empty selectedStatus}">Vous n'avez pas encore envoyé de demande de rendez-vous.</c:when>
                <c:otherwise>Aucune de vos demandes n'a ce statut.</c:otherwise>
            </c:choose></p>
            <a class="btn btn-primary" href="${pageContext.request.contextPath}/patient/requests/new">Nouvelle demande</a>
        </div>
    </c:when>
    <c:otherwise>
        <div class="table-wrap">
            <table class="table">
                <thead><tr><th>N° Demande</th><th>Spécialité</th><th>Motif</th><th>Date</th><th>Statut</th><th><span class="sr-only">Action</span></th></tr></thead>
                <tbody>
                <c:forEach var="r" items="${requests}">
                    <tr>
                        <td data-label="N° Demande"><span class="ref"><c:out value="${r.reference}"/></span></td>
                        <td data-label="Spécialité"><span class="specialty-cell"><svg class="icon"><use href="#sp-${r.specialtyIcon}"/></svg><c:out value="${r.specialtyName}"/></span></td>
                        <td data-label="Motif" class="reason"><c:out value="${r.reasonShort}"/></td>
                        <td data-label="Date"><c:out value="${r.createdText}"/></td>
                        <td data-label="Statut"><span class="badge badge-${r.statusCss}"><c:out value="${r.statusLabel}"/></span></td>
                        <td><a class="btn btn-outline btn-small" href="${pageContext.request.contextPath}/patient/requests/details?id=${r.id}">Voir les détails</a></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<jsp:include page="includes/footer.jsp"/>
