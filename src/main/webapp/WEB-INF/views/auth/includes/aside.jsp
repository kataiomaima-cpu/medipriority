<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%-- Partie illustrée (bleu nuit) commune à la connexion et à l'inscription. --%>
<aside class="auth-aside">
    <a class="auth-brand" href="${pageContext.request.contextPath}/login">
        <svg class="brand-mark" viewBox="0 0 100 56" aria-hidden="true"><use href="#logo-mark"/></svg>
        <span class="brand-name">Medi<span>Priority</span></span>
        <span class="brand-sub">CHU Ibn Rochd – Casablanca</span>
    </a>
    <div class="auth-message">
        <h2>Votre demande de rendez-vous, suivie pas à pas.</h2>
        <p>Envoyez votre demande, joignez vos documents et consultez son avancement depuis votre espace personnel.</p>
        <ul class="auth-points">
            <li><svg class="icon"><use href="#ic-shield"/></svg>Vos documents ne sont visibles que par vous et l'équipe soignante</li>
            <li><svg class="icon"><use href="#ic-lock"/></svg>Mot de passe protégé, connexion sécurisée</li>
            <li><svg class="icon"><use href="#ic-calendar"/></svg>Suivi de chaque étape de votre demande</li>
        </ul>
    </div>
    <p class="auth-note">Prototype étudiant – Projet JEE. Aucune donnée réelle ne doit être saisie.</p>
</aside>
