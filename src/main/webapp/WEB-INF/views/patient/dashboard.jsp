<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="includes/header.jsp"/>

<div class="page-head">
    <div class="page-head-text">
        <h1 class="page-title">Bonjour, <c:out value="${firstName}"/></h1>
        <p class="page-intro">Bienvenue sur MediPriority, votre espace de demande et de suivi de rendez-vous au CHU Ibn Rochd.</p>
        <div class="title-rule"></div>
    </div>
    <img class="page-head-art" src="${pageContext.request.contextPath}/images/hospital.svg" alt="">
</div>

<section class="hero">
    <div>
        <h2 class="hero-title">Demandez votre rendez-vous médical</h2>
        <p class="hero-text">Remplissez une demande, joignez vos documents médicaux et suivez son traitement en toute simplicité.</p>
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/patient/requests/new"><svg class="icon"><use href="#ic-plus-square"/></svg>Nouvelle demande</a>
    </div>
    <img class="hero-art" src="${pageContext.request.contextPath}/images/clipboard.svg" alt="">
</section>

<c:if test="${not empty nextAppointment}">
    <section class="next-appointment" aria-label="Prochain rendez-vous">
        <svg class="icon"><use href="#ic-calendar"/></svg>
        <div>
            <strong>Prochain rendez-vous : <c:out value="${nextAppointment.appointmentDay}"/></strong><br>
            <c:out value="${nextAppointment.appointmentStart}"/> – <c:out value="${nextAppointment.appointmentEnd}"/>
            · <c:out value="${nextAppointment.specialtyName}"/>
        </div>
        <a class="link" href="${pageContext.request.contextPath}/patient/requests/details?id=${nextAppointment.id}">Voir la demande</a>
    </section>
</c:if>

<div class="dashboard-grid">
    <section>
        <div class="section-head">
            <svg class="icon"><use href="#ic-clipboard"/></svg>
            <h2>Mes demandes</h2>
            <c:if test="${not empty requests}">
                <a class="link" href="${pageContext.request.contextPath}/patient/requests/">Voir toutes mes demandes <svg class="icon"><use href="#ic-arrow-right"/></svg></a>
            </c:if>
        </div>
        <c:choose>
            <c:when test="${empty requests}">
                <div class="empty">
                    <svg class="icon"><use href="#ic-file"/></svg>
                    <h3>Aucune demande pour le moment</h3>
                    <p>Vos demandes de rendez-vous apparaîtront ici dès que vous en aurez envoyé une.</p>
                    <a class="btn btn-primary" href="${pageContext.request.contextPath}/patient/requests/new">Faire ma première demande</a>
                </div>
            </c:when>
            <c:otherwise>
                <div class="table-wrap">
                    <table class="table">
                        <thead><tr><th>N° Demande</th><th>Spécialité</th><th>Date de demande</th><th>Statut</th></tr></thead>
                        <tbody>
                        <c:forEach var="r" items="${requests}">
                            <tr>
                                <td data-label="N° Demande"><a class="ref" href="${pageContext.request.contextPath}/patient?suivi=${r.id}"><c:out value="${r.reference}"/></a></td>
                                <td data-label="Spécialité"><span class="specialty-cell"><svg class="icon"><use href="#sp-${r.specialtyIcon}"/></svg><c:out value="${r.specialtyName}"/></span></td>
                                <td data-label="Date de demande"><c:out value="${r.createdText}"/></td>
                                <td data-label="Statut"><span class="badge badge-${r.statusCss}"><c:out value="${r.statusLabel}"/></span></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="tracker">
        <div class="section-head"><svg class="icon"><use href="#ic-pulse"/></svg><h2>Suivi de ma demande</h2></div>
        <c:choose>
            <c:when test="${empty tracked}">
                <div class="empty empty--small"><p>Le suivi d'une demande s'affichera ici dès que vous en aurez envoyé une.</p></div>
            </c:when>
            <c:otherwise>
                <span class="pill"><c:out value="${tracked.reference}"/> – <c:out value="${tracked.specialtyName}"/></span>
                <ol class="timeline">
                    <c:forEach var="step" items="${tracked.steps}">
                        <li class="${step.state}">
                            <span class="node"><c:if test="${step.state == 'done'}"><svg class="icon"><use href="#ic-check"/></svg></c:if></span>
                            <c:out value="${step.label}"/>
                        </li>
                    </c:forEach>
                </ol>
                <p class="status-message"><svg class="icon"><use href="#ic-file"/></svg><c:out value="${tracked.statusMessage}"/></p>
                <a class="link more" href="${pageContext.request.contextPath}/patient/requests/details?id=${tracked.id}">Voir les détails</a>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<jsp:include page="includes/footer.jsp"/>
