<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="_header.jsp" %>

<%-- Cette page est seulement le "squelette". dashboard.js la remplit avec les données de la base (JSON)
     et la met à jour toutes les 8 secondes. --%>
<div class="page-head">
  <div>
    <h2>Tableau de bord</h2>
    <p>Vue d'ensemble de l'activité, mise à jour en direct depuis la base de données.</p>
  </div>
  <div class="actions">
    <a class="btn ghost" href="${base}/export?type=queue" title="Télécharger la file au format CSV (Excel)"><svg class="i"><use href="#i-download"/></svg>Exporter</a>
    <a class="btn ghost" href="${base}/slots"><svg class="i"><use href="#i-plus"/></svg>Ajouter des créneaux</a>
    <a class="btn" href="${base}/queue"><svg class="i"><use href="#i-list"/></svg>Ouvrir la file d'attente</a>
  </div>
</div>

<div id="dash" data-base="${pageContext.request.contextPath}">

  <!-- ============ Bandeau d'accueil + illustration ============ -->
  <section class="hero">
    <div>
      <div class="live" id="live"><span class="dot"></span><span id="liveText">Connexion à la base…</span></div>
      <h2 id="greeting">Bonjour</h2>
      <div class="date" id="today"></div>
      <p class="lead" id="lead">Chargement des données…</p>
    </div>

    <!-- Illustration originale : une file de patients triée par urgence, qui mène à un rendez-vous -->
    <div class="hero-art" aria-hidden="true">
      <svg viewBox="0 0 380 250" fill="none">
        <circle cx="190" cy="125" r="112" fill="#fff" opacity=".08"/>
        <!-- croix médicale -->
        <g class="art-float c">
          <circle cx="52" cy="52" r="26" fill="#10b981"/>
          <path d="M52 40v24M40 52h24" stroke="#fff" stroke-width="7" stroke-linecap="round"/>
        </g>
        <!-- file de patients : urgent (rouge) > moyen (orange) > faible (vert) -->
        <g class="art-float">
          <rect x="30" y="86" width="190" height="52" rx="14" fill="#fff"/>
          <rect x="30" y="86" width="9" height="52" rx="4" fill="#dc2626"/>
          <circle cx="66" cy="112" r="14" fill="#fecaca"/><circle cx="66" cy="108" r="5" fill="#dc2626"/><path d="M57 120a9 9 0 0 1 18 0" fill="#dc2626"/>
          <rect x="90" y="101" width="86" height="8" rx="4" fill="#cbd5e1"/><rect x="90" y="117" width="56" height="7" rx="3.5" fill="#e2e8f0"/>
          <rect x="182" y="103" width="28" height="16" rx="8" fill="#dc2626"/>
          <circle cx="226" cy="90" r="9" fill="#dc2626" class="ring"/><circle cx="226" cy="90" r="6" fill="#dc2626"/>
        </g>
        <g class="art-float b">
          <rect x="44" y="146" width="176" height="44" rx="12" fill="#fff" opacity=".95"/>
          <rect x="44" y="146" width="8" height="44" rx="4" fill="#f59e0b"/>
          <circle cx="76" cy="168" r="12" fill="#fde68a"/>
          <rect x="98" y="158" width="72" height="7" rx="3.5" fill="#cbd5e1"/><rect x="98" y="171" width="46" height="6" rx="3" fill="#e2e8f0"/>
          <rect x="178" y="160" width="26" height="14" rx="7" fill="#f59e0b"/>
        </g>
        <g class="art-float c">
          <rect x="58" y="198" width="162" height="38" rx="11" fill="#fff" opacity=".85"/>
          <rect x="58" y="198" width="7" height="38" rx="3.5" fill="#10b981"/>
          <circle cx="86" cy="217" r="10" fill="#a7f3d0"/>
          <rect x="106" y="209" width="60" height="6" rx="3" fill="#cbd5e1"/><rect x="106" y="220" width="38" height="6" rx="3" fill="#e2e8f0"/>
        </g>
        <!-- flèche : de la file vers le rendez-vous -->
        <path class="art-arrow" d="M228 112 C 258 112 262 100 284 100" stroke="#fff" stroke-width="3" stroke-linecap="round"/>
        <!-- calendrier -->
        <g class="art-float b">
          <rect x="268" y="70" width="96" height="108" rx="14" fill="#fff"/>
          <rect x="268" y="70" width="96" height="26" rx="14" fill="#1d4ed8"/><rect x="268" y="84" width="96" height="12" fill="#1d4ed8"/>
          <rect x="286" y="62" width="6" height="16" rx="3" fill="#fff"/><rect x="340" y="62" width="6" height="16" rx="3" fill="#fff"/>
          <g fill="#e2e8f0"><rect x="280" y="106" width="16" height="14" rx="4"/><rect x="302" y="106" width="16" height="14" rx="4"/><rect x="324" y="106" width="16" height="14" rx="4"/>
            <rect x="280" y="126" width="16" height="14" rx="4"/><rect x="324" y="126" width="16" height="14" rx="4"/><rect x="280" y="146" width="16" height="14" rx="4"/><rect x="302" y="146" width="16" height="14" rx="4"/></g>
          <rect x="302" y="126" width="16" height="14" rx="4" fill="#10b981"/>
          <path d="M306 133l4 4 6-8" stroke="#fff" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/>
        </g>
        <!-- battement de coeur -->
        <path class="ecg" d="M232 214 H262 L272 192 L284 232 L296 200 L304 214 H370" stroke="#fff" stroke-width="3.4" stroke-linecap="round" stroke-linejoin="round"/>
      </svg>
    </div>
  </section>

  <!-- ============ Alertes intelligentes ============ -->
  <div class="insights reveal" style="--i:1" id="insights"></div>

  <!-- ============ Chiffres clés ============ -->
  <div class="kpis" id="kpis"></div>

  <!-- ============ Graphiques ============ -->
  <div class="row r2">
    <div class="card reveal" style="--i:3">
      <div class="card-head"><h2>Demandes reçues</h2><small>7 derniers jours</small></div>
      <div class="chart" id="lineChart"></div>
    </div>
    <div class="card reveal" style="--i:4">
      <div class="card-head"><h2>File par priorité</h2><small>validée par un professionnel</small></div>
      <div class="donut-wrap">
        <div class="donut" id="donut"></div>
        <div class="legend" id="legend"></div>
      </div>
    </div>
  </div>

  <div class="row r3">
    <div class="card reveal" style="--i:5">
      <div class="card-head"><h2>Créneaux par spécialité</h2><small>à venir</small></div>
      <div id="bars"></div>
      <div class="key"><span><i style="background:var(--primary)"></i>Pris</span><span><i style="background:var(--green)"></i>Libres</span></div>
    </div>
    <div class="card reveal" style="--i:6">
      <div class="card-head"><h2>Rendez-vous à venir</h2><small>7 prochains jours</small></div>
      <div class="minibars" id="miniBars"></div>
      <div class="timeline" id="timeline"></div>
    </div>
  </div>

  <!-- ============ Demandes à traiter (en direct) ============ -->
  <div class="card reveal" style="--i:7">
    <div class="card-head"><h2>Demandes à traiter en priorité</h2><a class="btn soft small" href="${base}/queue">Voir toute la file</a></div>
    <div id="queueBox"></div>
  </div>

  <!-- ============ Panneau de démonstration (à supprimer à l'intégration) ============ -->
  <div class="card demo reveal" style="--i:8">
    <div><strong>Mode démonstration</strong><div class="muted">Simule l'arrivée d'une demande déjà priorisée par un professionnel : regardez le tableau de bord se mettre à jour tout seul.</div></div>
    <button class="btn" id="simulate"><svg class="i sm"><use href="#i-zap"/></svg>Simuler une nouvelle demande</button>
  </div>
</div>

<script id="initial-data" type="application/json">${initialJson}</script>
<script src="${pageContext.request.contextPath}/js/dashboard.js?v=20261204b"></script>

<%@ include file="_footer.jsp" %>
