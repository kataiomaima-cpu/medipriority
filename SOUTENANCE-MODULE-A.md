# Préparer la soutenance — Module A (Espace Patient)

> Tous les extraits viennent de **ton** code. Relis chaque classe une fois avant l'oral : elles sont courtes.

## 1. Le schéma à savoir dessiner
```
 Navigateur
    │  1. POST /patient/requests/new (formulaire + fichiers)
    ▼
 PatientAuthFilter ── pas de session ? → redirection /login ; pas patient actif ? → 403
    ▼
 RequestController (Servlet)   lit les paramètres, vérifie le jeton CSRF, lit les fichiers
    ▼
 RequestService (@Stateless)   valide, crée la demande SUBMITTED, appelle DocumentService   ← transaction
    ▼
 RequestDAO / MedicalDocumentDAO   (EntityManager.persist)
    ▼
 JPA / Hibernate  ──►  MySQL            (fichiers : dossier hors WAR)
    ▲
 302 Redirect /patient  (Post/Redirect/Get) → PatientController → dashboard.jsp
```

## 2. Parcours détaillé : « créer une demande de rendez-vous »
1. Le patient ouvre `GET /patient/requests/new`. `PatientAuthFilter` vérifie la session ; `RequestController.doGet` charge les spécialités (`requestService.getSpecialties()` → `SpecialtyDAO` du module C) et affiche `request-form.jsp`.
2. Il remplit le formulaire. `patient.js` aide (compteur, liste des fichiers, récapitulatif) mais **ne décide de rien**.
3. Il clique sur *Envoyer* : `POST` en `multipart/form-data` avec le champ caché `csrf`.
4. `RequestController.doPost` : contrôle du jeton CSRF, lecture des champs `specialtyId`, `reason`, et des `Part` (fichiers) transformés en `UploadedFile`.
5. `requestService.createRequest(userId, specialtyId, reason, files)` :
   - `guard.requirePatient(userId)` → retrouve le `Patient` du `User` connecté (jamais depuis un paramètre du formulaire) ;
   - vérifie spécialité (existe en base), motif (10 à 1000 caractères), fichiers (taille, extension, signature) ; au moindre problème → `ValidationException` (rien n'est écrit) ;
   - crée `AppointmentRequest` : patient, spécialité, motif, `createdAt = maintenant`, statut `SUBMITTED` ;
   - pour chaque fichier : `DocumentService.saveDocument` écrit le fichier (nom UUID) puis enregistre `MedicalDocument`.
6. Si une erreur survient après l'écriture de fichiers, ils sont supprimés (`deleteStoredFiles`) et la transaction est annulée.
7. Succès → message flash en session + `sendRedirect("/patient")` (**PRG**) : un F5 recharge la page de destination, pas le POST.
8. Le **module B** retrouve la demande `SUBMITTED` dans la base commune ; le **module C** la traitera une fois `PRIORITIZED`.

## 3. Notions expliquées simplement
**MVC.** *Modèle* = entités + services + DAO (les données et les règles). *Vue* = JSP (l'affichage). *Contrôleur* = Servlets (reçoivent la requête et choisissent la vue). Chaque couche ne fait que son travail.

**Servlet vs JSP.** Une Servlet est du code Java qui traite une requête HTTP (parfaite pour la logique de contrôle). Une JSP est une page HTML avec des balises dynamiques (JSTL/EL) : parfaite pour l'affichage. Une JSP est d'ailleurs compilée en Servlet par le serveur. Chez nous : Servlet → `forward` → JSP.

**Controller / Service / DAO.** Controller : HTTP (paramètres, redirections). Service : règles métier et sécurité (« ce patient a-t-il le droit ? », « le motif est-il valide ? »). DAO : uniquement la persistance (JPQL). Exemple : `RequestController` ne connaît aucune requête SQL ; `RequestDAO` ne connaît rien du HTTP.

**GET / POST.** GET lit sans rien modifier (afficher une page, filtrer par statut avec `?status=`). POST modifie (inscription, demande, profil, déconnexion) et porte un jeton CSRF.

**HttpSession.** Mémoire côté serveur propre à un navigateur (identifiée par un cookie). On y stocke `User.id` après la connexion : `session.setAttribute(SessionKeys.USER_ID, user.getId())`. Au login, `request.changeSessionId()` donne un nouvel identifiant (contre la fixation de session). `session.invalidate()` à la déconnexion.

**@WebServlet.** Associe une URL à une classe : `@WebServlet("/patient/requests/*")`. Sans web.xml.

**@Stateless.** Composant EJB sans état conservé entre deux appels ; le conteneur le gère, ouvre la **transaction** automatiquement à chaque méthode publique et le met dans un pool.

**@EJB.** Demande au conteneur d'injecter le composant (`@EJB private RequestService requestService;`) : on n'écrit jamais `new RequestService()`.

**@PersistenceContext.** Injecte l'`EntityManager` de l'unité `medipriorityPU` (`@PersistenceContext(unitName = "medipriorityPU")`).

**EntityManager.** L'objet qui parle à la base : `persist` (insérer), `find` (lire par id), `merge` (mettre à jour), `createQuery` (JPQL). Les entités modifiées dans une transaction sont enregistrées au commit.

**JPA vs Hibernate.** JPA est la **norme** (annotations `@Entity`, `EntityManager`, JPQL). Hibernate est l'**implémentation** utilisée par WildFly. Nous n'écrivons que du JPA ; Hibernate fait le SQL.

**Relations.** `User` 1-1 `Patient` (clé `user_id`) ; `Patient` 1-N `AppointmentRequest` (`patient_id`) ; `AppointmentRequest` N-1 `Specialty` (`specialty_id`) ; `AppointmentRequest` 1-N `MedicalDocument` (`request_id`) ; `AppointmentRequest` 1-0..1 `Appointment`.

**Téléversement.** `@MultipartConfig` active `request.getParts()`. Pour chaque fichier on lit les octets, puis `DocumentService` vérifie : taille ≤ 5 Mo, extension (pdf/jpg/jpeg/png), **signature réelle** (`%PDF`, `FF D8 FF`, `89 50 4E 47`), nom propre. Il est stocké sous un **UUID** dans un dossier hors du WAR ; la base garde le nom d'origine, le type, la taille et le chemin (jamais montré au navigateur).

**Hachage.** `PasswordHasher` : PBKDF2-HMAC-SHA256, 600 000 itérations, sel aléatoire de 16 octets. On stocke `pbkdf2_sha256$600000$sel$hash`. Le hachage est à sens unique ; pour vérifier, on recalcule avec le même sel et on compare en temps constant.

**Transactions.** Une méthode de service `@Stateless` = une transaction. Inscription : `User` + `Patient` ensemble ou rien. Demande : demande + documents ensemble ou rien (et les fichiers disque sont nettoyés par code).

**Permissions.** Trois niveaux : (1) `PatientAuthFilter` sur `/patient/*` ; (2) `PatientGuard` dans les services (rôle PATIENT et compte actif) ; (3) requêtes JPQL limitées au patient :
```java
"SELECT r FROM AppointmentRequest r WHERE r.id = :id AND r.patient.id = :patientId"
```
Si la demande n'est pas à lui → résultat vide → « Demande introuvable » (même message qu'un id inexistant).

**Communication entre modules.** Par la **base commune** et les entités partagées, pas par appels directs. A écrit `SUBMITTED` ; B change vers `UNDER_REVIEW` puis `PRIORITIZED` ; C crée l'`Appointment` et passe à `SCHEDULED` ; A relit et affiche.

## 4. Questions possibles du professeur (avec réponses)
1. **Pourquoi une Servlet et pas tout dans la JSP ?** Pour séparer traitement et affichage : la JSP ne contient aucune logique métier ni accès à la base.
2. **Pourquoi un Service entre Servlet et DAO ?** Le service contient les règles (validation, droits, transaction). Ainsi la même règle est testable sans HTTP et réutilisable.
3. **Pourquoi des DAO ?** Isoler les requêtes JPQL ; si le stockage change, seuls les DAO changent.
4. **Pourquoi `@Stateless` et pas une classe normale ?** Pour que le conteneur gère transaction, injection et pool.
5. **Où commence et finit la transaction d'inscription ?** À l'entrée et à la sortie de `PatientService.register` : `User` et `Patient` sont enregistrés ensemble.
6. **Que se passe-t-il si l'enregistrement d'un document échoue ?** Exception → transaction annulée (plus de demande) et suppression des fichiers déjà écrits.
7. **Pourquoi hacher et pas chiffrer le mot de passe ?** Le hachage est irréversible ; personne, même l'administrateur, ne peut retrouver le mot de passe.
8. **Pourquoi un sel ?** Deux mots de passe identiques donnent des hachages différents et les tables précalculées deviennent inutiles.
9. **Pourquoi 600 000 itérations ?** Pour ralentir volontairement un attaquant qui testerait des millions de mots de passe (recommandation OWASP pour PBKDF2-SHA256).
10. **Pourquoi le même message d'erreur si l'e-mail ou le mot de passe est faux ?** Pour ne pas révéler quelles adresses sont inscrites.
11. **C'est quoi `changeSessionId()` ?** Il change l'identifiant de session après connexion pour empêcher la fixation de session.
12. **Différence `User.id` / `Patient.id` ?** Le premier identifie le compte (session), le second la fiche médicale. Le service convertit via `PatientDAO.findByUserId`.
13. **Comment empêches-tu de voir la demande d'un autre patient ?** La requête filtre sur `r.patient.id = :patientId` ; l'id du patient vient de la session, jamais de l'URL.
14. **Pourquoi renvoyer 404 et non 403 ?** On ne révèle pas qu'une demande existe chez quelqu'un d'autre.
15. **Pourquoi un jeton CSRF ?** Un site malveillant pourrait faire envoyer un POST au navigateur connecté. Le formulaire contient un jeton aléatoire stocké en session, vérifié côté serveur.
16. **Qu'est-ce que le PRG ?** Après un POST réussi on répond par une redirection (302) vers un GET : un rafraîchissement ne renvoie pas le formulaire (pas de doublon).
17. **Comment vérifies-tu qu'un fichier est un vrai PDF ?** J'extrais l'extension, puis je lis les premiers octets (signature) et je compare au type annoncé ; le type MIME du navigateur n'est jamais cru.
18. **Pourquoi renommer les fichiers avec un UUID ?** Éviter les collisions, les noms dangereux (`../`) et ne pas exposer le nom d'origine sur le disque.
19. **Comment évites-tu le *path traversal* ?** Le chemin est reconstruit à partir du dossier configuré et du nom UUID, puis `normalize()` et un test `startsWith(dossier)`.
20. **Pourquoi stocker les fichiers hors du WAR ?** Un fichier dans le WAR serait servi publiquement et perdu au redéploiement.
21. **Comment un patient télécharge-t-il son document ?** `DocumentController` charge le document via `findByIdAndPatient`, puis envoie les octets avec `Content-Disposition` et `X-Content-Type-Options: nosniff`.
22. **Pourquoi `<c:out>` partout ?** Il échappe le HTML (`<`, `>`, `"`), ce qui bloque les attaques XSS.
23. **Pourquoi pas de scriptlets ?** Mélanger Java et HTML est illisible et difficile à tester ; EL/JSTL suffisent.
24. **Comment la timeline est-elle calculée ?** `RequestRow` parcourt les 4 statuts dans l'ordre : ceux avant le statut réel sont « done », le statut réel est « current », les autres « todo ». Rien n'est inventé.
25. **Pourquoi un DTO `RequestRow` ?** Il prépare les libellés et évite de charger des collections JPA dans la JSP (pas de `LazyInitializationException`) ; la JSP n'a plus qu'à afficher.
26. **Pourquoi un `Filter` ?** Il protège d'un coup toutes les pages `/patient/*` sans répéter la vérification dans chaque servlet.
27. **Pourquoi le patient ne choisit-il pas sa priorité ?** C'est une décision médicale du module B (validation humaine) ; le formulaire n'a même pas ce champ.
28. **Comment t'assures-tu que le rôle ne peut pas être choisi à l'inscription ?** Aucun paramètre « role » n'est lu : `PatientService.register` fixe `Role.PATIENT`.
29. **Que fait `@MultipartConfig` ?** Autorise la lecture des formulaires `multipart/form-data` via `getParts()` et fixe les limites de taille.
30. **Comment testes-tu sans base de données ?** JUnit 5 + Mockito : les DAO sont simulés (`@Mock`), on teste les règles du service seules. Les tests d'intégration restent manuels.
31. **Qu'as-tu réutilisé du travail de tes collègues ?** Les entités, `SpecialtyDAO`, `AppointmentDAO`, `ProfessionalGuard`, `Labels`, `BusinessRuleException`, la convention `*Row`.
32. **Qu'est-ce qui manque pour une mise en production ?** Limitation des tentatives de connexion, HTTPS + cookie `Secure`, chiffrement des documents, sauvegardes, journalisation d'audit.
33. **Comment le module B récupère-t-il un document ?** Via `DocumentService.getDocumentForProfessional` (contrôle du rôle) et `getFilePath` ; point d'intégration documenté, rien n'est simulé.
34. **Pourquoi `hbm2ddl.auto=update` pose-t-il un problème ?** Pratique en développement, mais déconseillé en production (migrations contrôlées).

## 5. Démonstration conseillée (5 minutes)
Inscription → connexion → tableau de bord vide → nouvelle demande avec un PDF → redirection et message → détails (timeline *Demande envoyée*) → changer l'id dans l'URL (404) → profil → déconnexion. Prépare aussi un `.exe` renommé en `.pdf` (refusé) pour montrer la vérification de signature.

## 6. Honnêteté sur ce qui a été vérifié
`mvn test`/`mvn package` n'ont pas pu être lancés dans l'environnement de développement (pas d'accès à Maven Central). Lance-les toi-même avant la soutenance et corrige d'éventuelles différences ; connais les limites listées dans `README-MODULE-A.md` (section 12).
