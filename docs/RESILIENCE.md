# Résilience des appels OpenFeign (TP V6)

Les trois appels Feign du projet sont protégés par Resilience4j :

| Service | Appel Feign | Classe de résilience | Lecture stricte (création → 503) | Lecture tolérante (consultation) |
|---|---|---|---|---|
| candidat-service | stockage-service `GET /api/fichiers/{id}` | `ResilientFichiers` | `definirCv`, `verifierCv` (postuler) | `CandidatureVueService.detail` (nom et URL du CV) |
| offre-service | recruteur-service `GET /api/recruteurs/{id}` | `ResilientRecruteurs` | `OffreService.creer` | `OffreService.trouverDetail` (nom du recruteur) |
| ia-service | candidat-service `GET /api/candidatures/{id}` | `ResilientCandidatures` | `AnalyseCvService.demander` | (aucune) |

## Mécanismes

| Mécanisme | Où | Effet |
|---|---|---|
| Timeouts Feign | config (connect 1 s, read 2 s) | borne l'attente |
| Retry | `@Retry` sur chaque méthode | 3 tentatives, 500 ms, sur `RetryableException` / 503 |
| Circuit Breaker | `@CircuitBreaker` | fenêtre de 6 appels, ouvre à 50 % d'échecs (min. 4 appels), reste ouvert 10 s, puis HALF_OPEN |
| Bulkhead | `@Bulkhead` | 10 appels simultanés par service distant, sans attente |
| RateLimiter | `CandidatureVueService.detail`, `OffreService.trouverDetail` | 20 consultations enrichies / s, au-delà : données locales seules |
| Cache Caffeine | `ResilienceConfig` | 10 min, 1000 entrées, alimenté par chaque lecture réussie |

Ordre des aspects : Retry( CircuitBreaker( Bulkhead( appel ) ) ). Seul le Retry porte le repli.
Les 404 / 400 ne comptent pas comme panne : ils sont propagés tels quels (le circuit ignore `FeignClientException`).

## Comportement pendant une panne

- Consultation (tolérante) : valeur du cache si elle existe, sinon champs d'enrichissement à `null`
  (détail d'une offre sans nom de recruteur ; candidature sans nom de fichier CV).
- Création / validation (stricte) : HTTP **503**, `detail` = « <service> est momentanément indisponible... ».

## Configuration

- Valeurs par défaut de chaque service : `src/main/resources/resilience.properties` (priorité la plus basse).
- Valeurs du TP dans le Config Server : `config-repo/<service>.properties`, section « Résilience (TP V6) ».
  Elles remplacent les valeurs par défaut. Après modification : push sur la branche `configRepo`, puis redémarrer le service.

## Vérification (scénarios du TP, adaptés)

1. Normal : `GET http://localhost:8084/api/offres/<id>/detail` → 200 avec le nom du recruteur.
2. Panne : `docker compose stop recruteur-service`.
   - Même GET : 200 ; nom du recruteur issu du cache (consulté il y a moins de 10 min) sinon `null`.
   - Création d'une offre valide (`POST /api/offres`) → **503**.
3. Retry / circuit : pendant la panne, répéter les appels et suivre `docker compose logs -f offre-service`.
   Après 4 échecs le circuit s'ouvre : plus d'appel réseau pendant 10 s.
4. Reprise : `docker compose start recruteur-service`, attendre Eureka ; après 10 s le circuit passe en HALF_OPEN puis CLOSED.
5. Erreurs métier : recruteur inexistant → 404 ; recruteur désactivé → 400 (aucun repli).
6. RateLimiter : `limit-for-period=1` et `limit-refresh-period=10s`, redémarrer, deux GET de détail :
   200 les deux, le second sans recruteur.
7. Bulkhead : `max-concurrent-calls=1`, deux appels simultanés : le second est refusé sans attendre
   (pas de repli sur le cache).

Mêmes scénarios pour candidat-service ↔ stockage-service (CV) et ia-service ↔ candidat-service.

## Limites

- Cache en mémoire : vidé au redémarrage du service.
- `resilience4j-spring-boot4` et `spring-boot-starter-aspectj` ajoutés pour Spring Boot 4 (le TP est en Boot 3.5).
  Le build Maven n'a pas pu être exécuté dans mon environnement : le premier `docker compose build` le validera.
