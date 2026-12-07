<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="includes/header.jsp"/>

<div class="page-head page-head--plain">
    <div class="page-head-text">
        <h1 class="page-title">Mon profil</h1>
        <p class="page-intro">Vous pouvez mettre à jour vos informations personnelles.</p>
        <div class="title-rule"></div>
    </div>
</div>

<form class="sheet" method="post" action="${pageContext.request.contextPath}/patient/profile" novalidate>
    <input type="hidden" name="csrf" value="${csrfToken}">
    <div class="form-section">
        <div class="section-body">
            <div class="field ${not empty errors.fullName ? 'has-error' : ''}">
                <label for="fullName">Nom complet</label>
                <input class="input" type="text" id="fullName" name="fullName" maxlength="120" autocomplete="name" value="<c:out value='${fullNameValue}'/>">
                <c:if test="${not empty errors.fullName}"><p class="field-error"><c:out value="${errors.fullName}"/></p></c:if>
            </div>
            <div class="field ${not empty errors.email ? 'has-error' : ''}">
                <label for="email">Adresse e-mail</label>
                <input class="input" type="email" id="email" name="email" maxlength="150" autocomplete="email" value="<c:out value='${emailValue}'/>">
                <c:if test="${not empty errors.email}"><p class="field-error"><c:out value="${errors.email}"/></p></c:if>
            </div>
            <div class="field-grid">
                <div class="field ${not empty errors.phone ? 'has-error' : ''}">
                    <label for="phone">Téléphone</label>
                    <input class="input" type="tel" id="phone" name="phone" maxlength="30" autocomplete="tel" value="<c:out value='${phoneValue}'/>">
                    <c:if test="${not empty errors.phone}"><p class="field-error"><c:out value="${errors.phone}"/></p></c:if>
                </div>
                <div class="field ${not empty errors.birthDate ? 'has-error' : ''}">
                    <label for="birthDate">Date de naissance</label>
                    <input class="input" type="date" id="birthDate" name="birthDate" autocomplete="bday" value="<c:out value='${birthDateValue}'/>">
                    <c:if test="${not empty errors.birthDate}"><p class="field-error"><c:out value="${errors.birthDate}"/></p></c:if>
                </div>
            </div>
            <div class="form-actions"><button class="btn btn-primary" type="submit">Enregistrer les modifications</button></div>
        </div>
    </div>
</form>

<jsp:include page="includes/footer.jsp"/>
