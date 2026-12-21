CREATE USER recruteur_user      WITH PASSWORD 'recruteur_pass';
CREATE USER candidat_user       WITH PASSWORD 'candidat_pass';
CREATE USER administration_user WITH PASSWORD 'administration_pass';
CREATE USER offre_user          WITH PASSWORD 'offre_pass';
CREATE USER ia_user             WITH PASSWORD 'ia_pass';
CREATE USER notification_user   WITH PASSWORD 'notification_pass';
CREATE USER stockage_user       WITH PASSWORD 'stockage_pass';
CREATE USER keycloak_user       WITH PASSWORD 'keycloak_pass';

CREATE DATABASE recruteurs_db     OWNER recruteur_user;
CREATE DATABASE candidats_db      OWNER candidat_user;
CREATE DATABASE administration_db OWNER administration_user;
CREATE DATABASE offres_db         OWNER offre_user;
CREATE DATABASE ai_db             OWNER ia_user;
CREATE DATABASE notifications_db  OWNER notification_user;
CREATE DATABASE stockage_db       OWNER stockage_user;
CREATE DATABASE keycloak_db       OWNER keycloak_user;
