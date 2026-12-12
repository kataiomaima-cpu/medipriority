/* ==================================================================
   Tableau de bord administrateur - MediPriority (Module C)

   Comment ça marche, en 3 idées :
   1. Le serveur (DashboardService) calcule les chiffres depuis MySQL et les envoie en JSON.
   2. Au chargement, le JSON est déjà dans la page (<script id="initial-data">).
   3. render(data) dessine les cartes, l'anneau des priorités, les barres et les tableaux.
   (Pour voir de nouvelles données, on recharge la page.)
   ================================================================== */
(function () {
  'use strict';

  var root = document.getElementById('dash');
  var BASE = root.getAttribute('data-base');                    // ex : /medipriority
  var data = JSON.parse(document.getElementById('initial-data').textContent);

  function $(id) { return document.getElementById(id); }
  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  /* ============================ BANDEAU ============================ */
  function renderHero(d) {
    var h = new Date().getHours();
    var hello = h < 12 ? 'Bonjour' : (h < 18 ? 'Bon après-midi' : 'Bonsoir');
    var first = (d.admin || '').split(' ')[0];
    $('greeting').textContent = hello + ', ' + first + ' 👋';
    var day = new Date().toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
    $('today').textContent = day.charAt(0).toUpperCase() + day.slice(1);
    var k = d.kpi;
    var lead;
    if (k.waiting === 0) lead = 'Aucune demande n\'attend : la file est vide. Vous pouvez préparer de nouveaux créneaux.';
    else lead = k.waiting + (k.waiting > 1 ? ' demandes attendent' : ' demande attend') + ' un rendez-vous'
              + (k.urgent > 0 ? ', dont ' + k.urgent + ' urgente' + (k.urgent > 1 ? 's' : '') + '.' : '.')
              + ' Les soins sont organisés selon l\'urgence validée par les professionnels.';
    $('lead').textContent = lead;
  }

  /* ============================ ALERTES ============================ */
  function renderInsights(d) {
    var icons = { danger: '!', warn: '⚠', ok: '✓', info: 'i' };
    $('insights').innerHTML = d.insights.slice(0, 3).map(function (i) {
      var action = i.link ? '<a class="btn small ' + (i.type === 'danger' ? '' : 'ghost') + '" href="' + BASE + i.link + '">' + esc(i.action) + '</a>' : '';
      return '<div class="insight ' + i.type + '"><div class="ico">' + (icons[i.type] || 'i') + '</div>'
           + '<div class="txt">' + esc(i.text) + '</div>' + action + '</div>';
    }).join('');
  }

  /* ============================ CHIFFRES CLÉS ============================ */
  var KPIS = [
    { key: 'waiting', label: 'Demandes dans la file', color: 'orange', icon: 'inbox',
      sub: function (k) { return k.urgent > 0 ? '<b class="down">' + k.urgent + ' urgente(s)</b> à traiter' : 'aucune urgence'; } },
    { key: 'requestsToday', label: 'Demandes aujourd\'hui', color: 'blue', icon: 'plus-square', trend: true,
      sub: function (k) { return trendHtml(k.requestsTrend) + ' · ' + k.requests + ' au total'; } },
    { key: 'planned', label: 'Rendez-vous planifiés', color: 'green', icon: 'calendar',
      sub: function (k) { return k.plannedToday + ' aujourd\'hui'; } },
    { key: 'freeSlots', label: 'Créneaux libres', color: 'teal', icon: 'clock',
      sub: function (k) { return k.occupancy + ' % occupés · ' + k.specialties + ' spécialités'; } }
  ];

  function trendHtml(pct) {
    if (pct === null || pct === undefined) return 'nouveau';
    if (pct > 0) return '<b class="up">+' + pct + ' %</b> vs. hier';
    if (pct < 0) return '<b class="down">' + pct + ' %</b> vs. hier';
    return 'stable vs. hier';
  }

  function renderKpis(d) {
    $('kpis').innerHTML = KPIS.map(function (c) {
      return '<div class="kpi ' + c.color + '">'
        + '<div class="head"><span class="ico"><svg class="i"><use href="#i-' + c.icon + '"/></svg></span><span class="lbl">' + c.label + '</span></div>'
        + '<div class="num">' + d.kpi[c.key] + '</div><div class="sub">' + c.sub(d.kpi) + '</div></div>';
    }).join('');
  }

  /* ============================ ANNEAU DES PRIORITÉS ============================ */
  var LEVELS = [
    { key: 'urgent', label: 'Urgente', color: '#dc2626' },
    { key: 'high', label: 'Élevée', color: '#f59e0b' },
    { key: 'medium', label: 'Moyenne', color: '#2563eb' },
    { key: 'low', label: 'Faible', color: '#10b981' }
  ];

  function renderDonut(d) {
    var total = LEVELS.reduce(function (s, l) { return s + d.priority[l.key]; }, 0);
    var R = 70, C = 2 * Math.PI * R;
    var circles = '<circle class="ring-bg" cx="90" cy="90" r="' + R + '" stroke-dasharray="' + C + ' ' + C + '"/>';
    var offset = 0;
    LEVELS.forEach(function (l) {
      var len = total === 0 ? 0 : d.priority[l.key] / total * C;
      circles += '<circle cx="90" cy="90" r="' + R + '" stroke="' + l.color + '" stroke-dasharray="' + len + ' ' + C + '" stroke-dashoffset="' + (-offset) + '"/>';
      offset += len;
    });
    $('donut').innerHTML = '<svg viewBox="0 0 180 180">' + circles + '</svg><div class="center"><b>' + total + '</b><span>en file</span></div>';
    $('legend').innerHTML = LEVELS.map(function (l) {
      var n = d.priority[l.key], pct = total ? Math.round(n / total * 100) : 0;
      return '<div><i style="background:' + l.color + '"></i>' + l.label + '<b>' + n + ' <span class="muted">(' + pct + ' %)</span></b></div>';
    }).join('');
  }

  /* ============================ SPÉCIALITÉS (barres) ============================ */
  function renderBars(d) {
    var max = Math.max.apply(null, d.specialties.map(function (s) { return s.free + s.taken; }).concat([1]));
    $('bars').innerHTML = d.specialties.map(function (s) {
      var pill = s.waiting > 0 ? '<span class="pill-wait ' + (s.waiting > s.free ? 'bad' : '') + '">' + s.waiting + ' en attente</span>' : '';
      return '<div class="bar-row"><div class="name"><span>' + esc(s.name) + '</span><span>' + pill + ' <small>' + s.free + ' libres / ' + s.taken + ' pris</small></span></div>'
           + '<div class="track"><i class="taken" style="width:' + (s.taken / max * 100) + '%"></i><i class="free" style="width:' + (s.free / max * 100) + '%"></i></div></div>';
    }).join('') || '<div class="empty">Aucune spécialité : ajoutez-en dans le menu.</div>';
  }

  /* ============================ RENDEZ-VOUS À VENIR ============================ */
  function renderUpcoming(d) {
    $('timeline').innerHTML = d.upcoming.map(function (a) {
      return '<div class="tl-item"><div class="tl-date">' + esc(a.date) + '</div>'
           + '<div><div class="who">' + esc(a.patient) + '</div><div class="what">' + esc(a.specialty) + '</div></div></div>';
    }).join('') || '<div class="empty">Aucun rendez-vous planifié pour le moment.</div>';
  }

  function waitText(ms) {
    var min = Math.max(0, Math.floor(ms / 60000));
    if (min < 60) return min + ' min';
    var h = Math.floor(min / 60);
    if (h < 48) return h + ' h ' + (min % 60 < 10 ? '0' : '') + (min % 60);
    return Math.floor(h / 24) + ' j';
  }
  function waitClass(ms) { var h = ms / 3600000; return h > 72 ? 'high' : (h > 24 ? 'mid' : ''); }

  function renderQueue(d) {
    if (!d.queue.length) { $('queueBox').innerHTML = '<div class="empty">🎉 La file est vide : toutes les demandes ont un rendez-vous.</div>'; return; }

    var now = Date.now();
    var rows = d.queue.map(function (q, n) {
      var wait = now - q.createdMillis;
      var action = q.slotId
        ? '<form class="inline-form" method="post" action="' + BASE + '/admin/queue/assign">'
          + '<input type="hidden" name="requestId" value="' + q.requestId + '"><input type="hidden" name="slotId" value="' + q.slotId + '"><input type="hidden" name="from" value="dashboard">'
          + '<span class="slot-suggest">' + esc(q.slotLabel) + '</span><button class="btn small success" type="submit">Attribuer</button></form>'
        : '<a class="btn small ghost" href="' + BASE + '/admin/slots">Aucun créneau : en ajouter</a>';
      return '<tr>'
        + '<td><strong>' + (n + 1) + '</strong></td><td>' + esc(q.patient) + '</td><td>' + esc(q.specialty) + '</td>'
        + '<td><span class="badge ' + q.css + '' + '">' + q.label + '</span></td>'
        + '<td><span class="wait ' + waitClass(wait) + '" data-created="' + q.createdMillis + '">' + waitText(wait) + '</span></td>'
        + '<td>' + action + '</td></tr>';
    }).join('');
    $('queueBox').innerHTML = '<table class="t"><thead><tr><th>#</th><th>Patient</th><th>Spécialité</th><th>Priorité</th><th>Attente</th><th>Créneau suggéré</th></tr></thead><tbody>' + rows + '</tbody></table>';
  }

  /* ============================ ASSEMBLAGE ============================ */
  function render(d) {
    renderHero(d);
    renderInsights(d);
    renderKpis(d);
    renderDonut(d);
    renderBars(d);
    renderUpcoming(d);
    renderQueue(d);
  }

  render(data);
})();
