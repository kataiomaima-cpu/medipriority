# Module A — Espace Patient de MediPriority

## 1. Objectif
Permettre à un patient du CHU Ibn Rochd de **créer un compte, se connecter, envoyer une demande de rendez-vous
(avec documents médicaux) et suivre son avancement**. Le module A **ne calcule jamais de priorité** et ne décide
d'aucun statut : il crée la demande (`SUBMITTED`) puis **affiche** ce que les modules B et C font ensuite.

## 2. Fonctionnalités réalisées
| Fonctionnalité | URL | Remarques |
|---|---|---|
| Inscription | `/register` | `User` (rôle PATIENT imposé par le serveur) + `Patient` dans une seule transaction, mot de passe haché |
| Connexion / déconnexion | `/login`, `/logout` (POST) | Session `HttpSession` (`User.id`), identifiant de session renouvelé, message d'erreur générique |
| Tableau de bord | `/patient` | Bienvenue, 5 demandes récentes, suivi d'une demande (timeline), prochain rendez-vous, état vide |
| Nouvelle demande | `/patient/requests/new` | Spécialité (base), motif ≤ 1000 caractères, 0 à 5 documents, récapitulatif, avertissement urgences, PRG |
| Mes demandes | `/patient/requests/` | Plus récentes d'abord, filtre par statut (`?status=`) |
| Détails d'une demande | `/patient/requests/details?id=` | Référence, date, spécialité, motif, documents, statut, timeline, rendez-vous |
| Documents | `/patient/documents/view?id=` (`&download=1`) | Servlet protégée, uniquement les documents du patient connecté |
| Mon profil | `/patient/profile` | Nom, e-mail, téléphone, date de naissance (jamais rôle, id, actif) |

## 3. Architecture
```
Navigateur ──► JSP (affichage) ◄── Servlet (controller) ──► Service (règles métier) ──► DAO (JPQL) ──► JPA/Hibernate ──► MySQL
                                        ▲
                         PatientAuthFilter protège /patient/*
```
Règles respectées : aucun SQL/JPQL dans les Servlets ni dans les JSP, aucun scriptlet (JSTL + EL uniquement), toutes les
valeurs affichées passent par `<c:out>`.

