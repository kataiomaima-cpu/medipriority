# Module C — Administration, créneaux, file d'attente, rendez-vous

## Ce que contient ce module (fichiers AJOUTÉS, aucune entité commune modifiée)
| Dossier | Fichiers |
|---|---|
| `controller/` | `AdminController` (pages admin + API JSON + export CSV), `AuthFilter` (protège /admin/*), `DevSetupServlet` (outil de test, à supprimer) |
| `service/` | `AdminGuard`, `SpecialtyService`, `AdminService`, `QueueService`, `AppointmentService`, `DashboardService` (données du tableau de bord), `DemoDataService` (test, à supprimer) |
| `dao/` | `SpecialtyDAO`, `SlotDAO`, `QueueDAO`, `AppointmentDAO` |
| `entity/` | `Slot` (nouvelle table `slots` : créneaux, propre au Module C) |
| `dto/` | `DashboardStats`, `QueueRow`, `AppointmentRow` |
| `util/` | `Labels`, `SessionKeys`, `Json` |
| `webapp/` | `css/admin.css`, `css/dashboard.css`, `js/dashboard.js`, `WEB-INF/views/admin/*.jsp` |
| `test/` | 7 classes de tests (Mockito, comme le Module B) |

## Logique
Navigateur -> `AdminController` -> Service (@Stateless, règles + transaction) -> DAO (JPA) -> MySQL, puis JSP.

## Contrat respecté
- C lit les demandes `PRIORITIZED` + leur `PriorityAssessment` **actif** (jamais `AIAnalysis`).
- Tri : `PriorityLevel` URGENT > HIGH > MEDIUM > LOW, puis `createdAt` croissant (`QueueService.sort`).
- Attribution : crée/met à jour l'`Appointment` (slotStart/slotEnd), demande -> `SCHEDULED`, créneau pris.
- Annulation : `Appointment` -> `CANCELLED`, créneau libéré, demande -> `PRIORITIZED` (retour dans la file).
- Chaque opération importante écrit dans `AuditLog` (comme B).
- Relation 1-1 demande/rendez-vous : après annulation, le même `Appointment` est réutilisé.

## Points à valider avec les 2 autres membres
1. **Session** : la connexion (module A / socle) doit stocker l'id de l'utilisateur sous `session.setAttribute("userId", user.getId())` (type `Long`). Voir `SessionKeys`.
2. **Page de connexion** : `AuthFilter` redirige vers `/login` si personne n'est connecté.
3. **Nouvelle table `slots`** (entité `Slot`) : ajoutée par C, détectée automatiquement par `persistence.xml` (pas de `<class>` à lister).
4. Pas de CSS/JSP en conflit : tout est sous `css/admin.css` et `WEB-INF/views/admin/`.

## Tester le Module C seul
1. Datasource WildFly créée (voir README principal), WAR déployé.
2. Ouvrir `http://localhost:8080/medipriority/dev/module-c` : crée les données fictives (si la base est vide) et ouvre l'espace admin.
3. `mvn test` pour les tests.

## À l'intégration
Supprimer `DevSetupServlet` et `DemoDataService`.
