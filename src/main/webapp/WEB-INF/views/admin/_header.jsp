<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>${pageTitle} - MediPriority</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin.css?v=20261204b">
  <c:if test="${active == 'dashboard'}"><link rel="stylesheet" href="${pageContext.request.contextPath}/css/dashboard.css?v=20261204b"></c:if>
  <script>
    /* Mode sombre : appliqué AVANT l'affichage pour éviter un flash blanc */
    try { if (localStorage.getItem('theme') === 'dark') document.documentElement.setAttribute('data-theme', 'dark'); } catch (e) {}
  </script>
</head>
<body>
<c:set var="base" value="${pageContext.request.contextPath}/admin"/>

<%-- Sprite d'icônes : on les utilise partout avec <svg class="i"><use href="#i-nom"/></svg> --%>
<svg width="0" height="0" style="position:absolute" aria-hidden="true">
  <symbol id="i-grip" viewBox="0 0 24 24"><circle cx="9" cy="6" r="1.2"/><circle cx="15" cy="6" r="1.2"/><circle cx="9" cy="12" r="1.2"/><circle cx="15" cy="12" r="1.2"/><circle cx="9" cy="18" r="1.2"/><circle cx="15" cy="18" r="1.2"/></symbol>
  <symbol id="i-plus" viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></symbol>
  <symbol id="i-download" viewBox="0 0 24 24"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3"/></symbol>
  <symbol id="i-search" viewBox="0 0 24 24"><circle cx="11" cy="11" r="7"/><path d="M21 21l-4.3-4.3"/></symbol>
  <symbol id="i-filter" viewBox="0 0 24 24"><path d="M22 3H2l8 9.5V19l4 2v-8.5z"/></symbol>
  <symbol id="i-edit" viewBox="0 0 24 24"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.1 2.1 0 0 1 3 3L12 15l-4 1 1-4z"/></symbol>
  <symbol id="i-trash" viewBox="0 0 24 24"><path d="M3 6h18M8 6V4a1 1 0 0 1 1-1h6a1 1 0 0 1 1 1v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6M10 11v6M14 11v6"/></symbol>
  <symbol id="i-home" viewBox="0 0 24 24"><path d="M3 11l9-8 9 8v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1z"/></symbol>
  <symbol id="i-layers" viewBox="0 0 24 24"><path d="M12 2l10 5-10 5L2 7z"/><path d="M2 12l10 5 10-5M2 17l10 5 10-5"/></symbol>
  <symbol id="i-clock" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></symbol>
  <symbol id="i-list" viewBox="0 0 24 24"><path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/></symbol>
  <symbol id="i-calendar" viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="18" rx="3"/><path d="M16 2v4M8 2v4M3 10h18"/></symbol>
  <symbol id="i-bell" viewBox="0 0 24 24"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.7 21a2 2 0 0 1-3.4 0"/></symbol>
  <symbol id="i-moon" viewBox="0 0 24 24"><path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z"/></symbol>
  <symbol id="i-info" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 16v-4M12 8h.01"/></symbol>
  <symbol id="i-heart" viewBox="0 0 24 24"><path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8l1 1.1L12 21l7.8-7.5 1-1.1a5.5 5.5 0 0 0 0-7.8z"/></symbol>
  <symbol id="i-pulse" viewBox="0 0 24 24"><path d="M22 12h-4l-3 9L9 3l-3 9H2"/></symbol>
  <symbol id="i-stethoscope" viewBox="0 0 24 24"><path d="M5 3v6a4 4 0 0 0 8 0V3M9 13v2a5 5 0 0 0 10 0v-1"/><circle cx="19" cy="12" r="2"/></symbol>
  <symbol id="i-pin" viewBox="0 0 24 24"><path d="M12 17v5M9 3h6l-1 6 3 3H7l3-3z"/></symbol>
  <symbol id="i-shield" viewBox="0 0 24 24"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></symbol>
  <symbol id="i-zap" viewBox="0 0 24 24"><path d="M13 2L3 14h9l-1 8 10-12h-9z"/></symbol>
  <symbol id="i-plus-square" viewBox="0 0 24 24"><rect x="3" y="3" width="18" height="18" rx="3"/><path d="M12 8v8M8 12h8"/></symbol>
  <symbol id="i-check" viewBox="0 0 24 24"><path d="M20 6L9 17l-5-5"/></symbol>
  <symbol id="i-x" viewBox="0 0 24 24"><path d="M18 6L6 18M6 6l12 12"/></symbol>
  <symbol id="i-history" viewBox="0 0 24 24"><path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5M12 7v5l3 2"/></symbol>
  <symbol id="i-lock" viewBox="0 0 24 24"><rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/></symbol>
  <symbol id="i-chevron" viewBox="0 0 24 24"><path d="M9 6l6 6-6 6"/></symbol>
  <symbol id="i-sparkle" viewBox="0 0 24 24"><path d="M12 2l1.8 5.6L19.5 9l-5.7 1.8L12 16.5l-1.8-5.7L4.5 9l5.7-1.4z"/><path d="M19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8z"/></symbol>
  <symbol id="i-inbox" viewBox="0 0 24 24"><path d="M22 12h-6l-2 3h-4l-2-3H2"/><path d="M5.5 5h13L22 12v6a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2v-6z"/></symbol>
  <symbol id="i-trend" viewBox="0 0 24 24"><path d="M23 6l-9.5 9.5-5-5L1 18M17 6h6v6"/></symbol>
  <symbol id="i-printer" viewBox="0 0 24 24"><path d="M6 9V2h12v7M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2"/><rect x="6" y="14" width="12" height="8"/></symbol>
  <symbol id="i-file" viewBox="0 0 24 24"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M8 13h8M8 17h8"/></symbol>
  <symbol id="i-copy" viewBox="0 0 24 24"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></symbol>
  <symbol id="i-refresh" viewBox="0 0 24 24"><path d="M23 4v6h-6M1 20v-6h6"/><path d="M3.5 9a9 9 0 0 1 14.9-3.4L23 10M1 14l4.6 4.4A9 9 0 0 0 20.5 15"/></symbol>
  <symbol id="i-timer" viewBox="0 0 24 24"><circle cx="12" cy="14" r="8"/><path d="M12 10v4l2 2M9 2h6"/></symbol>
  <symbol id="i-alert" viewBox="0 0 24 24"><path d="M10.3 3.9L1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0zM12 9v4M12 17h.01"/></symbol>
  <symbol id="i-table" viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="16" rx="2"/><path d="M3 10h18M9 4v16"/></symbol>
  <symbol id="i-percent" viewBox="0 0 24 24"><path d="M19 5L5 19"/><circle cx="6.5" cy="6.5" r="2.5"/><circle cx="17.5" cy="17.5" r="2.5"/></symbol>
  <symbol id="i-check-circle" viewBox="0 0 24 24"><path d="M22 11v1a10 10 0 1 1-6-9"/><path d="M22 4L12 14l-3-3"/></symbol>
  <symbol id="i-x-circle" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10"/><path d="M15 9l-6 6M9 9l6 6"/></symbol>
  <symbol id="i-sort" viewBox="0 0 24 24"><path d="M3 6h13M3 12h9M3 18h5M17 8v12M13 16l4 4 4-4"/></symbol>
  <symbol id="i-menu" viewBox="0 0 24 24"><path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/></symbol>
