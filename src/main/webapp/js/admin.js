/* ==================================================================
   Petits comportements communs à toutes les pages admin (MediPriority, Module C)
   1. menu, cloche
   2. fenêtres (dialog) : <button data-open="idDeLaFenetre">
   3. tableaux : recherche, filtres, onglets, tri
   4. fenêtre « Attribuer un créneau » et fenêtre « Historique »
   (les blocs ci-dessous portent les mêmes numéros)
   ================================================================== */
(function () {
  'use strict';
  function $(id) { return document.getElementById(id); }
  function all(sel, from) { return Array.prototype.slice.call((from || document).querySelectorAll(sel)); }
  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }

  /* ---------- 1. Menu, cloche ---------- */
  $('menuToggle').addEventListener('click', function () {
    if (window.innerWidth > 900) document.body.classList.toggle('collapsed');
    else $('sidebar').classList.toggle('open');
  });
  document.addEventListener('click', function (e) {
    var s = $('sidebar');
    if (s.classList.contains('open') && !s.contains(e.target) && !$('menuToggle').contains(e.target)) s.classList.remove('open');
    all('.dropdown.open').forEach(function (d) { if (!d.contains(e.target) && !e.target.closest('[data-menu]')) d.classList.remove('open'); });
    var btn = e.target.closest('[data-menu]');
    if (btn) $(btn.getAttribute('data-menu')).classList.toggle('open');
  });

  /* Les messages de succès disparaissent seuls */
  all('.alert.success').forEach(function (a) { setTimeout(function () { a.style.transition = 'opacity .5s'; a.style.opacity = '0'; setTimeout(function () { a.remove(); }, 500); }, 6000); });

  /* ---------- 2. Fenêtres ---------- */
  function openDialog(id) { var d = $(id); if (d && d.showModal) d.showModal(); }
  document.addEventListener('click', function (e) {
    var o = e.target.closest('[data-open]');
    if (o) { e.preventDefault(); openDialog(o.getAttribute('data-open')); }
    var c = e.target.closest('[data-close]');
    if (c) c.closest('dialog').close();
    if (e.target.tagName === 'DIALOG') e.target.close();          // clic sur le fond sombre
  });

  /* Modèles de génération rapide (préremplissent la fenêtre) */
  all('[data-preset]').forEach(function (b) {
    b.addEventListener('click', function () {
      var p = b.getAttribute('data-preset').split('|');
      if ($('genFrom')) { $('genFrom').value = p[0]; $('genTo').value = p[1]; $('genDays').value = p[2]; }
      all('[data-preset]').forEach(function (x) { x.classList.toggle('soft', x === b); x.classList.toggle('ghost', x !== b); });
    });
  });
  all('[data-preset-open]').forEach(function (b) {                // menu « Modèles » : ouvre la fenêtre déjà remplie
    b.addEventListener('click', function (e) {
      e.preventDefault();
      var p = b.getAttribute('data-preset-open').split('|');
      $('genFrom').value = p[0]; $('genTo').value = p[1]; $('genDays').value = p[2];
      $('modelsMenu').classList.remove('open');
      openDialog('genDlg');
    });
  });

  /* ---------- 3. Tableaux filtrables ---------- */
  all('[data-scope]').forEach(function (scope) {
    var rows = all('tbody tr[data-row]', scope);
    var controls = all('[data-f]', scope);
    var emptyRow = scope.querySelector('[data-empty]');
    var counter = scope.querySelector('[data-count]');

    function apply() {
      var shown = 0;
      rows.forEach(function (r) {
        var ok = controls.every(function (c) {
          var v = c.tagName === 'BUTTON' ? (c.classList.contains('on') ? c.getAttribute('data-v') : '') : c.value;
          if (!v || v === 'all') return true;
          if (c.getAttribute('data-f') === 'q') return (r.getAttribute('data-q') || '').indexOf(v.trim().toLowerCase()) !== -1;
          return r.getAttribute('data-' + c.getAttribute('data-f')) === v;
        });
        r.hidden = !ok;
        if (ok) shown++;
      });
      if (emptyRow) emptyRow.hidden = shown !== 0;
      if (counter) counter.textContent = shown + (counter.getAttribute('data-suffix') || '');
    }

    controls.forEach(function (c) {
      if (c.tagName === 'BUTTON') {                                 // onglets Toutes / Actives / Inactives
        c.addEventListener('click', function () {
          all('[data-f="' + c.getAttribute('data-f') + '"]', scope).forEach(function (x) { x.classList.toggle('on', x === c); });
          apply();
        });
      } else {
        c.addEventListener('input', apply);
        c.addEventListener('change', apply);
      }
    });

    /* Tri par nom (page Spécialités) */
    var sortBtn = scope.querySelector('[data-sort]');
    if (sortBtn) {
      var asc = false;                              // 1er clic : A→Z
      sortBtn.addEventListener('click', function () {
        var body = rows[0].parentNode;
        asc = !asc;
        rows.slice().sort(function (a, b) {
          return (asc ? 1 : -1) * a.getAttribute('data-name').localeCompare(b.getAttribute('data-name'), 'fr');
        }).forEach(function (r) { body.insertBefore(r, emptyRow); });
        sortBtn.querySelector('span').textContent = asc ? 'Trier par nom (A→Z)' : 'Trier par nom (Z→A)';
      });
    }

  });

  /* ---------- 4a. Fenêtre « Attribuer un créneau » ---------- */
  var dataEl = $('assignData');
  if (dataEl) {
    var D = JSON.parse(dataEl.textContent);
    var selReq = $('asReq'), selSlot = $('asSlot'), submit = $('asSubmit'), msg = $('asMsg');

    function fillSlots(preferSlot) {
      var req = D.requests.filter(function (r) { return String(r.id) === selReq.value; })[0];
      var list = req && req.specialtyId != null ? (D.slots[String(req.specialtyId)] || []) : [];
      selSlot.innerHTML = list.map(function (s) { return '<option value="' + s.id + '">' + esc(s.label) + '</option>'; }).join('');
      if (preferSlot) selSlot.value = String(preferSlot);
      var ok = !!req && list.length > 0;
      submit.disabled = !ok;
      msg.textContent = !req ? 'La file d\'attente est vide : aucune demande à planifier.'
        : (list.length ? '' : 'Aucun créneau libre pour la spécialité « ' + req.specialty + ' ». Ajoutez-en dans « Créneaux ».');
    }
    function fillRequests(onlySpecialty, preferReq) {
      var list = D.requests.filter(function (r) { return onlySpecialty == null || String(r.specialtyId) === String(onlySpecialty); });
      selReq.innerHTML = list.map(function (r) { return '<option value="' + r.id + '">' + esc(r.patient) + ' · ' + esc(r.specialty) + ' · ' + esc(r.level) + '</option>'; }).join('');
      if (preferReq) selReq.value = String(preferReq);
    }
    selReq.addEventListener('change', function () { fillSlots(); });

    document.addEventListener('click', function (e) {
      var b = e.target.closest('[data-assign]');
      if (!b) return;
      e.preventDefault();
      var slotId = b.getAttribute('data-slot'), reqId = b.getAttribute('data-req'), spec = b.getAttribute('data-spec');
      fillRequests(slotId ? spec : null, reqId);
      fillSlots(slotId);
      openDialog('assignDlg');
    });
  }

  /* ---------- 4b. Fenêtre « Historique » d'un rendez-vous ---------- */
  document.addEventListener('click', function (e) {
    var b = e.target.closest('[data-history]');
    if (!b) return;
    var box = $('histBody');
    box.innerHTML = '<p class="muted">Chargement…</p>';
    openDialog('histDlg');
    fetch(b.getAttribute('data-url'), { credentials: 'same-origin', cache: 'no-store' })
      .then(function (r) { return r.json(); })
      .then(function (items) {
        box.innerHTML = items.length ? '<div class="timeline-h">' + items.map(function (i) {
          return '<div class="ev"><i></i><div><b>' + esc(i.action) + '</b><small>' + esc(i.when) + (i.who ? ' · ' + esc(i.who) : '') + '</small>'
               + (i.details ? '<small>' + esc(i.details) + '</small>' : '') + '</div></div>';
        }).join('') + '</div>' : '<p class="muted">Aucun historique enregistré pour ce rendez-vous.</p>';
      })
      .catch(function () { box.innerHTML = '<p class="muted">Impossible de charger l\'historique.</p>'; });
  });

  /* ---------- Divers : « Dernière synchro », barres animées, bouton Actualiser ---------- */
  all('[data-sync]').forEach(function (el) {
    var t0 = Date.now(), prefix = el.getAttribute('data-sync');
    function tick() {
      var s = Math.round((Date.now() - t0) / 1000);
      el.textContent = prefix + (s < 10 ? 'à l\'instant' : (s < 60 ? 'il y a ' + s + ' s' : 'il y a ' + Math.floor(s / 60) + ' min'));
    }
    tick(); setInterval(tick, 5000);
  });
  requestAnimationFrame(function () { requestAnimationFrame(function () {
    all('.bars-row .t i[data-w]').forEach(function (i) { i.style.width = i.getAttribute('data-w') + '%'; });
    all('.donut2 circle[data-len]').forEach(function (c) { c.setAttribute('stroke-dasharray', c.getAttribute('data-len')); });
  }); });
  all('[data-reload]').forEach(function (b) { b.addEventListener('click', function () { location.reload(); }); });
  /* Formulaire « Ajouter un créneau » : la date proposée est demain (le créneau doit être dans le futur) */
  var slotDate = document.getElementById('slotDate');
  if (slotDate && !slotDate.value) {
    var d = new Date(); d.setDate(d.getDate() + 1);
    slotDate.value = d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
  }
})();
