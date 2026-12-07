package com.medipriority.dto;

/**
 * Un fichier reçu depuis le formulaire : son nom d'origine et son contenu.
 * Le contrôleur lit la "Part" de la Servlet et crée cet objet : le service ne dépend donc pas de l'API Servlet
 * (ce qui le rend facile à tester).
 */
public record UploadedFile(String originalName, byte[] content) {

    public long size() {
        return content == null ? 0 : content.length;
    }
}
