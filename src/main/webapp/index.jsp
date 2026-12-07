<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Page d'accueil du site : on envoie vers /login (qui renvoie vers l'espace de l'utilisateur s'il est déjà connecté). --%>
<c:redirect url="/login"/>
