<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="_header.jsp" %>

<div class="page-head">
  <div>
    <h2>File d'attente</h2>
    <p>Priorité validée, puis ancienneté de la demande. Les patients urgents passent en tête.</p>
  </div>
  <div class="actions">
    <button class="btn ghost" type="button" data-reload><svg class="i"><use href="#i-refresh"/></svg>Actualiser</button>
    <button class="btn" type="button" data-assign><svg class="i"><use href="#i-calendar"/></svg>Attribuer un créneau</button>
  </div>
</div>

<div class="banner">
  <svg class="i"><use href="#i-info"/></svg>
  <div><b>Règle de tri : priorité validée (Urgente, Élevée, Moyenne, Faible), puis demande la plus ancienne en premier.</b>
    <span>Seules les priorités <b style="display:inline">validées par un professionnel</b> apparaissent ici. L'ordre est recalculé automatiquement à chaque nouvelle demande.</span></div>
</div>

<div class="split">
  <!-- ===== Tableau de la file ===== -->
  <div class="card flush" data-scope>
    <div class="toolbar">
      <div class="search"><svg class="i"><use href="#i-search"/></svg><input type="search" data-f="q" placeholder="Rechercher un patient…"></div>
      <select data-f="level">
        <option value="all">Toutes priorités</option>
        <option value="urgent">Urgente</option><option value="high">Élevée</option><option value="medium">Moyenne</option><option value="low">Faible</option>
      </select>
      <select data-f="spec">
        <option value="all">Toutes spécialités</option>
        <c:forEach var="s" items="${specialties}"><option value="${s.id}"><c:out value="${s.name}"/></option></c:forEach>
      </select>
      <span class="count-pill"><span data-count data-suffix=" en attente">${queue.size()} en attente</span></span>
    </div>

    <div class="scroll-x">
      <table class="t sticky">
        <thead><tr><th>#</th><th>Patient</th><th>Spécialité</th><th>Priorité</th><th>Justification</th><th>Demandé le</th><th style="text-align:right">Action</th></tr></thead>
        <tbody>
          <c:forEach var="r" items="${queue}" varStatus="st">
            <tr data-row data-level="${r.cssClass}" data-spec="${r.specialtyId}"
                data-q="<c:out value='${fn:toLowerCase(r.patientName)} ${fn:toLowerCase(r.specialtyName)}'/>">
              <td><span class="rank ${st.count == 1 ? 'r1' : (st.count <= 3 ? 'r2' : '')}">${st.count}</span></td>
              <td><div class="who"><span class="av c${r.avatar}">${r.initials}</span>
                <div><b><c:out value="${r.patientName}"/></b><small><c:out value="${r.patientInfo}"/></small></div></div></td>
              <td><span class="spec" style="--dot:${r.specialtyColor}"><c:out value="${r.specialtyName}"/></span></td>
              <td><span class="badge ${r.cssClass}">${r.levelLabel}</span></td>
              <td class="muted just"><c:out value="${r.justification}"/></td>
              <td class="cell-time date"><b style="font-weight:600">${r.createdText}</b><small>attente : ${r.waitText}</small></td>
              <td><div class="row-actions"><button class="btn small" type="button" data-assign data-req="${r.requestId}"><svg class="i sm"><use href="#i-calendar"/></svg>Attribuer</button></div></td>
            </tr>
          </c:forEach>
          <tr class="empty-row" data-empty ${empty queue ? '' : 'hidden'}><td colspan="7">La file d'attente est vide : toutes les demandes ont un rendez-vous.</td></tr>
        </tbody>
      </table>
    </div>

    <div class="table-foot">
      <span>${queue.size()} demande(s) en attente · tri par priorité validée puis ancienneté</span>
      <span class="r"><span data-sync="Dernière mise à jour : "></span></span>
    </div>
  </div>

  <!-- ===== Colonne de droite ===== -->
  <div>
    <div class="card">
      <div class="title-ico"><span class="ico"><svg class="i"><use href="#i-pulse"/></svg></span><div><b>Répartition</b><small>par niveau de priorité</small></div></div>
      <c:set var="mx" value="${side.urgent + side.high + side.medium + side.low}"/>
      <div style="margin-top:6px">
        <div class="bars-row"><span>Urgente</span><span class="t"><i style="--c:#ef4444" data-w="${mx == 0 ? 0 : side.urgent * 100 / mx}"></i></span><b>${side.urgent}</b></div>
        <div class="bars-row"><span>Élevée</span><span class="t"><i style="--c:#f59e0b" data-w="${mx == 0 ? 0 : side.high * 100 / mx}"></i></span><b>${side.high}</b></div>
        <div class="bars-row"><span>Moyenne</span><span class="t"><i style="--c:#2563eb" data-w="${mx == 0 ? 0 : side.medium * 100 / mx}"></i></span><b>${side.medium}</b></div>
        <div class="bars-row"><span>Faible</span><span class="t"><i style="--c:#10b981" data-w="${mx == 0 ? 0 : side.low * 100 / mx}"></i></span><b>${side.low}</b></div>
      </div>
    </div>

    <div class="card">
      <div class="title-ico green"><span class="ico"><svg class="i"><use href="#i-clock"/></svg></span><div><b>Créneaux libres</b><small>disponibles immédiatement</small></div></div>
      <div class="side-list">
        <c:forEach var="f" items="${side.free}">
          <a class="free-item" href="${base}/slots"><span class="n">${f.count}</span><span><b><c:out value="${f.name}"/></b><small>créneaux disponibles</small></span><svg class="i sm"><use href="#i-chevron"/></svg></a>
        </c:forEach>
        <c:if test="${empty side.free}"><span class="muted">Aucun créneau libre. <a href="${base}/slots">En ajouter</a></span></c:if>
      </div>
    </div>

    <div class="card">
      <div class="title-ico orange"><span class="ico"><svg class="i"><use href="#i-timer"/></svg></span><div><b>Indicateurs</b><small>performance de la file</small></div></div>
      <div class="side-list">
        <div class="ind"><span class="ico"><svg class="i"><use href="#i-timer"/></svg></span><div><b>${side.avgWait}</b><small>attente moyenne</small></div></div>
        <div class="ind"><span class="ico"><svg class="i"><use href="#i-history"/></svg></span><div><b>${side.oldestWait}</b><small>demande la plus ancienne</small></div></div>
        <div class="ind"><span class="ico"><svg class="i"><use href="#i-calendar"/></svg></span><div><b>${side.freeTotal}</b><small>créneaux libres au total</small></div></div>
      </div>
    </div>
  </div>
</div>

<%@ include file="_assign.jsp" %>
<%@ include file="_footer.jsp" %>
