# Contrats entre les modules

## Module A (Patient) fournit
- Une `AppointmentRequest` avec `status = SUBMITTED`, son `Patient`, sa `Specialty`.
- Un ou plusieurs `MedicalDocument` liés à la demande (`fileName`, `contentType`, `storedPath`, `sizeBytes`).
- A ne touche jamais `AIAnalysis` ni `PriorityAssessment`.

## Module B (Professionnel) fournit
- `ReviewService` : liste des demandes à examiner, documents, lancement de l'analyse, correction / acceptation / refus des informations extraites.
- `PriorityAssessmentService.validatePriority(professionalUserId, requestId, level, justification)` :
  - réservé au rôle `PROFESSIONAL`, justification obligatoire, décision tracée (auteur + date) ;
  - crée un `PriorityAssessment` actif, désactive l'ancien (historique conservé) ;
  - passe la demande à `PRIORITIZED`.
- Une analyse échouée ou incertaine n'attribue JAMAIS de priorité : elle déclenche une vérification manuelle.

## Module C (Admin) consomme
- Les demandes `status = PRIORITIZED` et leur `PriorityAssessment` **actif** (`PriorityAssessmentService.getActiveAssessment(requestId)` ou `PriorityAssessmentDAO.findActiveByRequest`).
- **Jamais** une donnée de `AIAnalysis` pour trier la file.
- Tri proposé : `PriorityLevel` décroissant (URGENT > HIGH > MEDIUM > LOW), puis `createdAt` croissant. (C peut le préciser.)
- C passe la demande à `SCHEDULED` quand il crée l'`Appointment`.

## Authentification (socle commun)
- L'identifiant de l'utilisateur connecté (`User.id`) est stocké en session ; les services reçoivent cet id.
- Les contrôleurs vérifient le rôle ; les services de B le revérifient (`ProfessionalGuard`).
