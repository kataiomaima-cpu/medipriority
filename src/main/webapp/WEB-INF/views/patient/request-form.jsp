<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="includes/header.jsp"/>

<div class="page-head page-head--plain">
    <div class="page-head-text">
        <h1 class="page-title">Nouvelle demande</h1>
        <p class="page-intro">Choisissez la spécialité, décrivez votre besoin et joignez vos documents médicaux si vous en avez.</p>
        <div class="title-rule"></div>
    </div>
</div>

<div class="alert alert-warning" role="note">
    <svg class="icon"><use href="#ic-alert"/></svg>
    <span>MediPriority ne remplace pas les services d'urgence. En cas d'urgence vitale, appelez le 15 (SAMU) ou rendez-vous aux urgences les plus proches.</span>
</div>

<form class="sheet" id="request-form" method="post" enctype="multipart/form-data"
      action="${pageContext.request.contextPath}/patient/requests/new" novalidate
      data-max-files="${maxFiles}" data-max-mb="${maxFileMb}">
    <input type="hidden" name="csrf" value="${csrfToken}">

    <section class="form-section">
        <span class="section-number">1</span>
        <div class="section-body">
            <h2>Spécialité médicale</h2>
            <p class="section-help">Sélectionnez le service auquel vous souhaitez adresser votre demande.</p>
            <div class="field ${not empty errors.specialty ? 'has-error' : ''}">
                <label for="specialtyId">Spécialité <span class="required">*</span></label>
                <select class="select" id="specialtyId" name="specialtyId" required>
                    <option value="">Choisir une spécialité</option>
                    <c:forEach var="s" items="${specialties}">
                        <option value="${s.id}" ${s.id == specialtyValue ? 'selected' : ''}><c:out value="${s.name}"/></option>
                    </c:forEach>
                </select>
                <c:if test="${not empty errors.specialty}"><p class="field-error"><c:out value="${errors.specialty}"/></p></c:if>
            </div>
        </div>
    </section>

    <section class="form-section">
        <span class="section-number">2</span>
        <div class="section-body">
            <h2>Informations de consultation</h2>
            <p class="section-help">Décrivez simplement le motif de votre demande. Un professionnel de santé en évaluera l'importance.</p>
            <div class="field ${not empty errors.reason ? 'has-error' : ''}">
                <label for="reason">Motif de la consultation <span class="required">*</span></label>
                <textarea class="textarea" id="reason" name="reason" maxlength="${maxReason}" required><c:out value="${reasonValue}"/></textarea>
                <span class="counter" id="reason-counter" data-max="${maxReason}">0 / ${maxReason}</span>
                <c:if test="${not empty errors.reason}"><p class="field-error"><c:out value="${errors.reason}"/></p></c:if>
            </div>
        </div>
    </section>

    <section class="form-section">
        <span class="section-number">3</span>
        <div class="section-body">
            <h2>Documents médicaux</h2>
            <p class="section-help">Facultatif. Formats acceptés : <c:out value="${formats}"/> – jusqu'à ${maxFiles} fichiers de ${maxFileMb} Mo chacun.</p>
            <div class="field ${not empty errors.documents ? 'has-error' : ''}">
                <label class="dropzone" id="dropzone" for="documents">
                    <svg class="icon"><use href="#ic-upload"/></svg>
                    <strong>Glissez vos fichiers ici ou cliquez pour parcourir</strong>
                    <small><c:out value="${formats}"/> · ${maxFileMb} Mo maximum par fichier</small>
                    <input type="file" id="documents" name="documents" multiple accept=".pdf,.jpg,.jpeg,.png">
                </label>
                <ul class="file-list" id="file-list"></ul>
                <c:if test="${not empty errors.documents}"><p class="field-error"><c:out value="${errors.documents}"/></p></c:if>
            </div>
        </div>
    </section>

    <div class="recap" aria-live="polite">
        <h3>Récapitulatif avant l'envoi</h3>
        <dl>
            <dt>Spécialité</dt><dd id="recap-specialty">Non choisie</dd>
            <dt>Motif</dt><dd id="recap-reason">Non renseigné</dd>
            <dt>Documents</dt><dd id="recap-files">Aucun document</dd>
        </dl>
    </div>

    <div class="form-actions">
        <a class="btn btn-outline" href="${pageContext.request.contextPath}/patient">Annuler</a>
        <button class="btn btn-primary" type="submit" id="submit-button">Envoyer ma demande</button>
    </div>
</form>

<jsp:include page="includes/footer.jsp"/>
