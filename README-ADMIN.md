# Partie administrateur MediPriority

Ce dossier contient le module C, ses données de démonstration et les entités partagées dont il dépend.

## Comprendre le code

1. `AdminController` reçoit les URLs `/admin/*` et prépare les pages.
2. `AuthFilter` vérifie la session et le rôle ADMIN.
3. Les Services appliquent les règles métier.
4. Les DAO accèdent à la base avec JPA.
5. Les JSP affichent les pages ; `admin.css` et `dashboard.css` reprennent les couleurs et polices de « Mon profil ».

La file ne prend en compte que les priorités actives validées par un professionnel. Elle trie URGENT, HIGH, MEDIUM, LOW, puis la demande la plus ancienne.

## Démonstration locale

Après déploiement sur WildFly avec la datasource `java:jboss/datasources/MediPriorityDS`, ouvre `/dev/module-c`. Le servlet de démonstration crée les données fictives si nécessaire, connecte l'administrateur de démo et ouvre `/admin`. Cette route est prévue pour le développement local.

Le reste du module conserve les fonctionnalités d'origine : gestion des spécialités et créneaux, file, attribution et suivi des rendez-vous, statistiques, export et historique.
