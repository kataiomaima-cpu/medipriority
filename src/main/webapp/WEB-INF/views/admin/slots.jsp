<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="_header.jsp" %>

<div class="page-head">
  <div>
    <h2>Créneaux disponibles</h2>
    <p>Planifiez et pilotez les créneaux de consultation ouverts à la réservation.</p>
  </div>
  <div class="actions">
    <div class="anchor">
      <button class="btn ghost" type="button" data-menu="modelsMenu"><svg class="i"><use href="#i-copy"/></svg>Modèles</button>
      <div class="dropdown" id="modelsMenu" style="left:0;right:auto;width:260px">
        <h4>Modèles de planning</h4>
        <a class="row" href="#" data-preset-open="09:00|12:00|5"><span class="ico" style="background:#fef3c7;color:#b45309"><svg class="i"><use href="#i-clock"/></svg></span><span><b>Matinée</b><small>09:00 – 12:00 · 5 jours</small></span></a>
        <a class="row" href="#" data-preset-open="14:00|17:00|5"><span class="ico" style="background:#e0e9ff;color:#2563eb"><svg class="i"><use href="#i-clock"/></svg></span><span><b>Après-midi</b><small>14:00 – 17:00 · 5 jours</small></span></a>
        <a class="row" href="#" data-preset-open="09:00|17:00|5"><span class="ico" style="background:#dcfce7;color:#047857"><svg class="i"><use href="#i-clock"/></svg></span><span><b>Journée complète</b><small>09:00 – 17:00 · 5 jours</small></span></a>
      </div>
    </div>
    <a class="btn ghost" href="${base}/export?type=slots"><svg class="i"><use href="#i-download"/></svg>Exporter</a>
    <button class="btn" type="button" data-open="genDlg"><svg class="i"><use href="#i-zap"/></svg>Génération rapide</button>
  </div>
</div>

<div class="kpis">
  <div class="kpi blue">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-clock"/></svg></span><span class="lbl">Créneaux ouverts</span></div>
    <div class="num">${kpi.open7}</div>
    <div class="sub">sur 7 jours glissants</div>
  </div>
  <div class="kpi green">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-shield"/></svg></span><span class="lbl">Réservés</span></div>
    <div class="num">${kpi.booked7}</div>
    <div class="sub">sur ${kpi.upcoming} créneaux à venir</div>
  </div>
  <div class="kpi orange">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-timer"/></svg></span><span class="lbl">Taux d'occupation</span></div>
    <div class="num">${kpi.occupancy}%</div>
    <div class="sub">objectif : ${kpi.target} %</div>
  </div>
  <div class="kpi red">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-alert"/></svg></span><span class="lbl">Conflits détectés</span></div>
    <div class="num">${kpi.conflicts}</div>
    <div class="sub">créneaux en double</div>
  </div>
</div>

<!-- Ajout d'un créneau -->
<form class="form-card solid" method="post" action="${base}/slots/save">
  <div class="title-ico" style="margin-bottom:14px"><span class="ico"><svg class="i"><use href="#i-plus"/></svg></span>
    <div><b>Ajouter un créneau</b><small>Le créneau sera immédiatement proposé dans la file d'attente.</small></div></div>
  <div class="form-row">
    <div class="grow"><label>Spécialité <i>*</i></label>
      <select name="specialtyId" required>
        <c:forEach var="s" items="${specialties}"><option value="${s.id}"><c:out value="${s.name}"/></option></c:forEach>
      </select></div>
    <div class="grow"><label>Date <i>*</i></label><input type="date" name="date" id="slotDate" min="${today}" required></div>
    <div class="grow"><label>Heure <i>*</i></label><input type="time" name="time" value="09:00" required></div>
    <button class="btn" type="submit"><svg class="i"><use href="#i-plus"/></svg>Ajouter</button>
  </div>
</form>

