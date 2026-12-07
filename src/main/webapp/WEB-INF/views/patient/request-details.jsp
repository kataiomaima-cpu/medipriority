<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="includes/header.jsp"/>

<div class="page-head page-head--plain">
    <div class="page-head-text">
        <h1 class="page-title">Demande <c:out value="${detail.reference}"/></h1>
        <p class="page-intro">Envoyée le <c:out value="${detail.createdFullText}"/></p>
        <div class="title-rule"></div>
    </div>
</div>

<div class="details-grid">
    <div class="stack">
        <section class="panel">
            <h2>Récapitulatif</h2>
            <dl class="summary">
                <dt>Référence</dt><dd><c:out value="${detail.reference}"/></dd>
                <dt>Date</dt><dd><c:out value="${detail.createdFullText}"/></dd>
                <dt>Spécialité</dt><dd><c:out value="${detail.specialtyName}"/></dd>
                <dt>Motif</dt><dd><c:out value="${detail.reason}"/></dd>
                <dt>Statut</dt><dd><span class="badge badge-${detail.statusCss}"><c:out value="${detail.statusLabel}"/></span></dd>
            </dl>
        </section>

        <section class="panel">
            <h2>Documents joints</h2>
            <c:choose>
                <c:when test="${empty documents}"><p class="section-help">Aucun document n'a été joint à cette demande.</p></c:when>
                <c:otherwise>
                    <ul class="doc-list">
                        <c:forEach var="d" items="${documents}">
                            <li class="doc-item">
                                <svg class="icon"><use href="#ic-file"/></svg>
                                <span class="name"><c:out value="${d.fileName}"/>
                                    <span class="meta"><c:out value="${d.typeLabel}"/> · <c:out value="${d.sizeText}"/> · ajouté le <c:out value="${d.uploadedText}"/></span></span>
                                <span class="doc-actions">
                                    <a class="btn btn-outline btn-small" href="${pageContext.request.contextPath}/patient/documents/view?id=${d.id}"><svg class="icon"><use href="#ic-view"/></svg>Consulter</a>
                                    <a class="btn btn-outline btn-small" href="${pageContext.request.contextPath}/patient/documents/view?id=${d.id}&amp;download=1"><svg class="icon"><use href="#ic-download"/></svg>Télécharger</a>
                                </span>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>
    </div>

    <div class="stack">
        <section class="panel tracker">
            <h2>Suivi de la demande</h2>
            <ol class="timeline">
                <c:forEach var="step" items="${detail.steps}">
                    <li class="${step.state}">
                        <span class="node"><c:if test="${step.state == 'done'}"><svg class="icon"><use href="#ic-check"/></svg></c:if></span>
                        <c:out value="${step.label}"/>
                    </li>
                </c:forEach>
            </ol>
            <p class="status-message"><svg class="icon"><use href="#ic-file"/></svg><c:out value="${detail.statusMessage}"/></p>
        </section>

        <section class="panel">
            <h2>Rendez-vous</h2>
            <c:choose>
                <c:when test="${detail.hasAppointment}">
                    <div class="appointment-box">
                        <span class="badge badge-${detail.appointmentStatusCss}"><c:out value="${detail.appointmentStatusLabel}"/></span>
                        <p class="when"><c:out value="${detail.appointmentDay}"/></p>
                        <p>De <c:out value="${detail.appointmentStart}"/> à <c:out value="${detail.appointmentEnd}"/></p>
                    </div>
                </c:when>
                <c:otherwise><p class="section-help">Aucun rendez-vous n'est encore attribué à cette demande.</p></c:otherwise>
            </c:choose>
        </section>
    </div>
</div>

<p class="form-actions"><a class="btn btn-outline" href="${pageContext.request.contextPath}/patient/requests/">Retour à mes demandes</a></p>

<jsp:include page="includes/footer.jsp"/>
