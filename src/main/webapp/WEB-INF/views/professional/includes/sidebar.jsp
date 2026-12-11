<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<aside class="sidebar">
    <a class="brand" href="${pageContext.request.contextPath}/professional">
        <svg class="brand-mark" viewBox="0 0 100 56" aria-hidden="true"><use href="#logo-mark"/></svg>
        <span class="brand-name">Medi<span>Priority</span></span>
        <span class="brand-sub">Espace professionnel de santé</span>
    </a>
    <nav aria-label="Navigation principale">
        <ul class="nav">
            <li><a class="nav-link ${active == 'home' ? 'is-active' : ''}" href="${pageContext.request.contextPath}/professional"><svg class="icon"><use href="#ic-clipboard"/></svg>Demandes</a></li>
        </ul>
    </nav>
    <form class="sidebar-footer" method="post" action="${pageContext.request.contextPath}/logout">
        <input type="hidden" name="csrf" value="${csrfToken}">
        <button class="nav-link" type="submit" aria-label="Déconnexion"><svg class="icon"><use href="#ic-logout"/></svg><span>Déconnexion</span></button>
    </form>
</aside>