<div class="card flush" data-scope>
  <div class="toolbar">
    <div class="search"><svg class="i"><use href="#i-search"/></svg><input type="search" data-f="q" placeholder="Rechercher par spécialité ou date…"></div>
    <select data-f="spec">
      <option value="all">Toutes les spécialités</option>
      <c:forEach var="s" items="${specialties}"><option value="${s.id}"><c:out value="${s.name}"/></option></c:forEach>
    </select>
    <select data-f="state">
      <option value="all">Tous les états</option>
      <option value="free">Libre</option><option value="taken">Réservé</option><option value="past">Passé</option>
    </select>
    <span class="spacer"></span>
    <div class="seg">
      <button type="button" class="on" data-view="table"><svg class="i sm"><use href="#i-list"/></svg>Tableau</button>
      <button type="button" data-view="agenda"><svg class="i sm"><use href="#i-calendar"/></svg>Calendrier</button>
    </div>
  </div>

  <div class="scroll-x">
    <table class="t">
      <thead><tr><th style="width:44px"><input type="checkbox" data-selall aria-label="Tout cocher"></th><th>Date et heure</th><th>Spécialité</th><th>Professionnel</th><th>Occupation</th><th>État</th><th style="text-align:right">Actions</th></tr></thead>
      <tbody>
        <c:forEach var="r" items="${rows}">
          <tr data-row data-spec="${r.specialtyId}" data-state="${r.state}" data-date="${r.isoDate}" data-time="${r.timeText}"
              data-title="<c:out value='${r.specialtyName}'/>" data-sub="${r.stateLabel}" data-color="${r.color}"
              data-q="<c:out value='${fn:toLowerCase(r.specialtyName)} ${fn:toLowerCase(r.professional)} ${fn:toLowerCase(r.dayText)} ${r.isoDate} ${r.timeText}'/>">
            <td><c:if test="${r.free}"><input type="checkbox" class="rowchk" name="ids" value="${r.id}" form="bulkForm" aria-label="Sélectionner"></c:if></td>
            <td class="cell-time"><b>${r.timeText}</b><small>${r.dayText}</small></td>
            <td><span class="spec" style="--dot:${r.color}"><c:out value="${r.specialtyName}"/></span></td>
            <td class="muted"><c:out value="${r.professional}"/></td>
            <td><div class="occ"><span>${r.available ? 0 : 1}/1</span><i style="--w:${r.available ? 0 : 100}%"></i></div></td>
            <td><span class="badge ${r.state}">${r.stateLabel}</span></td>
            <td>
              <div class="row-actions">
                <c:if test="${r.free}">
                  <button class="btn ghost small" type="button" data-assign data-slot="${r.id}" data-spec="${r.specialtyId}"><svg class="i sm"><use href="#i-lock"/></svg>Réserver</button>
                  <form class="inline-form" method="post" action="${base}/slots/delete" onsubmit="return confirm('Supprimer ce créneau ?');">
                    <input type="hidden" name="id" value="${r.id}">
                    <button class="btn sq no" type="submit" title="Supprimer" aria-label="Supprimer"><svg class="i sm"><use href="#i-trash"/></svg></button>
                  </form>
                </c:if>
              </div>
            </td>
          </tr>
        </c:forEach>
        <tr class="empty-row" data-empty ${empty rows ? '' : 'hidden'}><td colspan="7">Aucun créneau à afficher. Utilisez « Génération rapide » pour en créer.</td></tr>
      </tbody>
    </table>
  </div>
  <div class="agenda"></div>

  <form id="bulkForm" method="post" action="${base}/slots/delete-many" onsubmit="return confirm('Supprimer les créneaux sélectionnés ?');">
    <div class="bulk"><span data-n>0 créneau(x) sélectionné(s)</span><span class="spacer"></span>
      <button class="btn danger small" type="submit"><svg class="i sm"><use href="#i-trash"/></svg>Supprimer la sélection</button></div>
  </form>
  <div class="table-foot">
    <span><span data-count data-suffix=" créneau(x) affiché(s)">${rows.size()} créneau(x) affiché(s)</span></span>
    <span class="r"><span data-sync="Dernière synchro : "></span></span>
  </div>
</div>

<!-- Génération rapide : crée des créneaux de 30 min (lundi-vendredi) -->
<dialog class="dlg" id="genDlg">
  <form method="post" action="${base}/slots/generate">
    <div class="dlg-head">
      <div class="title-ico"><span class="ico"><svg class="i"><use href="#i-zap"/></svg></span>
        <div><h3>Génération rapide</h3><p>Créneaux de 30 minutes, du lundi au vendredi.</p></div></div>
      <button class="icon-btn" type="button" data-close aria-label="Fermer"><svg class="i"><use href="#i-x"/></svg></button>
    </div>
    <div class="dlg-body">
      <div class="presets">
        <button type="button" class="btn ghost small" data-preset="09:00|12:00|5">Matinée</button>
        <button type="button" class="btn ghost small" data-preset="14:00|17:00|5">Après-midi</button>
        <button type="button" class="btn ghost small" data-preset="09:00|17:00|5">Journée</button>
      </div>
      <div class="field"><label>Spécialité</label>
        <select name="specialtyId">
          <option value="">Toutes les spécialités</option>
          <c:forEach var="s" items="${specialties}"><option value="${s.id}"><c:out value="${s.name}"/></option></c:forEach>
        </select></div>
      <div class="two">
        <div class="field"><label>À partir du</label><input type="date" name="date" value="${today}" min="${today}" required></div>
        <div class="field"><label>Nombre de jours</label><input type="number" name="days" id="genDays" value="5" min="1" max="31" required></div>
        <div class="field"><label>De</label><input type="time" name="from" id="genFrom" value="09:00" required></div>
        <div class="field"><label>À</label><input type="time" name="to" id="genTo" value="12:00" required></div>
      </div>
      <p class="hint">Les créneaux déjà existants ou passés sont ignorés.</p>
    </div>
    <div class="dlg-foot">
      <button class="btn ghost" type="button" data-close>Annuler</button>
      <button class="btn" type="submit"><svg class="i sm"><use href="#i-zap"/></svg>Générer</button>
    </div>
  </form>
</dialog>

<%@ include file="_assign.jsp" %>
<%@ include file="_footer.jsp" %>
