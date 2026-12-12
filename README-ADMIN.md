# MediPriority — Module C (Administrateur) seul

Ce dossier contient **uniquement** la partie admin, plus le minimum partagé pour la faire tourner :
`pom.xml`, `persistence.xml` et les entités (`entity/`), identiques au dépôt commun.

## Comprendre le code (de la page vers la base)

1. `AdminController` reçoit les URLs `/admin/*`, appelle un Service, puis affiche une JSP.
2. `AuthFilter` + `AdminGuard` : il faut être connecté avec le rôle ADMIN (clé de session `userId`).
3. Les Services (`service/`) appliquent les règles et gèrent les transactions.
4. Les DAO (`dao/`) lisent / écrivent la base avec JPA (JPQL).
5. Les JSP (`WEB-INF/views/admin/`) affichent ; `admin.css` / `dashboard.css` donnent le style.

Règle de la file : on lit les demandes `PRIORITIZED` avec une priorité validée (jamais le résultat brut de l'IA),
tri URGENT > HIGH > MEDIUM > LOW, puis la demande la plus ancienne.

## Lancer seule (sans le module A)

1. WildFly avec la datasource `java:jboss/datasources/MediPriorityDS` (MySQL, base `medipriority`), sous Java 25.
2. Dans le dossier qui contient `pom.xml` : `mvn clean package -DskipTests`
3. Copier `target/medipriority.war` dans `standalone/deployments`.
4. Se connecter via la page `/login` du module A avec un compte de rôle ADMIN, puis ouvrir `/admin`
   (le compte admin et les données de test se créent dans MySQL, ou avec le module A).

## Au moment de fusionner avec A et B

- Le module A fournit `/login` et enregistre `userId` en session : l'admin y est redirigé vers `/admin`.
- Copier uniquement les fichiers listés dans `FICHIERS_MODULE_C.txt`.
