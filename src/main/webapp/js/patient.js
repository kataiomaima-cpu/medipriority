/*
 * MediPriority - espace patient : petites améliorations de confort.
 * Le serveur reste l'unique juge de la validité (taille, type, nombre de fichiers) :
 * ce script ne fait qu'aider l'utilisateur avant l'envoi.
 */
(function () {
    "use strict";

    var form = document.getElementById("request-form");
    if (!form) { return; }                      // on n'est pas sur la page « Nouvelle demande »

    var maxFiles = parseInt(form.dataset.maxFiles, 10);
    var maxBytes = parseInt(form.dataset.maxMb, 10) * 1024 * 1024;
    var allowedExtensions = ["pdf", "jpg", "jpeg", "png"];

    var specialty = document.getElementById("specialtyId");
    var reason = document.getElementById("reason");
    var counter = document.getElementById("reason-counter");
    var input = document.getElementById("documents");
    var dropzone = document.getElementById("dropzone");
    var list = document.getElementById("file-list");
    var submitButton = document.getElementById("submit-button");

    var recapSpecialty = document.getElementById("recap-specialty");
    var recapReason = document.getElementById("recap-reason");
    var recapFiles = document.getElementById("recap-files");

    var files = [];                              // fichiers choisis (tableau modifiable, contrairement à input.files)

    function formatSize(bytes) {
        if (bytes < 1024) { return bytes + " o"; }
        if (bytes < 1024 * 1024) { return Math.round(bytes / 1024) + " Ko"; }
        return (bytes / (1024 * 1024)).toFixed(1).replace(".", ",") + " Mo";
    }

    function problemWith(file) {
        var dot = file.name.lastIndexOf(".");
        var extension = dot >= 0 ? file.name.substring(dot + 1).toLowerCase() : "";
        if (allowedExtensions.indexOf(extension) < 0) { return "Format non accepté."; }
        if (file.size > maxBytes) { return "Fichier trop volumineux."; }
        if (file.size === 0) { return "Fichier vide."; }
        return "";
    }

    // Recopie le tableau « files » dans le champ <input type="file"> qui sera réellement envoyé.
    function syncInput() {
        var transfer = new DataTransfer();
        files.forEach(function (file) { transfer.items.add(file); });
        input.files = transfer.files;
    }

    function icon(name) {
        var svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
        svg.setAttribute("class", "icon");
        var use = document.createElementNS("http://www.w3.org/2000/svg", "use");
        use.setAttribute("href", "#" + name);
        svg.appendChild(use);
        return svg;
    }

    function renderFiles() {
        list.textContent = "";
        var hasProblem = false;
        files.forEach(function (file, index) {
            var problem = problemWith(file);
            if (problem) { hasProblem = true; }

            var item = document.createElement("li");
            item.className = "file-item" + (problem ? " is-invalid" : "");
            item.appendChild(icon("ic-file"));

            var name = document.createElement("span");
            name.className = "name";
            name.textContent = file.name;                 // textContent : jamais d'HTML injecté
            if (problem) {
                var warning = document.createElement("span");
                warning.className = "problem";
                warning.textContent = problem;
                name.appendChild(warning);
            }
            item.appendChild(name);

            var meta = document.createElement("span");
            meta.className = "meta";
            meta.textContent = formatSize(file.size);
            item.appendChild(meta);

            var remove = document.createElement("button");
            remove.type = "button";
            remove.className = "file-remove";
            remove.setAttribute("aria-label", "Retirer " + file.name);
            remove.textContent = "Retirer";
            remove.addEventListener("click", function () {
                files.splice(index, 1);
                syncInput();
                renderFiles();
            });
            item.appendChild(remove);
            list.appendChild(item);
        });

        if (files.length > maxFiles) {
            var tooMany = document.createElement("li");
            tooMany.className = "file-item is-invalid";
            tooMany.textContent = "Vous pouvez joindre " + maxFiles + " fichiers au maximum.";
            list.appendChild(tooMany);
            hasProblem = true;
        }
        form.dataset.filesProblem = hasProblem ? "1" : "";
        updateRecap();
    }

    function addFiles(newFiles) {
        for (var i = 0; i < newFiles.length; i++) { files.push(newFiles[i]); }
        syncInput();
        renderFiles();
    }

    function updateRecap() {
        var chosen = specialty.options[specialty.selectedIndex];
        recapSpecialty.textContent = specialty.value ? chosen.text : "Non choisie";
        recapReason.textContent = reason.value.trim() ? reason.value.trim() : "Non renseigné";
        recapFiles.textContent = files.length === 0
            ? "Aucun document"
            : files.length + (files.length > 1 ? " documents" : " document");
    }

    function updateCounter() {
        var max = parseInt(counter.dataset.max, 10);
        counter.textContent = reason.value.length + " / " + max;
        counter.classList.toggle("is-over", reason.value.length > max);
    }

    input.addEventListener("change", function () {
        // Le navigateur remplace la sélection à chaque choix : on la ajoute à notre liste.
        var chosen = Array.prototype.slice.call(input.files);
        files = files.concat(chosen);
        syncInput();
        renderFiles();
    });

    ["dragenter", "dragover"].forEach(function (name) {
        dropzone.addEventListener(name, function (event) {
            event.preventDefault();
            dropzone.classList.add("is-over");
        });
    });
    ["dragleave", "drop"].forEach(function (name) {
        dropzone.addEventListener(name, function () { dropzone.classList.remove("is-over"); });
    });
    dropzone.addEventListener("drop", function (event) {
        event.preventDefault();
        addFiles(event.dataTransfer.files);
    });

    specialty.addEventListener("change", updateRecap);
    reason.addEventListener("input", function () { updateCounter(); updateRecap(); });

    // Avant l'envoi : on bloque les erreurs évidentes et le double clic.
    form.addEventListener("submit", function (event) {
        if (!specialty.value || reason.value.trim().length === 0 || form.dataset.filesProblem === "1") {
            event.preventDefault();
            if (!specialty.value) { specialty.focus(); }
            else if (reason.value.trim().length === 0) { reason.focus(); }
            return;
        }
        submitButton.disabled = true;
        submitButton.textContent = "Envoi en cours…";
    });

    updateCounter();
    updateRecap();
})();
