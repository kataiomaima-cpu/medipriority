<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<aside class="sidebar">
    <a class="brand" href="${pageContext.request.contextPath}/patient">
        <svg class="brand-mark" viewBox="0 0 100 56" aria-hidden="true"><use href="#logo-mark"/></svg>
        <span class="brand-name">Medi<span>Priority</span></span>
        <span class="brand-sub">CHU Ibn Rochd – Casablanca</span>
    </a>
    <nav aria-label="Navigation principale">
        <ul class="nav">
            <li><a class="nav-link ${active == 'home' ? 'is-active' : ''}" href="${pageContext.request.contextPath}/patient"><svg class="icon"><use href="#ic-home"/></svg>Accueil</a></li>
            <li><a class="nav-link ${active == 'new' ? 'is-active' : ''}" href="${pageContext.request.contextPath}/patient/requests/new"><svg class="icon"><use href="#ic-plus-square"/></svg>Nouvelle demande</a></li>
            <li><a class="nav-link ${active == 'requests' ? 'is-active' : ''}" href="${pageContext.request.contextPath}/patient/requests/"><svg class="icon"><use href="#ic-clipboard"/></svg>Mes demandes</a></li>
            <li><a class="nav-link ${active == 'profile' ? 'is-active' : ''}" href="${pageContext.request.contextPath}/patient/profile"><svg class="icon"><use href="#ic-user"/></svg>Mon profil</a></li>
        </ul>
    </nav>
    <form class="sidebar-footer" method="post" action="${pageContext.request.contextPath}/logout">
        <input type="hidden" name="csrf" value="${csrfToken}">
        <button class="nav-link" type="submit" aria-label="Déconnexion"><svg class="icon"><use href="#ic-logout"/></svg><span>Déconnexion</span></button>
    </form>
</aside>
