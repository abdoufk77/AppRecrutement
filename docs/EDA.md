# EDA : Kafka, saga chorégraphiée, outbox/inbox, CQRS

Adaptation au projet AppRecrutement des TP v7 (Kafka), v8.0 (saga), v8.1 (outbox) et v8.2 (CQRS).
Règle des TP conservée : **OpenFeign pour les lectures et les décisions immédiates, Kafka pour le reste.**

## 1. Transposition (TP v8.0 §11)

| Dans le TP (e-commerce) | Dans AppRecrutement |
|---|---|
| Producteur de `commande.cree` | **candidat-service** : `candidature.creee` (POST /api/candidatures) |
| Service qui valide le client | **offre-service** : valide l'offre (existe, PUBLIEE, non expirée) |
| Service qui détient et réserve (stock) | **ia-service** : détient la capacité d'analyse et « réserve » l'analyse du CV |
| Événement de réservation acceptée | `candidature.analyse.demarree` |
| Événement de réservation refusée | `candidature.analyse.echouee` (ex. aucun CV joint) |
| Compensation : libération du stock sur annulation | `candidature.annulee` → ia-service passe l'analyse en `ANNULEE` |
| Notification e-mail | **notification-service** réagit à `candidature.confirmee` (notification + e-mail Mailpit) |
| Statut final `CONFIRMEE` / `ANNULEE` | `SOUMISE` / `ANNULEE` |

## 2. Saga « candidature » (chorégraphiée, aucun orchestrateur)

```
POST /api/candidatures  ->  202 + Location          (candidat-service, statut EN_ATTENTE_OFFRE)
   |  candidature.creee
   v
offre-service : offre valide ?
   |-- oui -> candidature.offre.validee  (payload enrichi : titre, entreprise, ville, contrat, recruteur)
   |-- non -> candidature.offre.refusee  -> candidat-service : ANNULEE -> candidature.annulee
   v
ia-service : CV présent ? (réserve l'analyse)
   |-- oui -> candidature.analyse.demarree -> candidat-service : SOUMISE -> candidature.confirmee -> notification (e-mail)
   |-- non -> candidature.analyse.echouee  -> candidat-service : ANNULEE -> candidature.annulee
   v
PUT /api/ia/analyses/{id}/resultat  -> candidature.analyse.terminee -> candidat-service : EN_EVALUATION -> candidature.statut.modifie
PATCH /api/candidatures/{id}/statut (recruteur)          -> candidature.statut.modifie -> notification
POST  /api/candidatures/{id}/annulation (candidat)       -> candidature.annulee -> ia-service libère l'analyse
PATCH /api/offres/{id}/archiver                          -> offre.archivee -> candidat-service annule les candidatures ouvertes -> candidature.annulee
```