## 4. Rôle de chaque classe (tout est dans `com.medipriority`)
**controller/**
- `AuthController` : `/login`, `/register`, `/logout`. Crée la session, renouvelle son identifiant, redirige selon le rôle.
- `PatientBaseController` : classe parente (pas d'URL) avec les petites méthodes communes (id connecté, messages flash, affichage d'une JSP).
- `PatientController` : tableau de bord et profil.
- `RequestController` : liste, formulaire (`@MultipartConfig`), détails.
- `DocumentController` : consultation/téléchargement protégé d'un document.

**service/** (`@Stateless`, règles métier et vérifications de propriété)
- `AuthService` : vérifie e-mail, mot de passe, compte actif.
- `PatientService` : inscription, lecture et mise à jour du profil, validations champ par champ.
- `RequestService` : création de la demande, consultation limitée au patient, lecture des spécialités et rendez-vous.
- `DocumentService` : constantes de limites, contrôle des fichiers (taille, extension, signature réelle), stockage disque, accès protégé.
- `PatientGuard` : « cet utilisateur est-il un patient actif ? ».

**dao/** (nouveaux) : `UserDAO`, `PatientDAO`, `RequestDAO`, `MedicalDocumentDAO`. Réutilisés tels quels (module C) : `SpecialtyDAO`, `AppointmentDAO`.

**filter/** `PatientAuthFilter` : redirige vers `/login` sans session, 403 si l'utilisateur n'est pas un patient actif, interdit la mise en cache.

**dto/** : `RequestRow` (une demande prête à afficher : référence, libellés, timeline, rendez-vous), `TimelineStep`, `DocumentRow` (sans chemin physique), `UploadedFile` (nom + octets lus depuis la requête).

**util/** : `PasswordHasher` (PBKDF2), `CsrfToken`, `ValidationException` (erreurs par champ).

**webapp/** : `WEB-INF/views/auth/*` (connexion, inscription), `WEB-INF/views/patient/*` (+ `includes/header|sidebar|footer.jsp`), `WEB-INF/views/includes/icons.jsp` (sprite d'icônes), `error.jsp`, `css/theme.css|patient.css|auth.css`, `js/patient.js`, `images/*.svg`, `fonts/` (polices locales sous licence OFL).

## 5. Relations entre les entités (existantes, non modifiées)
```
User 1 ── 1 Patient 1 ── N AppointmentRequest N ── 1 Specialty
                              │ 1 ── N MedicalDocument
                              └ 1 ── 0..1 Appointment (créé par le module C)
```
Attention : `User.id` ≠ `Patient.id`. La session contient `User.id` ; le service retrouve le `Patient` correspondant.

## 6. Configuration
- Java 25 (JDK 21 utilisé localement pour la vérification), WildFly 41, MySQL, datasource `java:jboss/datasources/MediPriorityDS`, unité `medipriorityPU` : inchangés.
- **Dossier des documents** (hors du WAR), par ordre de priorité :
  1. propriété JVM `-Dmedipriority.documents.dir=/chemin/vers/dossier` ;
  2. variable d'environnement `MEDIPRIORITY_DOCUMENTS_DIR` ;
  3. défaut : `~/medipriority-documents` de l'utilisateur qui lance WildFly.
  Exemple : `./standalone.sh -Dmedipriority.documents.dir=/var/medipriority/documents`.
- **Limites** (constantes dans `DocumentService` : `MAX_FILE_SIZE_BYTES` = 5 Mo, `MAX_FILES_PER_REQUEST` = 5, `MIN_FILES_PER_REQUEST` = 0 ; motif : `RequestService.MAX_REASON_LENGTH` = 1000).
- Ne jamais mettre de mot de passe MySQL ni de vrai document dans Git (le dossier `medipriority-documents/` est ignoré).

## 7. Commandes Maven
```bash
mvn clean test       # tests JUnit 5 + Mockito
mvn clean package    # produit target/medipriority.war (nom exact : voir pom.xml)
```
Déploiement WildFly : démarrer WildFly, vérifier la datasource `MediPriorityDS`, copier le WAR dans `standalone/deployments/` (ou `jboss-cli : deploy`), ouvrir `http://localhost:8080/<contexte>/`.

## 8. Données de démonstration (facultatif)
`src/main/resources/demo/specialites-chu-ibn-rochd.sql` (spécialités seules, à lancer en premier si besoin) et `demo-data-module-a.sql` : 19 spécialités du CHU, un patient fictif et 3 demandes (dont un rendez-vous).
À exécuter **à la main**, une seule fois, après le premier démarrage (tables créées par Hibernate) :
```bash
mysql -u <utilisateur> -p <base> < src/main/resources/demo/demo-data-module-a.sql
```
Compte : `lina.demo@medipriority.ma` / `Demo2026pass`. Le script est idempotent et ne touche pas aux données des collègues.
Il ne tourne jamais automatiquement. (Vérifier les noms de colonnes avec vos tables si le nommage Hibernate a été changé : le script suppose les noms de champs Java, p. ex. `passwordHash`, `createdAt`.)

## 9. Parcours de test manuel
1. Lancer le script de démo (ou s'inscrire sur `/register`). 2. Se connecter. 3. Vérifier le tableau de bord (3 demandes, timeline, prochain rendez-vous).
4. Créer une demande avec un PDF/PNG : redirection vers le tableau de bord + message de confirmation ; F5 ne renvoie rien (PRG).
5. Essayer un `.exe` renommé en `.pdf`, un fichier > 5 Mo, 6 fichiers : refus avec message. 6. Ouvrir/télécharger un document.
7. Changer `?id=` dans l'URL pour une demande d'un autre patient : « Demande introuvable » (404). 8. Modifier le profil. 9. Se déconnecter puis retaper `/patient` : retour à `/login`.
10. Côté base : la nouvelle ligne `appointment_requests` a le statut `SUBMITTED` (visible ensuite par les modules B et C).

**Tests automatisés** (`src/test/java`) : `PasswordHasherTest`, `CsrfTokenTest`, `AuthServiceTest`, `PatientServiceTest`, `RequestServiceTest`, `DocumentServiceTest`, `RequestRowTest` — ils couvrent les 13 scénarios demandés (inscription, e-mail déjà pris, connexion valide/invalide, demande valide/incomplète/spécialité inconnue, statut SUBMITTED, document accepté/refusé, accès à la demande d'autrui, consultation de ses demandes, statuts et rendez-vous). Ce sont des **tests unitaires** (Mockito, sans base). Les **tests d'intégration** (JPQL réel, MySQL, upload via le navigateur, pages JSP) restent des **vérifications manuelles** (section 9).

## 10. Points d'intégration avec les modules B et C
- **Module B** lit les `AppointmentRequest` (statut `SUBMITTED`), le `Patient`, la `Specialty` et les `MedicalDocument`. Pour servir un document à un professionnel autorisé : `DocumentService.getDocumentForProfessional(userId, documentId)` (vérifie `ProfessionalGuard`) puis `DocumentService.getFilePath(document)`. Aucune servlet professionnelle n'a été inventée.
- **Module C** lit les demandes `PRIORITIZED` et crée l'`Appointment` (statut demande → `SCHEDULED`). Le module A affiche ces changements, sans rien écrire.
- **Connexion commune** : `AuthController` redirige déjà par rôle ; pour l'instant seul le patient a un espace (`PROFESSIONAL_SPACE_AVAILABLE = false`). Quand B sera prêt, mettre ce drapeau à `true` et renseigner la route dans `homePathFor`.
- Les mots de passe sont au format `pbkdf2_sha256$itérations$sel$hash` ; un compte au hachage inconnu (p. ex. `DEMO-PAS-DE-CONNEXION` du module C) est simplement refusé.

## 11. Fichiers du socle commun modifiés
- `.gitignore` : ajout de `medipriority-documents/` (éviter de versionner des documents).
- `src/main/webapp/WEB-INF/web.xml` : ajout (session 30 min, cookie HttpOnly, page d'erreur générique, page d'accueil `index.jsp`).
- `src/main/webapp/index.jsp` : ajout (redirige vers `/login`).
Aucune entité, aucun DAO/service/test des collègues n'est modifié. (`SpecialtyDAO`/`AppointmentDAO` sont seulement appelés.)

## 12. Limites connues
- Pas de limitation des tentatives de connexion (brute force) ; pas de réinitialisation de mot de passe ; pas de vérification d'e-mail.
- Cookie de session non marqué `Secure` (à activer derrière HTTPS en production).
- Les documents ne sont pas chiffrés sur le disque ; pas d'antivirus.
- Le patient ne peut pas annuler ou modifier une demande envoyée.
- **Vérification limitée dans l'environnement de développement** de cet assistant : Maven Central était inaccessible, donc `mvn clean test` et `mvn clean package` n'ont **pas** été exécutés ici ; le code a été compilé avec des stubs des API Jakarta (`javac`), la logique pure (hachage, validations, lignes d'affichage) testée par un petit programme, et les pages JSP simulées avec un moteur de rendu maison + Chromium. Les requêtes JPQL, la base MySQL, le déploiement WildFly et la compilation réelle des JSP **n'ont pas été vérifiés** : à faire de votre côté.
