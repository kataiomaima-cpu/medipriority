<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="_header.jsp" %>

<div class="page-head">
  <div>
    <h2>Spécialités et services</h2>
    <p>Gérez le catalogue des prestations disponibles pour votre établissement.</p>
  </div>
  <div class="actions">
    <a class="btn ghost" href="${base}/export?type=specialties"><svg class="i"><use href="#i-download"/></svg>Exporter</a>
    <button class="btn" type="button" onclick="document.getElementById('specName').focus()"><svg class="i"><use href="#i-plus"/></svg>Nouvelle spécialité</button>
  </div>
</div>

<!-- Chiffres clés (calculés depuis la base) -->
<div class="kpis">
  <div class="kpi blue">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-stethoscope"/></svg></span><span class="lbl">Spécialités actives</span></div>
    <div class="num">${kpi.active}</div>
    <div class="sub">sur ${kpi.total} au total</div>
  </div>
  <div class="kpi green">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-pulse"/></svg></span><span class="lbl">Créneaux ouverts</span></div>
    <div class="num">${kpi.open7}</div>
    <div class="sub">sur les 7 prochains jours</div>
  </div>
  <div class="kpi orange">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-inbox"/></svg></span><span class="lbl">Patients en attente</span></div>
    <div class="num">${kpi.waiting}</div>
    <div class="sub"><c:if test="${kpi.urgent > 0}"><b class="down"><svg class="i xs flip"><use href="#i-trend"/></svg>${kpi.urgent} urgente(s)</b> à traiter</c:if><c:if test="${kpi.urgent == 0}">aucune urgence</c:if></div>
  </div>
  <div class="kpi green">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-calendar"/></svg></span><span class="lbl">RDV ce mois</span></div>
    <div class="num">${kpi.monthCount}</div>
    <div class="sub">
      <c:choose>
        <c:when test="${kpi.monthTrend == null}">ce mois-ci</c:when>
        <c:when test="${kpi.monthTrend >= 0}"><b class="up"><svg class="i xs"><use href="#i-trend"/></svg>+${kpi.monthTrend} %</b> vs. mois précédent</c:when>
        <c:otherwise><b class="down"><svg class="i xs flip"><use href="#i-trend"/></svg>${kpi.monthTrend} %</b> vs. mois précédent</c:otherwise>
      </c:choose>
    </div>
  </div>
</div>

<!-- Ajout / modification : id vide = ajout ; id rempli = modification -->
<form class="form-card" method="post" action="${base}/specialties/save">
  <input type="hidden" name="id" value="${editing.id}">
  <div class="form-row">
    <div style="flex:1;min-width:220px"><label>Nom de la spécialité <i>*</i></label>
      <input type="text" name="name" id="specName" placeholder="Ex. Neurologie" value="<c:out value='${editing.name}'/>" required></div>
    <div class="grow" style="flex:2"><label>Description</label>
      <input type="text" name="description" placeholder="Ex. Maladies du système nerveux" value="<c:out value='${editing.description}'/>"></div>
    <button class="btn" type="submit"><svg class="i"><use href="#i-plus"/></svg>${empty editing ? 'Ajouter' : 'Enregistrer'}</button>
    <c:if test="${not empty editing}"><a class="btn ghost" href="${base}/specialties">Annuler</a></c:if>
  </div>
</form>

<div class="card flush" data-scope>
  <div class="toolbar">
    <div class="search"><svg class="i"><use href="#i-search"/></svg><input type="search" data-f="q" placeholder="Rechercher une spécialité…"></div>
    <div class="seg">
      <button type="button" class="on" data-f="tab" data-v="all">Toutes</button>
      <button type="button" data-f="tab" data-v="active">Actives</button>
      <button type="button" data-f="tab" data-v="inactive">Inactives</button>
    </div>
    <span class="spacer"></span>
    <button class="btn ghost" type="button" data-sort><svg class="i"><use href="#i-filter"/></svg><span>Trier par nom</span></button>
  </div>

  <div class="scroll-x">
    <table class="t">
      <thead><tr><th class="grip"></th><th>Icône</th><th>Nom</th><th>Description</th><th>Créneaux</th><th>État</th><th style="text-align:right">Actions</th></tr></thead>
      <tbody data-reorder>
        <c:forEach var="r" items="${rows}">
          <tr data-row data-name="<c:out value='${r.name}'/>" data-tab="${r.active ? 'active' : 'inactive'}"
              data-q="<c:out value='${fn:toLowerCase(r.name)} ${fn:toLowerCase(r.description)}'/>">
            <td class="grip" title="Glisser pour changer l'ordre"><svg class="i"><use href="#i-grip"/></svg></td>
            <td><span class="sico"><svg class="i"><use href="#i-${r.icon}"/></svg></span></td>
            <td class="cell-name"><b><c:out value="${r.name}"/></b><small>ID ${r.idText}</small></td>
            <td class="muted"><c:out value="${r.description}"/></td>
            <td><span class="pill ${r.slotCount > 0 ? 'blue' : 'gray'}">${r.slotCount} créneaux</span></td>
            <td><span class="pill dot ${r.active ? 'green' : 'gray'}">${r.active ? 'Active' : 'Inactive'}</span></td>
            <td>
              <div class="row-actions">
                <a class="btn soft small" href="${base}/specialties?edit=${r.id}"><svg class="i sm"><use href="#i-edit"/></svg>Modifier</a>
                <form class="inline-form" method="post" action="${base}/specialties/delete" onsubmit="return confirm('Supprimer cette spécialité ?');">
                  <input type="hidden" name="id" value="${r.id}">
                  <button class="btn danger small" type="submit"><svg class="i sm"><use href="#i-trash"/></svg>Supprimer</button>
                </form>
              </div>
            </td>
          </tr>
        </c:forEach>
        <tr class="empty-row" data-empty ${empty rows ? '' : 'hidden'}><td colspan="7">Aucune spécialité à afficher.</td></tr>
      </tbody>
    </table>
  </div>

  <div class="table-foot">
    <span>${kpi.total} spécialités au total · ${kpi.active} actives</span>
    <span class="r">${kpi.upcoming} créneaux générés &nbsp; <span data-sync="Dernière synchro : "></span></span>
  </div>
</div>

<%@ include file="_footer.jsp" %>
