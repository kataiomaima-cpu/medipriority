<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<jsp:include page="includes/header.jsp"/>
<style>
.prio-row { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 18px; margin-top: 26px; }
.prio-card { display: flex; align-items: center; gap: 16px; padding: 18px 22px;
    background: var(--surface); border: 1px solid var(--border); border-radius: var(--radius-large); }
.prio-card > .icon { width: 2rem; height: 2rem; color: var(--rose); flex: none; }
.prio-card div { display: flex; flex-direction: column; align-items: flex-start; gap: 6px; }
.prio-card strong { font-family: var(--font-title); font-size: 2rem; line-height: 1; color: var(--navy); }
.requests-section { margin-top: 30px; }
@media (max-width: 900px) { .prio-row { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
</style>
<div class="page-head">
    <div class="page-head-text">
        <h1 class="page-title">Bonjour, <c:out value="${currentName}"/></h1>
        <p class="page-intro">Voici les demandes des patients : consultez leurs documents, vérifiez l'analyse et validez la priorité.</p>
        <div class="title-rule"></div>
    </div>
    <img class="page-head-art" src="${ctx}/images/hospital.svg" alt="">
</div>

<section class="hero">
    <div>
        <h2 class="hero-title">
            <c:choose>
                <c:when test="${toExamine == 0}">Tout est à jour</c:when>
                <c:when test="${toExamine == 1}">1 demande à examiner</c:when>
                <c:otherwise><c:out value="${toExamine}"/> demandes à examiner</c:otherwise>
            </c:choose>
        </h2>
        <p class="hero-text">Lancez l'analyse des documents, corrigez les informations extraites, puis validez une priorité avec sa justification.</p>
        <c:if test="${not empty firstToExamine}">
            <a class="btn btn-primary" href="${ctx}/professional/review?id=${firstToExamine}"><svg class="icon"><use href="#ic-pulse"/></svg>Commencer l'examen</a>
        </c:if>
    </div>
    <img class="hero-art" src="${ctx}/images/clipboard.svg" alt="">
</section>

<section class="prio-row" aria-label="Priorités validées">
    <div class="prio-card"><svg class="icon"><use href="#ic-alert"/></svg><div><strong><c:out value="${urgentCount}"/></strong><span class="badge badge-prio-urgent">Urgente</span></div></div>
    <div class="prio-card"><svg class="icon"><use href="#ic-pulse"/></svg><div><strong><c:out value="${highCount}"/></strong><span class="badge badge-prio-high">Élevée</span></div></div>
    <div class="prio-card"><svg class="icon"><use href="#ic-hourglass"/></svg><div><strong><c:out value="${mediumCount}"/></strong><span class="badge badge-prio-medium">Moyenne</span></div></div>
    <div class="prio-card"><svg class="icon"><use href="#ic-check-circle"/></svg><div><strong><c:out value="${lowCount}"/></strong><span class="badge badge-prio-low">Faible</span></div></div>
</section>

<section class="requests-section">
        <div class="section-head">
            <svg class="icon"><use href="#ic-clipboard"/></svg>
            <h2>Demandes des patients</h2>
        </div>
        <c:choose>
            <c:when test="${empty rows}">
                <div class="empty">
                    <svg class="icon"><use href="#ic-file"/></svg>
                    <h3>Aucune demande à examiner</h3>
                    <p>Les nouvelles demandes des patients apparaîtront ici.</p>
                </div>
            </c:when>
            <c:otherwise>
                <div class="table-wrap">
                    <table class="table">
                        <thead><tr><th>N° Demande</th><th>Patient</th><th>Spécialité</th><th>Date</th><th>Statut</th><th>Priorité</th><th><span class="sr-only">Action</span></th></tr></thead>
                        <tbody>
                        <c:forEach var="r" items="${rows}">
                            <tr>
                                <td data-label="N° Demande"><a class="ref" href="${ctx}/professional/review?id=${r.request.id}"><c:out value="${r.request.reference}"/></a></td>
                                <td data-label="Patient"><span class="specialty-cell"><svg class="icon"><use href="#ic-user"/></svg><c:out value="${r.patientName}"/></span></td>
                                <td data-label="Spécialité"><span class="specialty-cell"><svg class="icon"><use href="#sp-${r.request.specialtyIcon}"/></svg><c:out value="${r.request.specialtyName}"/></span></td>
                                <td data-label="Date"><c:out value="${r.request.createdText}"/></td>
                                <td data-label="Statut"><span class="badge badge-${r.request.statusCss}"><c:out value="${r.request.statusLabel}"/></span></td>
                                <td data-label="Priorité">
                                    <c:choose>
                                        <c:when test="${empty r.priorityLabel}">—</c:when>
                                        <c:otherwise><span class="badge badge-prio-${r.priorityCss}"><c:out value="${r.priorityLabel}"/></span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td><a class="btn btn-outline btn-small" href="${ctx}/professional/review?id=${r.request.id}"><svg class="icon"><use href="#ic-view"/></svg>Examiner</a></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

<jsp:include page="includes/footer.jsp"/>
