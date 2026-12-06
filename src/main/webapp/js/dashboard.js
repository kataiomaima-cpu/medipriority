/* ==================================================================
   Tableau de bord administrateur - MediPriority (Module C)

   Comment ça marche, en 4 idées :
   1. Le serveur (DashboardService) calcule les chiffres depuis MySQL et les envoie en JSON.
   2. Au chargement, le JSON est déjà dans la page (<script id="initial-data">).
   3. Ensuite, toutes les 8 secondes, on redemande le JSON à /admin/api/dashboard.
   4. render(data) redessine uniquement ce qui a changé, avec des animations.
   ================================================================== */
(function () {
  'use strict';

  var root = document.getElementById('dash');
  var BASE = root.getAttribute('data-base');                    // ex : /medipriority
  var data = JSON.parse(document.getElementById('initial-data').textContent);
  var reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var lastUpdate = Date.now();
  var cache = {};                                                // dernière valeur dessinée de chaque bloc

  function $(id) { return document.getElementById(id); }
  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function changed(key, value) {                                  // vrai si la valeur a changé depuis le dernier dessin
    var s = JSON.stringify(value);
    if (cache[key] === s) return false;
    cache[key] = s;
    return true;
  }

  /* ---------- Animation d'un nombre qui "monte" ---------- */
  function countUp(el, to) {
    var from = parseFloat(el.getAttribute('data-v')) || 0;
    el.setAttribute('data-v', to);
    if (reduceMotion || from === to) { el.textContent = to; return; }
    var start = null, duration = 900;
    function step(ts) {
      if (start === null) start = ts;
      var p = Math.min((ts - start) / duration, 1);
      var eased = 1 - Math.pow(1 - p, 3);                         // ralentit à la fin
      el.textContent = Math.round(from + (to - from) * eased);
      if (p < 1) requestAnimationFrame(step);
    }
    requestAnimationFrame(step);
  }

  /* ---------- Notifications (toasts) ---------- */
  function toast(message, type) {
    var t = document.createElement('div');
    t.className = 'toast ' + (type || '');
    t.textContent = message;
    $('toasts').appendChild(t);
    setTimeout(function () { t.classList.add('out'); setTimeout(function () { t.remove(); }, 300); }, 5000);
  }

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
    if (!changed('insights', d.insights)) return;
    var icons = { danger: '!', warn: '⚠', ok: '✓', info: 'i' };
    $('insights').innerHTML = d.insights.slice(0, 3).map(function (i, n) {
      var action = i.link ? '<a class="btn small ' + (i.type === 'danger' ? '' : 'ghost') + '" href="' + BASE + i.link + '">' + esc(i.action) + '</a>' : '';
      return '<div class="insight ' + i.type + '" style="animation-delay:' + n * 80 + 'ms"><div class="ico">' + (icons[i.type] || 'i') + '</div>'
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
    var box = $('kpis');
    if (!box.children.length) {                                    // 1re fois : on construit les cartes
      box.innerHTML = KPIS.map(function (c, n) {
        return '<div class="kpi reveal ' + c.color + '" style="--i:' + (n + 2) + '" data-key="' + c.key + '">'
          + '<div class="head"><span class="ico"><svg class="i"><use href="#i-' + c.icon + '"/></svg></span><span class="lbl">' + c.label + '</span></div>'
          + '<div class="num" data-v="0">0</div><div class="sub"></div></div>';
      }).join('');
    }
    KPIS.forEach(function (c) {
      var card = box.querySelector('[data-key="' + c.key + '"]');
      var num = card.querySelector('.num');
      var value = d.kpi[c.key];
      if (parseFloat(num.getAttribute('data-v')) !== value) {
        if (num.getAttribute('data-v') !== '0') { card.classList.remove('bump'); void card.offsetWidth; card.classList.add('bump'); }
        countUp(num, value);
      }
      card.querySelector('.sub').innerHTML = c.sub(d.kpi);
    });
  }

  /* ============================ COURBE (SVG dessiné à la main) ============================ */
  function renderLine(d) {
    if (!changed('line', d.requests7)) return;
    var labels = d.requests7.labels, values = d.requests7.values;
    var W = 620, H = 230, padL = 30, padR = 14, padT = 14, padB = 28;
    var max = Math.max(4, Math.max.apply(null, values));
    max = Math.ceil(max / 4) * 4;                                  // graduation "ronde"
    var stepX = (W - padL - padR) / (values.length - 1);
    function x(i) { return padL + i * stepX; }
    function y(v) { return padT + (H - padT - padB) * (1 - v / max); }

    var path = 'M' + x(0) + ' ' + y(values[0]);
    for (var i = 1; i < values.length; i++) {                      // courbe lissée
      var cx = (x(i - 1) + x(i)) / 2;
      path += ' C' + cx + ' ' + y(values[i - 1]) + ' ' + cx + ' ' + y(values[i]) + ' ' + x(i) + ' ' + y(values[i]);
    }
    var area = path + ' L' + x(values.length - 1) + ' ' + (H - padB) + ' L' + x(0) + ' ' + (H - padB) + ' Z';

    var grid = '';
    for (var g = 0; g <= 4; g++) {
      var gv = max / 4 * g, gy = y(gv);
      grid += '<line class="grid-line" x1="' + padL + '" x2="' + (W - padR) + '" y1="' + gy + '" y2="' + gy + '"/>'
            + '<text class="axis" x="' + (padL - 8) + '" y="' + (gy + 4) + '" text-anchor="end">' + Math.round(gv) + '</text>';
    }
    var xs = labels.map(function (l, i) { return '<text class="axis" x="' + x(i) + '" y="' + (H - 6) + '" text-anchor="middle">' + l + '</text>'; }).join('');
    var dots = values.map(function (v, i) {
      return '<circle class="dot" cx="' + x(i) + '" cy="' + y(v) + '" style="animation-delay:' + (0.9 + i * 0.1) + 's"><title>' + labels[i] + ' : ' + v + ' demande(s)</title></circle>';
    }).join('');

    $('lineChart').innerHTML = '<svg viewBox="0 0 ' + W + ' ' + H + '">'
      + '<defs><linearGradient id="areaGrad" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2563eb" stop-opacity=".35"/><stop offset="1" stop-color="#2563eb" stop-opacity="0"/></linearGradient></defs>'
      + grid + xs + '<path class="area" d="' + area + '"/><path class="line" pathLength="1" d="' + path + '"/>' + dots + '</svg>';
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
    if (changed('donut', d.priority)) {
      var circles = '<circle class="ring-bg" cx="90" cy="90" r="' + R + '" stroke-dasharray="' + C + ' ' + C + '"/>';
      var offset = 0;
      LEVELS.forEach(function (l) {
        var len = total === 0 ? 0 : d.priority[l.key] / total * C;
        circles += '<circle data-len="' + len + '" cx="90" cy="90" r="' + R + '" stroke="' + l.color + '" stroke-dasharray="0 ' + C + '" stroke-dashoffset="' + (-offset) + '"/>';
        offset += len;
      });
      $('donut').innerHTML = '<svg viewBox="0 0 180 180">' + circles + '</svg><div class="center"><b data-v="0">0</b><span>en file</span></div>';
      requestAnimationFrame(function () {                          // 2e image : les arcs "se remplissent"
        requestAnimationFrame(function () {
          $('donut').querySelectorAll('circle[data-len]').forEach(function (c) {
            c.setAttribute('stroke-dasharray', c.getAttribute('data-len') + ' ' + C);
          });
        });
      });
      $('legend').innerHTML = LEVELS.map(function (l) {
        var n = d.priority[l.key], pct = total ? Math.round(n / total * 100) : 0;
        return '<div><i style="background:' + l.color + '"></i>' + l.label + '<b>' + n + ' <span class="muted">(' + pct + ' %)</span></b></div>';
      }).join('');
    }
    countUp($('donut').querySelector('.center b'), total);
  }

  /* ============================ SPÉCIALITÉS (barres) ============================ */
  function renderBars(d) {
    if (!changed('bars', d.specialties)) return;
    var max = Math.max.apply(null, d.specialties.map(function (s) { return s.free + s.taken; }).concat([1]));
    $('bars').innerHTML = d.specialties.map(function (s) {
      var pill = s.waiting > 0 ? '<span class="pill-wait ' + (s.waiting > s.free ? 'bad' : '') + '">' + s.waiting + ' en attente</span>' : '';
      return '<div class="bar-row"><div class="name"><span>' + esc(s.name) + '</span><span>' + pill + ' <small>' + s.free + ' libres / ' + s.taken + ' pris</small></span></div>'
           + '<div class="track"><i class="taken" data-w="' + (s.taken / max * 100) + '"></i><i class="free" data-w="' + (s.free / max * 100) + '"></i></div></div>';
    }).join('') || '<div class="empty">Aucune spécialité : ajoutez-en dans le menu.</div>';
    requestAnimationFrame(function () { requestAnimationFrame(function () {
      $('bars').querySelectorAll('i[data-w]').forEach(function (i) { i.style.width = i.getAttribute('data-w') + '%'; });
    }); });
  }

  /* ============================ RENDEZ-VOUS À VENIR ============================ */
  function renderUpcoming(d) {
    if (changed('mini', d.appointments7)) {
      var v = d.appointments7.values, max = Math.max.apply(null, v.concat([1]));
      $('miniBars').innerHTML = v.map(function (n, i) {
        return '<div><b>' + n + '</b><i data-h="' + (n / max * 100) + '"></i>' + d.appointments7.labels[i].slice(0, 5) + '</div>';
      }).join('');
      requestAnimationFrame(function () { requestAnimationFrame(function () {
        $('miniBars').querySelectorAll('i[data-h]').forEach(function (i) { i.style.height = Math.max(5, i.getAttribute('data-h') * 0.55) + 'px'; });
      }); });
    }
    if (changed('timeline', d.upcoming)) {
      $('timeline').innerHTML = d.upcoming.map(function (a, n) {
        return '<div class="tl-item" style="animation-delay:' + n * 90 + 'ms"><div class="tl-date">' + esc(a.date) + '</div>'
             + '<div><div class="who">' + esc(a.patient) + '</div><div class="what">' + esc(a.specialty) + '</div></div></div>';
      }).join('') || '<div class="empty">Aucun rendez-vous planifié pour le moment.</div>';
    }
  }

  /* ============================ TABLEAU DES DEMANDES ============================ */
  var knownRequests = null;                                        // pour repérer les nouvelles lignes

  function waitText(ms) {
    var min = Math.max(0, Math.floor(ms / 60000));
    if (min < 60) return min + ' min';
    var h = Math.floor(min / 60);
    if (h < 48) return h + ' h ' + (min % 60 < 10 ? '0' : '') + (min % 60);
    return Math.floor(h / 24) + ' j';
  }
  function waitClass(ms) { var h = ms / 3600000; return h > 72 ? 'high' : (h > 24 ? 'mid' : ''); }

  function renderQueue(d) {
    if (!changed('queue', d.queue)) return;
    var ids = d.queue.map(function (q) { return q.requestId; });
    if (!d.queue.length) { $('queueBox').innerHTML = '<div class="empty">🎉 La file est vide : toutes les demandes ont un rendez-vous.</div>'; knownRequests = ids; return; }

    var now = Date.now();
    var rows = d.queue.map(function (q, n) {
      var isNew = knownRequests && knownRequests.indexOf(q.requestId) === -1;
      var wait = now - q.createdMillis;
      var action = q.slotId
        ? '<form class="inline-form" method="post" action="' + BASE + '/admin/queue/assign">'
          + '<input type="hidden" name="requestId" value="' + q.requestId + '"><input type="hidden" name="slotId" value="' + q.slotId + '"><input type="hidden" name="from" value="dashboard">'
          + '<span class="slot-suggest">' + esc(q.slotLabel) + '</span><button class="btn small success" type="submit">Attribuer</button></form>'
        : '<a class="btn small ghost" href="' + BASE + '/admin/slots">Aucun créneau : en ajouter</a>';
      return '<tr class="row-in ' + (isNew ? 'new-row' : '') + '" style="animation-delay:' + n * 60 + 'ms">'
        + '<td><strong>' + (n + 1) + '</strong></td><td>' + esc(q.patient) + '</td><td>' + esc(q.specialty) + '</td>'
        + '<td><span class="badge ' + q.css + (q.css === 'urgent' ? ' pulse' : '') + '">' + q.label + '</span></td>'
        + '<td><span class="wait ' + waitClass(wait) + '" data-created="' + q.createdMillis + '">' + waitText(wait) + '</span></td>'
        + '<td>' + action + '</td></tr>';
    }).join('');
    $('queueBox').innerHTML = '<table class="t"><thead><tr><th>#</th><th>Patient</th><th>Spécialité</th><th>Priorité</th><th>Attente</th><th>Créneau suggéré</th></tr></thead><tbody>' + rows + '</tbody></table>';
    knownRequests = ids;
  }

  // Les durées d'attente avancent toutes seules (sans appeler le serveur)
  setInterval(function () {
    document.querySelectorAll('.wait[data-created]').forEach(function (el) {
      var ms = Date.now() - Number(el.getAttribute('data-created'));
      el.textContent = waitText(ms);
      el.className = 'wait ' + waitClass(ms);
    });
  }, 30000);

  /* ============================ INDICATEUR "EN DIRECT" ============================ */
  function setLive(ok, message) {
    var live = $('live');
    live.classList.toggle('off', !ok);
    $('liveText').textContent = message;
  }
  setInterval(function () {                                        // "mis à jour il y a X s"
    if ($('live').classList.contains('off')) return;
    var s = Math.round((Date.now() - lastUpdate) / 1000);
    $('liveText').textContent = 'En direct · mis à jour il y a ' + s + ' s';
  }, 1000);

  /* ============================ ASSEMBLAGE ============================ */
  function render(d) {
    renderHero(d);
    renderInsights(d);
    renderKpis(d);
    renderLine(d);
    renderDonut(d);
    renderBars(d);
    renderUpcoming(d);
    renderQueue(d);
  }

  function notify(oldData, newData) {                              // petites notifications quand quelque chose change
    if (newData.kpi.urgent > oldData.kpi.urgent) toast('🚨 Nouvelle demande URGENTE dans la file', 'danger');
    else if (newData.kpi.waiting > oldData.kpi.waiting) toast('📥 Nouvelle demande dans la file d\'attente');
    else if (newData.kpi.waiting < oldData.kpi.waiting) toast('✅ Une demande a reçu son rendez-vous', 'ok');
  }

  /* ---------- Rafraîchissement automatique toutes les 8 secondes ---------- */
  function refresh() {
    return fetch(BASE + '/admin/api/dashboard', { cache: 'no-store', credentials: 'same-origin' })
      .then(function (r) {
        var isJson = (r.headers.get('content-type') || '').indexOf('json') !== -1;
        if (!r.ok || !isJson) throw new Error('session');           // ex : session expirée -> page de connexion
        return r.json();
      })
      .then(function (fresh) {
        notify(data, fresh);
        data = fresh;
        lastUpdate = Date.now();
        setLive(true, 'En direct · mis à jour à l\'instant');
        render(fresh);
      })
      .catch(function () { setLive(false, 'Connexion perdue : nouvelle tentative…'); });
  }
  setInterval(function () { if (!document.hidden) refresh(); }, 8000);
  document.addEventListener('visibilitychange', function () { if (!document.hidden) refresh(); });

  /* ---------- Bouton "Simuler une nouvelle demande" (démonstration) ---------- */
  $('simulate').addEventListener('click', function () {
    var btn = this;
    btn.disabled = true;
    fetch(BASE + '/dev/module-c/simulate', { method: 'POST', credentials: 'same-origin' })
      .then(function () { return refresh(); })
      .then(function () { btn.disabled = false; });
  });

  // Le mode sombre change les couleurs via CSS : on redessine la courbe et l'anneau pour rester cohérent
  document.addEventListener('themechange', function () { delete cache.line; renderLine(data); });

  setLive(true, 'En direct');
  render(data);
})();