</svg>

<!-- Menu de gauche (commun à toutes les pages admin) -->
<aside class="sidebar" id="sidebar">
  <div class="brand">
    <div class="brand-logo"><svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg></div>
    <div>MediPriority<small>Espace Administrateur</small></div>
  </div>

  <nav class="nav">
    <div class="menu-title">GENERAL</div>
    <a class="item ${active == 'dashboard' ? 'active' : ''}" href="${base}"><svg class="i"><use href="#i-home"/></svg>Tableau de bord</a>

    <div class="menu-title">ORGANISATION</div>
    <a class="item ${active == 'specialties' ? 'active' : ''}" href="${base}/specialties"><svg class="i"><use href="#i-layers"/></svg>Spécialités et services</a>
    <a class="item ${active == 'slots' ? 'active' : ''}" href="${base}/slots"><svg class="i"><use href="#i-clock"/></svg>Créneaux</a>

    <div class="menu-title">FILE ET RENDEZ-VOUS</div>
    <a class="item ${active == 'queue' ? 'active' : ''}" href="${base}/queue"><svg class="i"><use href="#i-list"/></svg>File d'attente
      <c:if test="${waitingCount > 0}"><span class="nav-badge" id="navBadge">${waitingCount}</span></c:if></a>
    <a class="item ${active == 'appointments' ? 'active' : ''}" href="${base}/appointments"><svg class="i"><use href="#i-calendar"/></svg>Rendez-vous</a>
  </nav>

  <div class="side-note">
    <b>L'IA extrait, le professionnel décide.</b>
    Vous organisez les soins selon l'urgence validée.
  </div>

  <div class="side-user">
    <div class="avatar lg">${currentInitials}</div>
    <div><b><c:out value="${currentName}"/></b><small>Administrateur</small></div>
  </div>
</aside>

<div class="main">
  <div class="topbar">
    <div class="left">
      <button class="icon-btn menu-toggle" id="menuToggle" aria-label="Menu"><svg class="i"><use href="#i-menu"/></svg></button>
      <div>
        <div class="crumb">${crumb}</div>
        <h1>${pageTitle}</h1>
      </div>
    </div>
    <div class="right">
      <button class="icon-btn" id="themeToggle" title="Mode clair / sombre" aria-label="Mode sombre"><svg class="i"><use href="#i-moon"/></svg></button>
      <div class="anchor">
        <button class="icon-btn" id="bellBtn" aria-label="Notifications" data-menu="bellMenu">
          <svg class="i"><use href="#i-bell"/></svg><c:if test="${waitingCount > 0}"><span class="dot"></span></c:if>
        </button>
        <div class="dropdown" id="bellMenu">
          <h4>Notifications</h4>
          <c:if test="${urgentCount > 0}">
            <a class="row" href="${base}/queue"><span class="ico" style="background:#fee2e2;color:#dc2626"><svg class="i"><use href="#i-alert"/></svg></span>
              <span><b>${urgentCount} demande(s) urgente(s)</b><small>à traiter en priorité</small></span></a>
          </c:if>
          <c:if test="${waitingCount > 0}">
            <a class="row" href="${base}/queue"><span class="ico" style="background:#e0e9ff;color:#2563eb"><svg class="i"><use href="#i-list"/></svg></span>
              <span><b>${waitingCount} demande(s) en attente</b><small>priorité validée par un professionnel</small></span></a>
          </c:if>
          <c:if test="${waitingCount == 0}">
            <div class="row" style="padding:14px 10px"><span class="muted">Aucune notification : la file est vide.</span></div>
          </c:if>
        </div>
      </div>
      <div class="user">
        <div class="avatar">${currentInitials}</div>
        <span><c:out value="${currentName}"/></span>
      </div>
    </div>
  </div>
  <div class="content page-in">
    <c:if test="${not empty success}"><div class="alert success"><svg class="i"><use href="#i-check-circle"/></svg><c:out value="${success}"/></div></c:if>
    <c:if test="${not empty error}"><div class="alert error"><svg class="i"><use href="#i-alert"/></svg><c:out value="${error}"/></div></c:if>
