-- =====================================================================
-- MediPriority - Module A : données de démonstration (FICTIVES, facultatives)
--
-- À exécuter UNE FOIS à la main, après le premier démarrage de l'application
-- (Hibernate crée les tables avec hbm2ddl.auto=update) :
--     mysql -u <utilisateur> -p <base> < src/main/resources/demo/demo-data-module-a.sql
-- Ce script n'est jamais exécuté automatiquement. Il est idempotent : le relancer
-- n'ajoute rien de plus. Il ne supprime ni ne modifie aucune donnée existante.
--
-- Compte patient de démonstration (données inventées) :
--     e-mail       : lina.demo@medipriority.ma
--     mot de passe : Demo2026pass
-- =====================================================================

-- 1. Spécialités du CHU (ajoutées seulement si leur nom n'existe pas déjà)
INSERT INTO specialties (name, description)
SELECT t.name, t.description FROM (
    SELECT 'Cardiologie' AS name, 'Maladies du cœur et des vaisseaux' AS description
    UNION ALL SELECT 'Pneumologie', 'Maladies des poumons et des bronches'
    UNION ALL SELECT 'Neurologie', 'Maladies du système nerveux'
    UNION ALL SELECT 'Dermatologie', 'Maladies de la peau'
    UNION ALL SELECT 'Gastro-entérologie', 'Maladies de l''appareil digestif'
    UNION ALL SELECT 'Ophtalmologie', 'Maladies des yeux'
    UNION ALL SELECT 'Endocrinologie', 'Diabète, thyroïde et maladies hormonales'
    UNION ALL SELECT 'Néphrologie', 'Maladies des reins'
    UNION ALL SELECT 'Rhumatologie', 'Maladies des articulations et des os'
    UNION ALL SELECT 'Hématologie', 'Maladies du sang'
    UNION ALL SELECT 'Oncologie', 'Cancers et suivi des traitements'
    UNION ALL SELECT 'Urologie', 'Voies urinaires et appareil génital masculin'
    UNION ALL SELECT 'Traumatologie-Orthopédie', 'Os, articulations et blessures'
    UNION ALL SELECT 'ORL', 'Oreilles, nez et gorge'
    UNION ALL SELECT 'Gynécologie-Obstétrique', 'Santé de la femme et grossesse'
    UNION ALL SELECT 'Pédiatrie', 'Santé de l''enfant'
    UNION ALL SELECT 'Psychiatrie', 'Santé mentale'
    UNION ALL SELECT 'Médecine interne', 'Maladies générales et complexes'
    UNION ALL SELECT 'Chirurgie générale', 'Interventions chirurgicales courantes'
) AS t
WHERE NOT EXISTS (SELECT 1 FROM specialties s WHERE s.name = t.name);

-- 2. Patient fictif : utilisateur (rôle PATIENT) puis fiche patient
INSERT INTO users (email, passwordHash, fullName, role, active)
SELECT 'lina.demo@medipriority.ma', 'pbkdf2_sha256$600000$AAECAwQFBgcICQoLDA0ODw==$H9ulRqkUCZ+5rqVBdH6MWKrCmG2VdUWeD++j3t1IYZ4=', 'Lina Bennani', 'PATIENT', 1
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'lina.demo@medipriority.ma');

INSERT INTO patients (user_id, phone, birthDate)
SELECT u.id, '0612345678', '1999-04-12' FROM users u
WHERE u.email = 'lina.demo@medipriority.ma'
  AND NOT EXISTS (SELECT 1 FROM patients p WHERE p.user_id = u.id);

-- 3. Trois demandes fictives (une seule fois : on s'arrête si le patient a déjà des demandes)
INSERT INTO appointment_requests (patient_id, specialty_id, reason, status, createdAt)
SELECT p.id, s.id, r.reason, r.status, r.createdAt FROM patients p
JOIN users u ON u.id = p.user_id AND u.email = 'lina.demo@medipriority.ma'
JOIN (
    SELECT 'Pneumologie' AS specialty, 'Toux persistante depuis trois semaines et essoufflement à l''effort.' AS reason, 'UNDER_REVIEW' AS status, '2026-11-12 09:41:00' AS createdAt
    UNION ALL SELECT 'Cardiologie', 'Douleurs thoraciques à l''effort, contrôle demandé par mon médecin.', 'SCHEDULED', '2026-11-05 14:10:00'
    UNION ALL SELECT 'Gastro-entérologie', 'Brûlures d''estomac fréquentes depuis un mois.', 'SUBMITTED', '2026-11-28 18:25:00'
) r
JOIN specialties s ON s.name = r.specialty
WHERE NOT EXISTS (SELECT 1 FROM appointment_requests x WHERE x.patient_id = p.id);

-- 4. Rendez-vous de la demande de cardiologie (statut SCHEDULED)
INSERT INTO appointments (request_id, slotStart, slotEnd, status)
SELECT ar.id, '2026-12-20 10:30:00', '2026-12-20 11:00:00', 'PLANNED'
FROM appointment_requests ar
JOIN patients p ON p.id = ar.patient_id
JOIN users u ON u.id = p.user_id AND u.email = 'lina.demo@medipriority.ma'
JOIN specialties s ON s.id = ar.specialty_id AND s.name = 'Cardiologie'
WHERE ar.status = 'SCHEDULED'
  AND NOT EXISTS (SELECT 1 FROM appointments a WHERE a.request_id = ar.id);
