<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<jsp:include page="includes/header.jsp"/>

<div class="page-head page-head--plain">
    <div class="page-head-text">
        <h1 class="page-title">Demande <c:out value="${detail.reference}"/></h1>
        <p class="page-intro">Envoyée le <c:out value="${detail.createdFullText}"/></p>
        <div class="title-rule"></div>
    </div>
</div>

<div class="details-grid">
    <%-- ============ Colonne gauche : la demande, les documents, l'analyse ============ --%>
    <div class="stack">
        <section class="panel">
            <div class="section-head"><svg class="icon"><use href="#ic-clipboard"/></svg><h2>Récapitulatif</h2></div>
            <dl class="summary">
                <dt>Patient</dt><dd><c:out value="${appRequest.patient.user.fullName}"/></dd>
                <dt>Spécialité</dt><dd><c:out value="${detail.specialtyName}"/></dd>
                <dt>Motif</dt><dd><c:out value="${detail.reason}"/></dd>
                <dt>Statut</dt><dd><span class="badge badge-${detail.statusCss}"><c:out value="${detail.statusLabel}"/></span></dd>
            </dl>
        </section>

        <section class="panel">
            <div class="section-head"><svg class="icon"><use href="#ic-file"/></svg><h2>Documents joints</h2></div>
            <c:choose>
                <c:when test="${empty documents}"><p class="section-help">Aucun document n'a été joint à cette demande.</p></c:when>
                <c:otherwise>
                    <ul class="doc-list">
                        <c:forEach var="d" items="${documents}">
                            <li class="doc-item">
                                <svg class="icon"><use href="#ic-file"/></svg>
                                <span class="name"><c:out value="${d.fileName}"/></span>
                                <span class="doc-actions">
                                    <a class="btn btn-outline btn-small" href="${ctx}/professional/documents?id=${d.id}"><svg class="icon"><use href="#ic-view"/></svg>Consulter</a>
                                </span>
                            </li>
                        </c:forEach>
                    </ul>
                    <c:if test="${fn:length(analyses) lt fn:length(documents)}">
                        <form method="post" action="${ctx}/professional/analyze" class="form-actions">
                            <input type="hidden" name="csrf" value="${csrfToken}">
                            <input type="hidden" name="requestId" value="${appRequest.id}">
                            <button type="submit" class="btn btn-primary"><svg class="icon"><use href="#ic-pulse"/></svg>Lancer l'analyse des documents</button>
                        </form>
                    </c:if>
                </c:otherwise>
            </c:choose>
        </section>

        <c:if test="${not empty analyses}">
            <section class="panel">
                <div class="section-head"><svg class="icon"><use href="#ic-pulse"/></svg><h2>Informations extraites</h2></div>
                <p class="section-help">Résultat d'une analyse automatique : à vérifier et corriger si besoin. Elle ne décide jamais de la priorité.</p>
                <c:forEach var="a" items="${analyses}">
                    <div class="analysis ${a.manualReviewRequired ? 'needs-review' : ''}">
                        <h3><c:out value="${a.document.fileName}"/></h3>
                        <c:if test="${a.manualReviewRequired}">
                            <div class="alert alert-warning"><svg class="icon"><use href="#ic-alert"/></svg>
                                <span>Vérification manuelle requise : <c:out value="${a.uncertainInfo}"/></span></div>
                        </c:if>
                        <form method="post" action="${ctx}/professional/correct">
                            <input type="hidden" name="csrf" value="${csrfToken}">
                            <input type="hidden" name="requestId" value="${appRequest.id}">
                            <input type="hidden" name="analysisId" value="${a.id}">
                            <div class="field"><label for="type-${a.id}">Type de document</label>
                                <input class="input" id="type-${a.id}" name="documentType" value="<c:out value='${a.documentType}'/>"></div>
                            <div class="field"><label for="date-${a.id}">Date du document</label>
                                <input class="input" id="date-${a.id}" name="documentDate" type="date" value="${a.documentDate}"></div>
                            <div class="field"><label for="spec-${a.id}">Spécialité mentionnée</label>
                                <input class="input" id="spec-${a.id}" name="mentionedSpecialty" value="<c:out value='${a.mentionedSpecialty}'/>"></div>
                            <div class="field"><label for="rec-${a.id}">Recommandation écrite</label>
                                <input class="input" id="rec-${a.id}" name="writtenRecommendation" value="<c:out value='${a.writtenRecommendation}'/>"></div>
                            <button type="submit" class="btn btn-outline btn-small"><svg class="icon"><use href="#ic-check"/></svg>Enregistrer les corrections</button>
                        </form>
                    </div>
                </c:forEach>
            </section>
        </c:if>
    </div>

    <%-- ============ Colonne droite : la décision et l'historique ============ --%>
    <div class="stack">
        <section class="panel">
            <div class="section-head"><svg class="icon"><use href="#ic-shield"/></svg><h2>Décision de priorité</h2></div>
            <c:if test="${not empty activeAssessment}">
                <p class="status-message"><svg class="icon"><use href="#ic-check-circle"/></svg>
                    <span>Priorité actuelle : <strong><c:out value="${priorityLabels[activeAssessment.level.name()]}"/></strong>
                    — <c:out value="${activeAssessment.justification}"/></span></p>
            </c:if>
            <c:choose>
                <c:when test="${appRequest.status == 'SCHEDULED'}">
                    <p class="section-help">Un rendez-vous existe déjà : la priorité ne peut plus changer.</p>
                </c:when>
                <c:otherwise>
                    <form method="post" action="${ctx}/professional/priority">
                        <input type="hidden" name="csrf" value="${csrfToken}">
                        <input type="hidden" name="requestId" value="${appRequest.id}">
                        <div class="field"><label for="level">Niveau de priorité <span class="required">*</span></label>
                            <select class="select" id="level" name="level" required>
                                <option value="">Choisir…</option>
                                <c:forEach var="p" items="${priorityLabels}"><option value="${p.key}"><c:out value="${p.value}"/></option></c:forEach>
                            </select></div>
                        <div class="field"><label for="justification">Justification <span class="required">*</span></label>
                            <textarea class="textarea" id="justification" name="justification" required></textarea>
                            <p class="hint">Obligatoire : elle est conservée avec votre nom et la date.</p></div>
                        <button type="submit" class="btn btn-primary"><svg class="icon"><use href="#ic-check-circle"/></svg>Valider la priorité</button>
                    </form>
                </c:otherwise>
            </c:choose>
        </section>

        <section class="panel">
            <div class="section-head"><svg class="icon"><use href="#ic-hourglass"/></svg><h2>Historique des décisions</h2></div>
            <c:choose>
                <c:when test="${empty history}"><p class="section-help">Aucune décision pour cette demande.</p></c:when>
                <c:otherwise>
                    <div class="table-wrap">
                        <table class="table">
                            <thead><tr><th>Date</th><th>Priorité</th><th>Justification</th><th>Par</th></tr></thead>
                            <tbody>
                            <c:forEach var="h" items="${history}">
                                <tr>
                                    <td data-label="Date"><c:out value="${fn:substring(fn:replace(h.assessedAt, 'T', ' '), 0, 16)}"/></td>
                                    <td data-label="Priorité"><span class="badge badge-prio-${fn:toLowerCase(h.level)}"><c:out value="${priorityLabels[h.level.name()]}"/></span>
                                        <c:if test="${h.active}"><br><small>en vigueur</small></c:if></td>
                                    <td data-label="Justification"><c:out value="${h.justification}"/></td>
                                    <td data-label="Par"><c:out value="${h.professional.fullName}"/></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</div>

<p class="form-actions"><a class="btn btn-outline" href="${ctx}/professional"><svg class="icon"><use href="#ic-home"/></svg>Retour aux demandes</a></p>

<jsp:include page="includes/footer.jsp"/>