Topics (3 partitions, clé = id de la candidature, ou de l'offre pour `offre.archivee`) :
`candidature.creee`, `candidature.offre.validee`, `candidature.offre.refusee`, `candidature.analyse.demarree`,
`candidature.analyse.terminee`, `candidature.analyse.echouee`, `candidature.confirmee`, `candidature.statut.modifie`,
`candidature.annulee`, `offre.archivee`.

Contrat : module `backend/contrat-event` (Java pur). Enveloppe commune `eventId`, `eventVersion`=1, `occurredAt`,
`correlationId` (= idempotencyKey de la candidature), `causationId` (eventId du message déclencheur).

Garde-fous : transitions par `UPDATE ... WHERE id=? AND statut IN (...)` (0 ligne = on ignore) ; compensation idempotente ;
échec de consommation : 3 tentatives espacées d'1 s puis log `ERROR` (topic, partition, offset, eventId).

## 3. Outbox + inbox (v8.1)

- `outbox_event` (candidat, offre, ia) : écrite dans la **même transaction** que le changement métier ; envoi Kafka
  **après le commit** ; ligne marquée `statut=1` à l'acquittement du broker (transaction dédiée) ; relais `@Scheduled`
  (toutes les 5 s, lignes `statut=0` plus vieilles que 10 s). Producteur : `acks=1`, idempotence désactivée.
- `processed_event` (inbox, tous les consommateurs) : `INSERT ... ON CONFLICT DO NOTHING` dans la transaction du
  consommateur, **avant** la logique ; doublon = ignoré en silence. La transition conditionnelle reste en 2e garde.

## 4. CQRS (v8.2) : où et pourquoi

Critère des TP : *forme de lecture différente*, *lecture plus lourde*, *données d'autres services*.

| Lecture | Décision | Raison |
|---|---|---|
| `GET /api/candidatures/{id}/detail` et `GET /api/candidatures/vue` | **CQRS** : table `candidature_vue` dans candidat-service | compose des données d'autres services (offre, score IA) ; l'ancien appel Feign vers offre-service est supprimé |
| `GET /api/candidatures/{id}`, `GET /api/candidatures` | inchangé (modèle d'écriture) | données propres à candidat-service |
| Offres, notifications, profils candidat… | **pas de CQRS** | un service qui lit ses propres données n'en a pas besoin |
| Nom/URL du CV dans le détail | reste en **OpenFeign** (tolérant : null si stockage-service est KO) | donnée de stockage-service, non portée par un événement |

La vue naît dans la transaction du POST (double écriture), le statut se déduit du topic (sauf `statut.modifie`, qui porte
plusieurs statuts), un statut ne recule jamais (`rang()`), projection dans un groupe de consommateurs dédié
(`candidat-vue`) distinct de celui de la saga (`candidat-service`).

## 5. Lancer et tester

```bash
docker compose down -v          # IMPORTANT : repartir de bases vides (nouveaux statuts et tables)
docker compose up -d --build
```
Interfaces : Kafka UI http://localhost:8090 · Mailpit http://localhost:8025 · Eureka http://localhost:8761

Préparation (ports directs ; `$GW` = http://localhost:8889) :
```bash
GW=http://localhost:8889
REC=$(curl -s -X POST $GW/api/recruteurs -H 'Content-Type: application/json' \
  -d '{"keycloakId":"rec-1","nom":"Alami","prenom":"Sara","email":"sara@exemple.ma"}' | sed 's/.*"id":"\([^"]*\)".*/\1/')
CAN=$(curl -s -X POST $GW/api/candidats -H 'Content-Type: application/json' \
  -d '{"keycloakId":"cand-1","nom":"Benani","prenom":"Yassine","email":"yassine@exemple.ma"}' | sed 's/.*"id":"\([^"]*\)".*/\1/')
OFF=$(curl -s -X POST $GW/api/offres -H 'Content-Type: application/json' \
  -d "{\"recruteurId\":\"$REC\",\"titre\":\"Stage PFE Java\",\"entreprise\":\"Acme\",\"ville\":\"Casablanca\",\"typeContrat\":\"STAGE_PFE\",\"domaine\":\"Informatique\"}" | sed 's/.*"id":"\([^"]*\)".*/\1/')
curl -s -X PATCH $GW/api/offres/$OFF/publier
CV=$(curl -s -X POST $GW/api/fichiers -F fichier=@cv.pdf -F type=CV | sed 's/.*"id":"\([^"]*\)".*/\1/')   # un petit PDF
```

| Test | Action | Résultat attendu |
|---|---|---|
| 1 nominal | `curl -i -X POST $GW/api/candidatures -H 'Content-Type: application/json' -H 'idempotencyKey: c-001' -d "{\"candidatId\":\"$CAN\",\"offreId\":\"$OFF\",\"cvId\":\"$CV\"}"` | `202` + `Location`, puis `SOUMISE` ; une analyse `EN_COURS` ; un e-mail dans Mailpit |
| 2 analyse refusée | même POST sans `cvId` (candidat sans CV) | `ANNULEE`, aucune analyse créée |
| 3 offre refusée | `offreId` d'une offre en BROUILLON | `ANNULEE`, aucun message `candidature.analyse.*` |
| 4 compensation | après le test 1 : `POST /api/candidatures/{id}/annulation` | `ANNULEE`, analyse `ANNULEE` |
| T1 rejeu | republier un `candidature.offre.validee` depuis Kafka UI | une seule analyse, statut inchangé (inbox) |
| T3 reprise | `docker stop notification-service`, poster, `docker start notification-service` | `SOUMISE` immédiat, e-mail au redémarrage |
| T4 perte | `docker stop kafka`, poster | `202`, log `ERROR` ; le relais renvoie après `docker start kafka` (outbox) |
| CQRS | `curl $GW/api/candidatures/{id}/detail` | offre, score, historique, sans appel à offre-service (le test marche offre-service arrêté) |

Contrôles SQL (pgAdmin, base `candidats_db`) : `select statut, count(*) from outbox_event group by 1;`
`select * from processed_event;` `select id, statut, offre_titre from candidature_vue;`

Résultat de l'analyse (le « moteur » IA externe) : `curl -X PUT $GW/api/ia/analyses/{analyseId}/resultat -H 'Content-Type: application/json' -d '{"competences":["Java","Spring"],"score":82,"justification":"Bon profil"}'`
