# Module B : espace professionnel (Omaima)

Un professionnel de santé se connecte (page de connexion commune), puis :
1. voit la liste des demandes à examiner (`/professional`) ;
2. ouvre une demande (`/professional/review?id=…`) : récapitulatif, documents joints (bouton « Consulter ») ;
3. lance l'analyse des documents (lecture réelle des PDF et images) : elle extrait type, date, spécialité, recommandation, et signale ce qui est incertain ;
4. corrige les informations extraites si besoin ;
5. valide une priorité (Faible / Moyenne / Élevée / Urgente) **avec une justification obligatoire** ;
6. voit l'historique des décisions (une réévaluation ne supprime rien : l'ancienne décision reste, marquée « non en vigueur »).

## Règles métier (dans les services, pas dans les pages)
- Seul un utilisateur de rôle PROFESSIONAL peut valider une priorité (`PriorityAssessmentService`).
- Justification obligatoire ; la décision enregistre l'auteur et la date.
- L'analyse extrait seulement : elle ne décide **jamais** de la priorité. Analyse échouée ou incertaine = « vérification manuelle requise ».
- Une demande qui a déjà un rendez-vous (SCHEDULED) ne peut plus changer de priorité.

## Fichiers
| Fichier | Rôle |
|---|---|
| `filter/ProfessionalAuthFilter` | gardien de `/professional/*` : connecté ? professionnel ? prépare le jeton CSRF |
| `controller/ProfessionalController` | reçoit les requêtes (GET pages, POST actions), appelle les services, affiche la JSP |
| `service/ReviewService` | liste/détail des demandes, analyse des documents (lecture réelle), corrections |
| `util/DocumentReader`, `util/Ocr`, `util/DocumentParser` | fichier -> texte (PDFBox / Tesseract), puis texte -> informations |
| `service/PriorityAssessmentService` | validation de la priorité + historique (utilisé aussi par le module C) |
| `dto/ReviewRow` | une ligne du tableau de bord (demande + patient + priorité) |
| `views/professional/*.jsp` | `dashboard.jsp`, `review.jsp`, `includes/` (en-tête, menu, pied) |
| `css/professional.css` | seulement les badges de priorité et les cartes d'analyse (le reste vient de `theme.css`/`patient.css`) |

## Compte de démonstration
Exécuter `src/main/resources/demo/demo-data-module-b.sql` (après celui du module A) :
`dr.alaoui@medipriority.ma` / `Demo2026pass`.

## Lecture réelle des documents (PDFBox + OCR)
L'analyse **lit vraiment le fichier**, en deux étapes :
1. **Fichier -> texte** (`util/DocumentReader`, `util/Ocr`)
   - PDF qui contient du texte : **PDFBox** lit le texte directement ;
   - PDF scanné ou image JPG/PNG : l'image est lue par **Tesseract (OCR)**, un programme gratuit lancé comme une commande
     (`tesseract image stdout -l fra+eng`). Pour un PDF scanné, PDFBox dessine d'abord chaque page (3 pages maximum) en image.
2. **Texte -> informations** (`util/DocumentParser`) : règles simples à mots-clés, sans accent ni majuscule :
   type (ordonnance, compte rendu, certificat…), date (12/11/2026, 2026-11-12, « 12 novembre 2026 »),
   spécialité (comparée à la table des spécialités), recommandation (ligne « Recommandation : … », « Conclusion : … »).
   Ce qui n'est pas trouvé est signalé comme incertain ; texte vide, fichier introuvable ou OCR impossible = analyse échouée.
   Dans tous les cas : **vérification manuelle**, et l'analyse ne décide jamais de la priorité.

### Installer Tesseract (une seule fois, sur le PC qui lance WildFly)
1. Télécharger l'installeur Windows « tesseract-ocr-w64-setup » (UB Mannheim, page « tesseract » sur github.com/UB-Mannheim/tesseract/wiki).
2. Pendant l'installation, **cocher « French » dans « Additional language data »** (sinon l'anglais seul est utilisé).
3. Dossier par défaut : `C:\Program Files\Tesseract-OCR` : le programme le trouve tout seul. Sinon, définir la variable
   d'environnement `MEDIPRIORITY_TESSERACT` = chemin complet de `tesseract.exe`, puis **relancer WildFly depuis un nouveau terminal**.
4. Vérifier : `"C:\Program Files\Tesseract-OCR\tesseract.exe" --list-langs` doit afficher `fra` et `eng`.
Sans Tesseract, les PDF **avec texte** fonctionnent quand même ; les scans et images donnent « lecture impossible : vérification manuelle ».

### Documents d'exemple pour tester (dossier `exemples-documents/`)
| Fichier | Ce qui doit se passer |
|---|---|
| `ordonnance-cardiologie.pdf` | PDF avec texte : Ordonnance, 12/11/2026, Cardiologie, recommandation trouvée |
| `scan-gastro.pdf` | PDF scanné (image) : lu par OCR, Compte rendu, 05/11/2026, Gastro-entérologie |
| `compte-rendu-gastro.png` | image : lue par OCR |
| `illisible.png` | page blanche : analyse échouée, vérification manuelle |

## Changement dans un fichier d'un autre module
`AuthController.PROFESSIONAL_SPACE_AVAILABLE` : `false` → `true` (sinon les professionnels ne peuvent pas se connecter).
