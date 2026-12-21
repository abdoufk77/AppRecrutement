-- Données de démonstration (sans Node). À lancer APRÈS le premier démarrage des services
-- (Hibernate crée les tables), avec les comptes démo de Keycloak (keycloak_id = demo-<cle>).
-- Rejouable : ON CONFLICT DO NOTHING.

\connect recruteurs_db
INSERT INTO recruteur (id, keycloak_id, nom, prenom, email, telephone, entreprise, actif) VALUES
 ('11111111-0000-0000-0000-000000000001','demo-nadia','Benali','Nadia','nadia.benali@atlastech.ma','0661000001','AtlasTech',true),
 ('11111111-0000-0000-0000-000000000002','demo-hicham','Berrada','Hicham','h.berrada@marocdigitallab.ma','0661000002','Maroc Digital Lab',true),
 ('11111111-0000-0000-0000-000000000003','demo-sara','Alami','Sara','s.alami@finserve.ma','0661000003','FinServe',true)
ON CONFLICT DO NOTHING;

UPDATE recruteur SET date_inscription = now() - (random() * interval '60 days') WHERE date_inscription IS NULL;

\connect administration_db
INSERT INTO administrateur (id, keycloak_id, nom, prenom, email, telephone, actif) VALUES
 ('22222222-0000-0000-0000-000000000001','demo-karim','Idrissi','Karim','karim.idrissi@recruitai.ma','0661000010',true)
ON CONFLICT DO NOTHING;

UPDATE administrateur SET date_inscription = now() - interval '90 days' WHERE date_inscription IS NULL;

\connect candidats_db
INSERT INTO candidat (id, keycloak_id, nom, prenom, email, telephone, titre, ville, disponibilite, notif_statuts, notif_recommandations, actif) VALUES
 ('33333333-0000-0000-0000-000000000001','demo-salma','Bennani','Salma','salma.bennani@etu.um5.ac.ma','0662000001','Étudiante ingénieure en informatique','Rabat','Stage PFE - février 2027',true,true,true),
 ('33333333-0000-0000-0000-000000000002','demo-youssef','El Amrani','Youssef','youssef.elamrani@etu.inpt.ac.ma','0662000002','Étudiant en data science','Rabat','Stage PFE - mars 2027',true,true,true),
 ('33333333-0000-0000-0000-000000000003','demo-kenza','Tazi','Kenza','kenza.tazi@etu.emi.ac.ma','0662000003','Étudiante en génie logiciel','Casablanca','Disponible immédiatement',true,true,true),
 ('33333333-0000-0000-0000-000000000004','demo-omar','Chraibi','Omar','omar.chraibi@etu.ensem.ac.ma','0662000004','Étudiant en cybersécurité','Casablanca','Stage PFE - février 2027',true,true,true)
ON CONFLICT DO NOTHING;
INSERT INTO candidat_competence (candidat_id, rang, competence)
SELECT v.candidat_id::uuid, (row_number() OVER (PARTITION BY v.candidat_id ORDER BY v.competence) - 1)::int, v.competence
FROM (VALUES
 ('33333333-0000-0000-0000-000000000001','Java'),('33333333-0000-0000-0000-000000000001','Spring Boot'),('33333333-0000-0000-0000-000000000001','React'),
 ('33333333-0000-0000-0000-000000000002','Python'),('33333333-0000-0000-0000-000000000002','Machine Learning'),
 ('33333333-0000-0000-0000-000000000003','Java'),('33333333-0000-0000-0000-000000000003','Docker'),
 ('33333333-0000-0000-0000-000000000004','Réseaux'),('33333333-0000-0000-0000-000000000004','Pentest')
) AS v(candidat_id, competence)
WHERE NOT EXISTS (SELECT 1 FROM candidat_competence c WHERE c.candidat_id = v.candidat_id::uuid);

UPDATE candidat SET date_inscription = now() - (random() * interval '45 days') WHERE date_inscription IS NULL;

