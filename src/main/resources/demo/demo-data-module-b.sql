-- Module B : données FICTIVES pour tester l'espace professionnel.
-- À exécuter APRÈS demo-data-module-a.sql (qui crée les spécialités, la patiente Lina et ses 3 demandes).
-- Idempotent : on peut le relancer sans créer de doublons.
-- Compte professionnel : dr.alaoui@medipriority.ma / Demo2026pass  (même mot de passe que le compte patient de démo)
USE medipriority;

-- 1. Le professionnel (utilisateur de rôle PROFESSIONAL, puis sa fiche professionnelle)
INSERT INTO users (email, passwordHash, fullName, role, active)
SELECT 'dr.alaoui@medipriority.ma', 'pbkdf2_sha256$600000$AAECAwQFBgcICQoLDA0ODw==$H9ulRqkUCZ+5rqVBdH6MWKrCmG2VdUWeD++j3t1IYZ4=', 'Dr. Karim Alaoui', 'PROFESSIONAL', 1
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'dr.alaoui@medipriority.ma');

INSERT INTO professionals (user_id, specialty_id)
SELECT u.id, s.id FROM users u JOIN specialties s ON s.name = 'Cardiologie'
WHERE u.email = 'dr.alaoui@medipriority.ma'
  AND NOT EXISTS (SELECT 1 FROM professionals p WHERE p.user_id = u.id);

-- 2. Des documents fictifs sur les demandes de Lina.
--    ATTENTION : ces lignes n'ont PAS de vrai fichier sur le disque. L'analyse les déclare donc « échouées »
--    (fichier introuvable -> vérification manuelle requise) : pratique pour montrer ce cas dans la démonstration.
--    Pour tester la VRAIE lecture, envoie un vrai document depuis l'espace patient (voir exemples-documents/).
INSERT INTO medical_documents (request_id, fileName, contentType, uploadedAt)
SELECT ar.id, d.fileName, 'application/pdf', NOW()
FROM appointment_requests ar
JOIN patients p ON p.id = ar.patient_id
JOIN users u ON u.id = p.user_id AND u.email = 'lina.demo@medipriority.ma'
JOIN specialties s ON s.id = ar.specialty_id
JOIN (
    SELECT 'Pneumologie' AS specialty, 'compte-rendu-pneumo.pdf' AS fileName
    UNION ALL SELECT 'Gastro-entérologie', 'scan_illisible.pdf'
) d ON d.specialty = s.name
WHERE NOT EXISTS (SELECT 1 FROM medical_documents m WHERE m.request_id = ar.id AND m.fileName = d.fileName);
