# Modèle de données commun

Définies **une seule fois** dans `com.medipriority.entity`. Toute modification = accord des 3 membres.

## Énumérations
| Enum | Valeurs |
|---|---|
| `Role` | PATIENT, PROFESSIONAL, ADMIN |
| `RequestStatus` | SUBMITTED → UNDER_REVIEW → PRIORITIZED → SCHEDULED |
| `PriorityLevel` | LOW, MEDIUM, HIGH, URGENT |
| `AnalysisStatus` | COMPLETED, FAILED |
| `ReviewState` | PENDING, ACCEPTED, REJECTED |
| `AppointmentStatus` | PLANNED, DONE, CANCELLED |

## Entités (table)
| Entité | Champs principaux | Relations |
|---|---|---|
| `User` (users) | email (unique), passwordHash, fullName, role, active | |
| `Patient` (patients) | phone, birthDate | 1-1 `User` |
| `Professional` (professionals) | | 1-1 `User`, N-1 `Specialty` |
| `Specialty` (specialties) | name (unique), description | |
| `AppointmentRequest` (appointment_requests) | reason, status, createdAt | N-1 `Patient`, N-1 `Specialty`, 1-N `MedicalDocument` |
| `MedicalDocument` (medical_documents) | fileName, contentType, storedPath, sizeBytes, uploadedAt | N-1 `AppointmentRequest` |
| `AIAnalysis` (ai_analyses) | documentType, documentDate, mentionedSpecialty, writtenRecommendation, uncertainInfo, status, reviewState, correctedByProfessional, createdAt | N-1 `MedicalDocument` |
| `PriorityAssessment` (priority_assessments) | level, justification, assessedAt, **active** | N-1 `AppointmentRequest`, N-1 `User` (le professionnel) |
| `Appointment` (appointments) | slotStart, slotEnd, status | 1-1 `AppointmentRequest` |
| `AuditLog` (audit_logs) | action, entityType, entityId, details, createdAt | N-1 `User` (acteur) |

## Règles importantes
- `AIAnalysis` = ce que le système a extrait. `PriorityAssessment` = ce que le professionnel a décidé. **Jamais confondus.**
- Une demande peut avoir plusieurs `PriorityAssessment` (historique) mais **un seul `active = true`**.
- Les mots de passe sont stockés hachés (`passwordHash`), jamais en clair.
