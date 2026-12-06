<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="_header.jsp" %>

<div class="page-head">
  <div>
    <h2>Rendez-vous</h2>
    <p>Suivez les consultations planifiées, terminées et annulées.</p>
  </div>
  <div class="actions">
    <button class="btn ghost" type="button" onclick="window.print()"><svg class="i"><use href="#i-printer"/></svg>Imprimer</button>
    <a class="btn ghost" href="${base}/export?type=appointments"><svg class="i"><use href="#i-file"/></svg>Rapport</a>
    <button class="btn" type="button" data-assign><svg class="i"><use href="#i-plus"/></svg>Nouveau rendez-vous</button>
  </div>
</div>

<div class="kpis">
  <div class="kpi blue">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-calendar"/></svg></span><span class="lbl">Total consultations</span></div>
    <div class="num">${kpi.total}</div>
    <div class="sub">tous statuts confondus</div>
  </div>
  <div class="kpi green">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-check-circle"/></svg></span><span class="lbl">Terminés</span></div>
    <div class="num">${kpi.done}</div>
    <div class="sub"><b class="up">${kpi.donePct} %</b> du total</div>
  </div>
  <div class="kpi blue">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-clock"/></svg></span><span class="lbl">Planifiés</span></div>
    <div class="num">${kpi.planned}</div>
    <div class="sub">prochaines consultations</div>
  </div>
  <div class="kpi red">
    <div class="head"><span class="ico"><svg class="i"><use href="#i-x-circle"/></svg></span><span class="lbl">Annulés</span></div>
    <div class="num">${kpi.cancelled}</div>
    <div class="sub">taux d'annulation : ${kpi.cancelPct} %</div>
  </div>
</div>

