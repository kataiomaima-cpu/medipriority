-- =====================================================================
-- MediPriority : spécialités médicales (liste inspirée des services du CHU Ibn Rochd, Casablanca)
-- À exécuter UNE FOIS à la main. Idempotent : une spécialité déjà présente n'est pas dupliquée,
-- et aucune donnée existante n'est modifiée ni supprimée.
--     mysql -u <utilisateur> -p <base> --default-character-set=utf8mb4 < specialites-chu-ibn-rochd.sql
-- =====================================================================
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
