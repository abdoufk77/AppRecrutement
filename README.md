# AppRecrutement — Plateforme de recrutement

Application en microservices (Spring Boot / Spring Cloud) avec une interface React.

## Structure

```
AppRecrutement/
├── backend/             Services Java (Maven multi-modules)
│   ├── config-server/   discovery-server/   gateway/
│   ├── recruteur-service/   candidat-service/   administration-service/
│   ├── offre-service/   ia-service/   notification-service/   stockage-service/
│   ├── pom.xml          Dockerfile (commun, argument SERVICE)
├── frontend/            Interface React 19 + Vite + Tailwind
├── docker/              Scripts d'initialisation (PostgreSQL)
└── docker-compose.yml   Lance toute la plateforme
```

## Démarrage avec Docker

```
docker compose up -d --build
```

| Élément | Adresse |
|---|---|
| Interface | http://localhost:3000 |
| Gateway (API) | http://localhost:8889 |
| Eureka | http://localhost:8761 |
| PostgreSQL (depuis le PC) | localhost:5434 (utilisateur `postgres`) |

## Développement

- **Backend** : ouvrir `backend/pom.xml` dans IntelliJ, puis *Reload All Maven Projects*.
- **Frontend** : `cd frontend && npm install && npm run dev` (http://localhost:5173).