\connect offres_db
INSERT INTO offre (id, recruteur_id, titre, entreprise, ville, type_contrat, domaine, duree, niveau_etude, description, date_publication, date_limite, statut) VALUES
 ('44444444-0000-0000-0000-000000000001','11111111-0000-0000-0000-000000000001','Stage PFE - Développeur Full Stack','AtlasTech','Casablanca','STAGE_PFE','Développement web','6 mois','Bac+5','Conception et développement d''une plateforme web (Spring Boot, React).',current_date - 5,current_date + 40,'PUBLIEE'),
 ('44444444-0000-0000-0000-000000000002','11111111-0000-0000-0000-000000000001','Ingénieur DevOps junior','AtlasTech','Casablanca','CDI','DevOps','','Bac+5','Mise en place de pipelines CI/CD, Docker et Kubernetes.',current_date - 3,current_date + 30,'PUBLIEE'),
 ('44444444-0000-0000-0000-000000000003','11111111-0000-0000-0000-000000000002','Stage PFE - Data Scientist','Maroc Digital Lab','Rabat','STAGE_PFE','Data / IA','6 mois','Bac+5','Modèles de recommandation et analyse de CV par NLP.',current_date - 7,current_date + 45,'PUBLIEE'),
 ('44444444-0000-0000-0000-000000000004','11111111-0000-0000-0000-000000000002','Développeur Java / Spring','Maroc Digital Lab','Rabat','CDD','Développement backend','12 mois','Bac+3','Développement de microservices Spring Cloud.',current_date - 2,current_date + 25,'PUBLIEE'),
 ('44444444-0000-0000-0000-000000000005','11111111-0000-0000-0000-000000000003','Stage - Analyste cybersécurité','FinServe','Casablanca','STAGE','Cybersécurité','3 mois','Bac+4','Supervision SOC, tests d''intrusion et gestion des vulnérabilités.',current_date - 1,current_date + 35,'PUBLIEE'),
 ('44444444-0000-0000-0000-000000000006','11111111-0000-0000-0000-000000000003','Chef de projet digital','FinServe','Casablanca','CDI','Gestion de projet','','Bac+5','Pilotage de projets de transformation digitale.',current_date - 10,current_date + 20,'PUBLIEE'),
 ('44444444-0000-0000-0000-000000000007','11111111-0000-0000-0000-000000000001','Stage PFE - Mobile (brouillon)','AtlasTech','Casablanca','STAGE_PFE','Développement mobile','6 mois','Bac+5','Application mobile (Flutter).',NULL,current_date + 60,'BROUILLON')
ON CONFLICT DO NOTHING;
-- Nettoyage des doublons laissés par d'anciens passages, puis insertion sans doublon
DELETE FROM exigence_offre a USING exigence_offre b
 WHERE a.ctid > b.ctid AND a.offre_id = b.offre_id AND a.libelle = b.libelle AND a.offre_id::text LIKE '44444444-%';
INSERT INTO exigence_offre (id, offre_id, type, libelle, ordre)
SELECT gen_random_uuid(), v.offre_id::uuid, v.type, v.libelle, v.ordre
FROM (VALUES
 ('44444444-0000-0000-0000-000000000001','COMPETENCE','Java / Spring Boot',1),
 ('44444444-0000-0000-0000-000000000001','COMPETENCE','React',2),
 ('44444444-0000-0000-0000-000000000001','RESPONSABILITE','Développer des API REST',3),
 ('44444444-0000-0000-0000-000000000003','COMPETENCE','Python',1),
 ('44444444-0000-0000-0000-000000000003','COMPETENCE','Machine Learning',2),
 ('44444444-0000-0000-0000-000000000005','COMPETENCE','Réseaux et sécurité',1)
) AS v(offre_id, type, libelle, ordre)
WHERE NOT EXISTS (SELECT 1 FROM exigence_offre e WHERE e.offre_id = v.offre_id::uuid AND e.libelle = v.libelle);
INSERT INTO evenement (id, titre, organisateur, type, date_evenement, lieu, en_ligne, description) VALUES
 ('55555555-0000-0000-0000-000000000001','Forum Emploi & Stages 2027','EMSI','FORUM',now() + interval '14 days','EMSI Casablanca',false,'Rencontrez les entreprises qui recrutent.'),
 ('55555555-0000-0000-0000-000000000002','Job Dating Informatique','AtlasTech','JOB_DATING',now() + interval '21 days','Casablanca',false,'Entretiens express avec les recruteurs.'),
 ('55555555-0000-0000-0000-000000000003','Webinaire : réussir son CV','RecruitAI','WEBINAIRE',now() + interval '7 days','En ligne',true,'Conseils pour un CV adapté aux ATS.'),
 ('55555555-0000-0000-0000-000000000004','Webinaire : carrières en data et IA','Maroc Digital Lab','WEBINAIRE',now() + interval '28 days','En ligne',true,'Panorama des métiers de la data.')
ON CONFLICT DO NOTHING;
