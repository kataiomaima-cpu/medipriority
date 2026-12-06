<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Fenêtre « Attribuer un créneau » (utilisée par la file d'attente, les créneaux et les rendez-vous).
     admin.js la remplit avec le JSON ci-dessous : demandes en attente + créneaux libres de leur spécialité. --%>
<script id="assignData" type="application/json">${assignJson}</script>
<dialog class="dlg" id="assignDlg">
  <form method="post" action="${base}/queue/assign">
    <input type="hidden" name="from" value="${active}">
    <div class="dlg-head">
      <div class="title-ico"><span class="ico"><svg class="i"><use href="#i-calendar"/></svg></span>
        <div><h3>Attribuer un créneau</h3><p>Choisissez la demande, puis un créneau libre de la même spécialité.</p></div></div>
      <button class="icon-btn" type="button" data-close aria-label="Fermer"><svg class="i"><use href="#i-x"/></svg></button>
    </div>
    <div class="dlg-body">
      <div class="field"><label>Demande en attente</label><select name="requestId" id="asReq"></select></div>
      <div class="field"><label>Créneau libre</label><select name="slotId" id="asSlot"></select></div>
      <p class="hint" id="asMsg"></p>
    </div>
    <div class="dlg-foot">
      <button class="btn ghost" type="button" data-close>Annuler</button>
      <button class="btn" type="submit" id="asSubmit"><svg class="i sm"><use href="#i-check"/></svg>Attribuer</button>
    </div>
  </form>
</dialog>