<div class="split">
  <div class="card flush" data-scope>
    <div class="toolbar">
      <div class="search"><svg class="i"><use href="#i-search"/></svg><input type="search" data-f="q" placeholder="Rechercher un patient ou une spécialité…"></div>
      <select data-f="status">
        <option value="all">Tous les statuts</option>
        <option value="planned">Planifié</option><option value="done">Terminé</option><option value="cancelled">Annulé</option>
      </select>
      <select data-f="spec">
        <option value="all">Toutes les spécialités</option>
        <c:forEach var="s" items="${specialties}"><option value="${s.id}"><c:out value="${s.name}"/></option></c:forEach>
      </select>
      <div class="seg">
        <button type="button" class="on" data-view="table"><svg class="i sm"><use href="#i-list"/></svg>Liste</button>
        <button type="button" data-view="agenda"><svg class="i sm"><use href="#i-calendar"/></svg>Calendrier</button>
      </div>
    </div>

    <div class="scroll-x">
      <table class="t">
        <thead><tr><th>Date et heure</th><th>Patient</th><th>Spécialité</th><th>Statut</th><th style="text-align:right">Actions</th></tr></thead>
        <tbody>
          <c:forEach var="a" items="${rows}">
            <tr data-row data-status="${a.cssClass}" data-spec="${a.specialtyId}" data-date="${a.isoDate}" data-time="${a.timeText}"
                data-title="<c:out value='${a.patientName}'/>" data-sub="${a.statusLabel}" data-color="${a.specialtyColor}"
                data-q="<c:out value='${fn:toLowerCase(a.patientName)} ${fn:toLowerCase(a.specialtyName)} ${fn:toLowerCase(a.professional)}'/>">
              <td class="cell-time"><b>${a.timeText}</b><small>${a.dayText}</small></td>
              <td><div class="who"><span class="av c${a.avatar}">${a.initials}</span>
                <div><b><c:out value="${a.patientName}"/></b><small><c:out value="${a.professional}"/></small></div></div></td>
              <td><span class="spec" style="--dot:${a.specialtyColor}"><c:out value="${a.specialtyName}"/></span></td>
              <td><span class="badge ${a.cssClass}">${a.statusLabel}</span></td>
              <td>
                <div class="row-actions">
                  <c:if test="${a.planned}">
                    <form class="inline-form" method="post" action="${base}/appointments/status">
                      <input type="hidden" name="id" value="${a.id}"><input type="hidden" name="status" value="DONE">
                      <button class="btn sq ok" type="submit" title="Marquer comme terminé" aria-label="Terminer"><svg class="i sm"><use href="#i-check"/></svg></button>
                    </form>
                    <form class="inline-form" method="post" action="${base}/appointments/status" onsubmit="return confirm('Annuler ce rendez-vous ? La demande retournera dans la file.');">
                      <input type="hidden" name="id" value="${a.id}"><input type="hidden" name="status" value="CANCELLED">
                      <button class="btn sq no" type="submit" title="Annuler" aria-label="Annuler"><svg class="i sm"><use href="#i-x"/></svg></button>
                    </form>
                  </c:if>
                  <button class="btn sq info" type="button" title="Historique" aria-label="Historique" data-history data-url="${base}/api/history?id=${a.id}"><svg class="i sm"><use href="#i-history"/></svg></button>
                </div>
              </td>
            </tr>
          </c:forEach>
          <tr class="empty-row" data-empty ${empty rows ? '' : 'hidden'}><td colspan="5">Aucun rendez-vous pour le moment.</td></tr>
        </tbody>
      </table>
    </div>
    <div class="agenda"></div>
    <div class="table-foot">
      <span><span data-count data-suffix=" rendez-vous affiché(s)">${rows.size()} rendez-vous affiché(s)</span></span>
      <span class="r"><span data-sync="Dernière synchro : "></span></span>
    </div>
  </div>

  <div>
    <div class="card">
      <div class="title-ico"><span class="ico"><svg class="i"><use href="#i-percent"/></svg></span><div><b>Répartition</b><small>par statut</small></div></div>
      <c:set var="tot" value="${kpi.total == 0 ? 1 : kpi.total}"/>
      <c:set var="c1" value="${kpi.done * 282.74 / tot}"/>
      <c:set var="c2" value="${kpi.planned * 282.74 / tot}"/>
      <c:set var="c3" value="${kpi.cancelled * 282.74 / tot}"/>
      <div class="donut-row">
        <div class="donut2">
          <svg viewBox="0 0 120 120">
            <circle cx="60" cy="60" r="45" stroke="var(--border)" stroke-dasharray="283 283"/>
            <circle cx="60" cy="60" r="45" stroke="#10b981" stroke-dasharray="0 283" data-len="${c1} 283" stroke-dashoffset="0"/>
            <circle cx="60" cy="60" r="45" stroke="#2563eb" stroke-dasharray="0 283" data-len="${c2} 283" stroke-dashoffset="${-c1}"/>
            <circle cx="60" cy="60" r="45" stroke="#ef4444" stroke-dasharray="0 283" data-len="${c3} 283" stroke-dashoffset="${-(c1 + c2)}"/>
          </svg>
          <div class="c">${kpi.donePct}%</div>
        </div>
        <div class="legend2">
          <div><i style="background:#10b981"></i>Terminés<b>${kpi.done}</b></div>
          <div><i style="background:#2563eb"></i>Planifiés<b>${kpi.planned}</b></div>
          <div><i style="background:#ef4444"></i>Annulés<b>${kpi.cancelled}</b></div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="title-ico green"><span class="ico"><svg class="i"><use href="#i-pulse"/></svg></span><div><b>Charge par spécialité</b><small>consultations programmées</small></div></div>
      <div style="margin-top:6px">
        <c:forEach var="l" items="${kpi.load}">
          <div class="bars-row wide"><span><c:out value="${l.name}"/></span><span class="t"><i data-w="${l.pct}"></i></span><b>${l.count}</b></div>
        </c:forEach>
        <c:if test="${empty kpi.load}"><p class="muted">Aucune consultation.</p></c:if>
      </div>
    </div>

    <div class="card">
      <div class="title-ico orange"><span class="ico"><svg class="i"><use href="#i-sparkle"/></svg></span><div><b>À venir</b><small>prochaines consultations</small></div></div>
      <div class="side-list">
        <c:forEach var="n" items="${kpi.next}">
          <div class="next-item"><span class="tm">${n.time}</span><b><c:out value="${n.patient}"/></b><small><c:out value="${n.sub}"/></small></div>
        </c:forEach>
        <c:if test="${empty kpi.next}"><span class="muted">Aucune consultation planifiée.</span></c:if>
      </div>
    </div>
  </div>
</div>

<dialog class="dlg" id="histDlg">
  <div class="dlg-head">
    <div class="title-ico"><span class="ico"><svg class="i"><use href="#i-history"/></svg></span><div><h3>Historique du rendez-vous</h3><p>Actions enregistrées dans le journal commun.</p></div></div>
    <button class="icon-btn" type="button" data-close aria-label="Fermer"><svg class="i"><use href="#i-x"/></svg></button>
  </div>
  <div class="dlg-body" id="histBody"></div>
  <div class="dlg-foot"><button class="btn ghost" type="button" data-close>Fermer</button></div>
</dialog>

<%@ include file="_assign.jsp" %>
<%@ include file="_footer.jsp" %>
